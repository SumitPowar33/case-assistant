package in.caseassistant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * The front desk: information given at a police station, written down in the informant's words, read over to them and
 * signed (BNSS 173(1)), with the golden-hour steps of its kind ({@link ComplaintKinds}) and what became of it. An FIR is
 * registered from a signed complaint through {@link FirController} and carries its text unchanged. Only staff of the
 * station who may register FIRs ("fir.register") see or touch its complaints; anyone else gets 404.
 */
@RestController
@RequestMapping("/api")
class ComplaintController {
    static final Duration E_SIGN_LIMIT = Duration.ofDays(3);   // BNSS 173(1)(ii)
    static final Duration ENQUIRY_LIMIT = Duration.ofDays(14); // BNSS 173(3): preliminary enquiry to finish within 14 days

    record NewComplaint(@NotNull UUID stationId, @NotNull OffsetDateTime receivedAt, @NotBlank @Pattern(regexp = "oral|phone|written|electronic") String mode,
                        @NotBlank @Size(max = 200) String informantName, @Size(max = 200) String informantContact, @NotBlank String kind,
                        @NotBlank @Size(max = 50000) String text, @NotBlank @Pattern(regexp = "[a-z]{2,3}(-[A-Za-z]{2,4})?") String textLanguage) {}

    record Correction(@NotBlank @Size(max = 200) String informantName, @Size(max = 200) String informantContact, @NotBlank String kind,
                      @NotBlank @Size(max = 50000) String text, @NotBlank @Pattern(regexp = "[a-z]{2,3}(-[A-Za-z]{2,4})?") String textLanguage) {}

    record Sign(@Pattern(regexp = "[a-z]{2,3}(-[A-Za-z]{2,4})?") String readBackLanguage) {}

    record Step(@NotBlank String stepId, @Size(max = 2000) String note) {}

    /** A closing outcome, or "preliminary_enquiry" (BNSS 173(3)), which is a step: it needs who permitted it and ends later in an FIR or an outcome. */
    record Outcome(@NotBlank @Pattern(regexp = "ncr|preliminary_enquiry|transferred|no_offence|not_signed_in_time") String outcome,
                   @NotBlank @Size(min = 10, max = 2000) String reason, @Size(max = 200) String permittedBy) {}

    /** A fact the officer confirmed from the signed text (AI feature A1 at the front desk, V61): the same shape as an FIR's fact. */
    record Fact(@NotBlank @Pattern(regexp = "date|time|place|amount|utr|phone|account|upi") String kind,
                @NotBlank @Size(max = 200) String value, @NotBlank @Size(max = 200) String aiValue,
                @NotBlank @Size(max = 500) String quote, @NotNull UUID aiRequestId) {}

    private final JdbcClient db;
    private final CaseTeam team;
    private final ProtectedReads reads;
    private final ComplaintKinds kinds;

    ComplaintController(JdbcClient db, CaseTeam team, ComplaintKinds kinds, ProtectedReads reads) {
        this.db = db;
        this.team = team;
        this.kinds = kinds;
        this.reads = reads;
    }

    @GetMapping("/complaint-kinds")
    List<ComplaintKinds.Kind> kinds() {
        return kinds.all();
    }

    @PostMapping("/complaints")
    ResponseEntity<Map<String, UUID>> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NewComplaint c) {
        UUID me = CaseTeam.user(jwt);
        team.requireStationStaff(me, c.stationId);
        requireKind(c.kind);
        if (c.receivedAt.toInstant().isAfter(Instant.now())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The time received is in the future.");
        UUID id = db.sql("""
                insert into complaint (station_id, received_at, mode, informant_name, informant_contact, kind, text_original, text_language, recorded_by)
                values (?,?,?,?,?,?,?,?,?) returning id""")
                .params(c.stationId, c.receivedAt, c.mode, c.informantName.trim(), blank(c.informantContact), c.kind, c.text.trim(), c.textLanguage, me)
                .query(UUID.class).single();
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    /**
     * The complaints of the user's own station, newest first; "open" = no outcome yet. names=false (the station live board)
     * sends no informant's name at all, so nothing protected is read and nothing is logged.
     */
    @GetMapping("/complaints")
    List<Map<String, Object>> list(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "false") boolean open,
            @RequestParam(defaultValue = "true") boolean names) {
        UUID me = CaseTeam.user(jwt);
        UUID station = db.sql("select station_id from app_user where id = ?").param(me).query(UUID.class).optional().orElse(null);
        if (station == null || !team.canRegisterAt(me, station)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only station staff who register FIRs see its complaints.");
        // a fixed number of queries for up to 200 rows (not two or three per complaint): withheld and the steps done are
        // read with the list, by the same rules as one complaint (withheld, steps)
        var rows = db.sql("""
                select c.id, c.station_id, c.received_at, c.mode, c.informant_name, c.kind, c.signed_at, c.outcome, c.fir_id, c.enquiry_at,
                  case when c.fir_id is not null then identity_protected_case(c.fir_id) and not %s
                       else c.kind = any(?) and c.recorded_by <> ? and not ? end as withheld,
                  case when c.fir_id is not null then identity_protected_case(c.fir_id) else c.kind = any(?) end as protected
                from complaint c where c.station_id = ? and (not ? or c.outcome is null) order by c.received_at desc limit 200"""
                .formatted(team.includesSql("c.fir_id")))
                .params(me, kinds.protectedIds(), me, team.supervisesStation(me, station), kinds.protectedIds(), station, open).query().listOfRows();
        // the informant's name of a protected complaint is shown to those who may read it: logged before it is sent
        if (names) reads.complaints(me, rows.stream().filter(r -> Boolean.TRUE.equals(r.get("protected")) && !Boolean.TRUE.equals(r.get("withheld")))
                .map(r -> (UUID) r.get("id")).toList(), "complaint_list");
        var done = new HashMap<UUID, List<Map<String, Object>>>();
        if (!rows.isEmpty())
            db.sql("select complaint_id, step_id from complaint_step where complaint_id = any(?)").param(rows.stream().map(r -> r.get("id")).toArray(UUID[]::new))
                    .query().listOfRows().forEach(d -> done.computeIfAbsent((UUID) d.get("complaint_id"), k -> new ArrayList<>()).add(d));
        var out = new ArrayList<Map<String, Object>>();
        for (var r : rows) {
            var row = new LinkedHashMap<>(r);
            enquiry(row, r);
            row.remove("protected");
            if (!names || Boolean.TRUE.equals(r.get("withheld"))) row.put("informant_name", null);
            row.put("steps_overdue", steps(r, done.getOrDefault((UUID) r.get("id"), List.of())).stream().filter(s -> Boolean.TRUE.equals(s.get("overdue"))).count());
            out.add(row);
        }
        return out;
    }

    @GetMapping("/complaints/{id}")
    Map<String, Object> one(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        var c = open(jwt, id);
        var out = new LinkedHashMap<>(c);
        boolean withheld = withheld(CaseTeam.user(jwt), c);
        if (withheld) for (String k : new String[] {"informant_name", "informant_contact", "text_original"}) out.put(k, null);
        else if (isProtected(c)) reads.complaints(CaseTeam.user(jwt), List.of(id), "complaint");
        out.put("withheld", withheld);
        out.put("victim_protected", isProtected(c));
        out.put("versions", withheld ? List.of() : db.sql("""
                select v.informant_name, v.informant_contact, v.kind, v.text_original, v.text_language, v.replaced_at, u.full_name as replaced_by_name
                from complaint_version v join app_user u on u.id = v.replaced_by where v.complaint_id = ? order by v.replaced_at""")
                .param(id).query().listOfRows());
        out.put("kind_label", kinds.get((String) c.get("kind")).label());
        var steps = steps(c, db.sql("select d.step_id, d.done_at, d.note, u.full_name as done_by_name from complaint_step d join app_user u on u.id = d.done_by where d.complaint_id = ?")
                .param(id).query().listOfRows());
        if (withheld) steps.forEach(s -> s.put("note", null));   // a note is written by hand and may name the victim (weekly review 5 Dec 2026)
        out.put("steps", steps);
        out.put("sign_by", c.get("mode").equals("electronic") ? ((java.sql.Timestamp) c.get("received_at")).toInstant().plus(E_SIGN_LIMIT) : null);
        enquiry(out, c);
        return out;
    }

    /** Corrections while the text is read over; once signed it is the informant's text and stays as it is. */
    @PutMapping("/complaints/{id}")
    @Transactional
    ResponseEntity<Void> correct(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody Correction c) {
        handle(jwt, id);
        requireKind(c.kind);
        // the wording being replaced is kept (read over and corrected before signing)
        db.sql("""
                insert into complaint_version (complaint_id, informant_name, informant_contact, kind, text_original, text_language, replaced_by)
                select id, informant_name, informant_contact, kind, text_original, text_language, ? from complaint
                where id = ? and signed_at is null and outcome is null""").params(CaseTeam.user(jwt), id).update();
        if (db.sql("""
                update complaint set informant_name = ?, informant_contact = ?, kind = ?, text_original = ?, text_language = ?
                where id = ? and signed_at is null and outcome is null""")
                .params(c.informantName.trim(), blank(c.informantContact), c.kind, c.text.trim(), c.textLanguage, id).update() == 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The informant has signed this text; it cannot be changed.");
        return ResponseEntity.noContent().build();
    }

    /**
     * The informant signed the written text. Spoken information (oral, phone) must first have been read over to them, in
     * the language named; electronic information counts only if signed within three days of receipt.
     */
    @PostMapping("/complaints/{id}/sign")
    @Transactional
    ResponseEntity<Void> sign(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody Sign s) {
        var c = handle(jwt, id);
        if (c.get("signed_at") != null || c.get("outcome") != null) throw new ResponseStatusException(HttpStatus.CONFLICT, "This complaint is already signed or closed.");
        boolean spoken = c.get("mode").equals("oral") || c.get("mode").equals("phone");
        if (spoken && (s.readBackLanguage == null || s.readBackLanguage.isBlank()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Say in which language the text was read over to the informant.");
        if (c.get("mode").equals("electronic") && Instant.now().isAfter(((java.sql.Timestamp) c.get("received_at")).toInstant().plus(E_SIGN_LIMIT)))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Electronic information must be signed within three days of receipt (BNSS 173(1)(ii)); close it as not signed in time.");
        db.sql("update complaint set signed_at = clock_timestamp(), signed_recorded_by = ?, read_back_language = ? where id = ?")
                .params(CaseTeam.user(jwt), spoken ? s.readBackLanguage : null, id).update();
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/complaints/{id}/steps")
    ResponseEntity<Void> step(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody Step s) {
        var c = open(jwt, id);
        if (kinds.get((String) c.get("kind")).steps().stream().noneMatch(k -> k.id().equals(s.stepId)))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No such step for this kind of complaint.");
        if (db.sql("insert into complaint_step (complaint_id, step_id, done_at, done_by, note) values (?,?,clock_timestamp(),?,?) on conflict do nothing")
                .params(id, s.stepId, CaseTeam.user(jwt), blank(s.note)).update() == 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This step is already recorded.");
        return ResponseEntity.noContent().build();   // no body: the web client reads a body on every other success
    }

    /** Closes a complaint without an FIR (an FIR is registered through POST /api/firs with the complaint's id). */
    @PostMapping("/complaints/{id}/outcome")
    @Transactional
    ResponseEntity<Void> outcome(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody Outcome o) {
        var c = handle(jwt, id);
        if (c.get("outcome") != null) throw new ResponseStatusException(HttpStatus.CONFLICT, "This complaint is already closed.");
        if (o.outcome.equals("preliminary_enquiry")) {
            if (c.get("signed_at") == null) throw new ResponseStatusException(HttpStatus.CONFLICT, "The informant has not signed the text yet.");
            if (c.get("enquiry_at") != null) throw new ResponseStatusException(HttpStatus.CONFLICT, "A preliminary enquiry is already recorded for this complaint.");
            if (o.permittedBy == null || o.permittedBy.trim().length() < 3)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name the officer (DSP or above) who permitted the preliminary enquiry (BNSS 173(3)).");
            db.sql("update complaint set enquiry_permitted_by = ?, enquiry_reason = ?, enquiry_at = clock_timestamp(), enquiry_by = ? where id = ?")
                    .params(o.permittedBy.trim(), o.reason.trim(), CaseTeam.user(jwt), id).update();
            return ResponseEntity.noContent().build();
        }
        if (o.outcome.equals("not_signed_in_time")) {
            if (!c.get("mode").equals("electronic") || c.get("signed_at") != null)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only unsigned electronic information can lapse.");
        } else if (c.get("signed_at") == null)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The informant has not signed the text yet.");
        db.sql("update complaint set outcome = ?, outcome_reason = ?, outcome_at = clock_timestamp(), outcome_by = ? where id = ?")
                .params(o.outcome, o.reason.trim(), CaseTeam.user(jwt), id).update();
        return ResponseEntity.noContent().build();
    }

    // ---------------------------------------------------------------------------------------------

    /** What the AI gateway asks before it sends this complaint's text to a model: may this officer read it, and does it name a protected victim. */
    @GetMapping("/complaints/{id}/ai-check")
    Map<String, Object> aiCheck(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return Map.of("victim_protected", isProtected(handle(jwt, id)));
    }

    @GetMapping("/complaints/{id}/facts")
    List<Map<String, Object>> facts(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        var c = handle(jwt, id);
        var rows = db.sql("""
                select f.id, f.kind, f.value, f.ai_value, f.value <> f.ai_value as corrected, f.quote, f.ai_request_id,
                       f.confirmed_at, u.full_name as confirmed_by_name
                from complaint_fact f join app_user u on u.id = f.confirmed_by where f.complaint_id = ? order by f.confirmed_at, f.id""")
                .param(id).query().listOfRows();
        if (!rows.isEmpty() && isProtected(c)) reads.complaints(CaseTeam.user(jwt), List.of(id), "complaint");
        return rows;
    }

    @Transactional
    @PostMapping("/complaints/{id}/facts")
    ResponseEntity<Map<String, Object>> confirmFact(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody Fact f) {
        var c = handle(jwt, id);
        if (isProtected(c))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The AI is not used on information that names a protected victim, so its result is not taken.");
        if (c.get("signed_at") == null) throw new ResponseStatusException(HttpStatus.CONFLICT, "The informant has not signed the text yet.");
        try {
            UUID fact = db.sql("""
                    insert into complaint_fact (complaint_id, kind, value, ai_value, quote, ai_request_id, confirmed_by)
                    values (?, ?, ?, ?, ?, ?, ?) returning id""")
                    .params(id, f.kind, f.value.trim(), f.aiValue.trim(), f.quote, f.aiRequestId, CaseTeam.user(jwt)).query(UUID.class).single();
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", fact));
        } catch (org.springframework.dao.DuplicateKeyException twice) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This fact is already confirmed for this complaint.");
        } catch (org.springframework.dao.DataIntegrityViolationException notInText) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The quote of a fact must be words of the complaint text, exactly as written.");
        }
    }

    /** The complaint for a step that needs its text read: refused to station staff from whom the text is withheld. */
    private Map<String, Object> handle(Jwt jwt, UUID id) {
        var c = open(jwt, id);
        if (withheld(CaseTeam.user(jwt), c))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the officer who wrote it down, the station's supervisors or the case team handle this complaint (BNS 72).");
        return c;
    }

    /** The complaint, locked for this transaction, or 404 for anyone who may not register FIRs at its station. */
    private Map<String, Object> open(Jwt jwt, UUID id) {
        var c = db.sql("""
                select c.*, r.full_name as recorded_by_name, s.full_name as signed_by_name, o.full_name as outcome_by_name, f.fir_no, f.fir_year
                from complaint c join app_user r on r.id = c.recorded_by left join app_user s on s.id = c.signed_recorded_by
                left join app_user o on o.id = c.outcome_by left join fir f on f.id = c.fir_id where c.id = ?""")
                .param(id).query().listOfRows().stream().findFirst().orElse(null);
        if (c == null || !team.canRegisterAt(CaseTeam.user(jwt), (UUID) c.get("station_id")))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such complaint.");
        db.sql("select 1 from complaint where id = ? for update").param(id).query().listOfRows();
        return c;
    }

    /**
     * Once an FIR is registered from the complaint it carries the same text (BNSS 173(1)), so on a case that protects the
     * victim's identity (BNS 72) the text, informant and contact are withheld here too from anyone outside the case team.
     */
    private boolean withheld(UUID me, Map<String, Object> c) {
        UUID firId = (UUID) c.get("fir_id");
        if (firId != null) return team.identityProtected(firId) && !team.includes(me, firId);
        return isProtected(c) && !me.equals(c.get("recorded_by")) && !team.supervisesStation(me, (UUID) c.get("station_id"));
    }

    /** The complaint names a protected victim: its FIR protects the victim's identity, or before an FIR its kind protects identity (sexual offence, acid attack). */
    private boolean isProtected(Map<String, Object> c) {
        UUID firId = (UUID) c.get("fir_id");
        if (firId != null) return team.identityProtected(firId);
        // before an FIR exists: information about a sexual offence names the victim (BNS 72; Nipun Saxena v Union of
        // India, 2018), as does an acid attack (decision 4 of 2 Nov 2026), so only the officer who wrote it down and the
        // station's supervisors read it
        return kinds.protectsIdentity(c.get("kind"));
    }

    static final String SEXUAL_OFFENCE = "sexual_offence";

    /** BNSS 173(3): the 14 days of a preliminary enquiry, counted from the receipt of the information. */
    private static void enquiry(Map<String, Object> out, Map<String, Object> c) {
        Instant due = c.get("enquiry_at") == null ? null : ((java.sql.Timestamp) c.get("received_at")).toInstant().plus(ENQUIRY_LIMIT);
        out.put("enquiry_due", due);
        out.put("enquiry_overdue", due != null && c.get("outcome") == null && Instant.now().isAfter(due));
    }

    /** The golden-hour steps of the complaint's kind (with the steps recorded for it): due time (from receipt), done or not, overdue while open. */
    private List<Map<String, Object>> steps(Map<String, Object> c, List<Map<String, Object>> recorded) {
        var done = new HashMap<String, Map<String, Object>>();
        recorded.forEach(r -> done.put((String) r.get("step_id"), r));
        Instant received = ((java.sql.Timestamp) c.get("received_at")).toInstant();
        var out = new ArrayList<Map<String, Object>>();
        for (var s : kinds.get((String) c.get("kind")).steps()) {
            var row = new LinkedHashMap<String, Object>();
            Instant due = s.withinMinutes() == null ? null : received.plus(Duration.ofMinutes(s.withinMinutes()));
            row.put("id", s.id());
            row.put("text", s.text());
            row.put("basis", s.basis());
            row.put("due_at", due);
            var d = done.get(s.id());
            row.put("done_at", d == null ? null : d.get("done_at"));
            row.put("done_by_name", d == null ? null : d.get("done_by_name"));
            row.put("note", d == null ? null : d.get("note"));
            row.put("overdue", d == null && due != null && c.get("outcome") == null && Instant.now().isAfter(due));
            out.add(row);
        }
        return out;
    }

    private void requireKind(String kind) {
        if (kinds.get(kind) == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown kind of complaint.");
    }

    private static String blank(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
