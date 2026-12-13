package in.caseassistant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/firs")
class FirController {
    record NewFir(
            @NotNull UUID stationId, @Positive int firYear, @Positive int firNo, @NotBlank String gdEntryNo,
            @NotNull OffsetDateTime registeredAt, OffsetDateTime informationReceivedAt,
            OffsetDateTime occurrenceFrom, OffsetDateTime occurrenceTo,
            boolean zeroFir, String outsideLimitsPlace, String contentsOriginal,
            String contentsLanguage, @NotBlank String actionTaken, String actionReason,
            UUID ioId, boolean sexualOffence, List<@Valid Section> sections, UUID complaintId) {}

    record Section(@NotBlank String act, @NotBlank String section) {}

    record AssignIo(@NotNull UUID ioId, @jakarta.validation.constraints.Size(max = 2000) String reason) {}

    private final JdbcClient db;
    private final CaseTeam team;
    private final ProtectedReads reads;
    private final ComplaintKinds kinds;

    FirController(JdbcClient db, CaseTeam team, ProtectedReads reads, ComplaintKinds kinds) {
        this.kinds = kinds;
        this.db = db;
        this.team = team;
        this.reads = reads;
    }

    @GetMapping
    List<Map<String, Object>> list(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "100") int limit, @RequestParam(defaultValue = "0") int offset) {
        if (limit < 1 || limit > 200 || offset < 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be 1 to 200 and offset 0 or more");
        return db.sql("select id, fir_year, fir_no, registered_at, is_zero_fir, action_taken, sexual_offence "
                        + "from fir where " + team.readableFirsSql() + " order by registered_at desc, id limit ? offset ?")
                .params(CaseTeam.user(jwt), CaseTeam.user(jwt), limit, offset).query().listOfRows();
    }

    /** The complaint text names the victim, so it is withheld from anyone outside the case team on protected cases; the team's reads are logged. */
    @GetMapping("/{id}")
    Map<String, Object> one(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        if (!team.canReadFir(CaseTeam.user(jwt), id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var fir = db.sql("select * from fir where id = ?").param(id).query().listOfRows().stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var out = new java.util.LinkedHashMap<>(fir);
        boolean protectedCase = team.identityProtected(id);
        boolean onTeam = team.includes(CaseTeam.user(jwt), id);
        boolean withheld = protectedCase && !onTeam;
        if (withheld) out.put("contents_original", null);
        else if (protectedCase) reads.fir(CaseTeam.user(jwt), id, "fir_text");
        out.put("contents_withheld", withheld);
        out.put("victim_protected", protectedCase);   // the AI fact check is not offered on such a case (FactCheck.tsx)
        out.put("case_team", onTeam);                 // the parts only the case team reads are not shown to others
        out.put("io_name", fir.get("io_id") == null ? null
                : db.sql("select full_name from app_user where id = ?").param(fir.get("io_id")).query(String.class).single());
        out.put("sections", db.sql("select act, section from fir_section where fir_id = ? order by act, section")
                .param(id).query().listOfRows());
        return out;
    }

    @PostMapping
    @Transactional
    ResponseEntity<Map<String, UUID>> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NewFir f) {
        UUID me = CaseTeam.user(jwt);
        team.requireStationStaff(me, f.stationId);
        if (f.ioId != null && !team.canBeIo(f.ioId, f.stationId))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The IO must be an active IO or SHO of this police station.");
        Object received = f.informationReceivedAt, contents = f.contentsOriginal, language = f.contentsLanguage;
        boolean sexualOffence = f.sexualOffence, identityProtected = false;
        if (f.complaintId != null) {
            // from a signed complaint of this station: the FIR carries its text and time of receipt unchanged
            var c = db.sql("select station_id, received_at, text_original, text_language, signed_at, outcome, kind, recorded_by from complaint where id = ? for update")
                    .param(f.complaintId).query().listOfRows().stream().findFirst().orElse(null);
            if (c == null || !f.stationId.equals(c.get("station_id"))) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No such complaint at this police station.");
            if (c.get("signed_at") == null) throw new ResponseStatusException(HttpStatus.CONFLICT, "The informant has not signed the complaint yet (BNSS 173(1)).");
            if (c.get("outcome") != null) throw new ResponseStatusException(HttpStatus.CONFLICT, "This complaint is already closed.");
            if (kinds.protectsIdentity(c.get("kind"))) {
                // BNS 72: only those who may read the information register it, and the FIR protects the victim's identity
                if (!me.equals(c.get("recorded_by")) && !team.supervisesStation(me, f.stationId))
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the officer who wrote it down, the station's supervisors or the case team handle this complaint (BNS 72).");
                identityProtected = true;
                // only a sexual offence starts the BNSS 193(2) two-month limit; an acid attack is protected without it
                if (ComplaintController.SEXUAL_OFFENCE.equals(c.get("kind"))) sexualOffence = true;
            }
            received = c.get("received_at");
            contents = c.get("text_original");
            language = c.get("text_language");
        } else if (f.informationReceivedAt == null || f.contentsOriginal == null || !VisibleTextConfig.hasVisible(f.contentsOriginal) || f.contentsLanguage == null || f.contentsLanguage.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The information, its language and the time it was received are needed.");
        // when the offence happened (optional): it decides BNS or IPC (BNS 358, Article 20(1)); it cannot follow the information
        if (f.occurrenceFrom != null && f.occurrenceTo != null && f.occurrenceTo.isBefore(f.occurrenceFrom))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The offence cannot end before it began.");
        OffsetDateTime lastly = f.occurrenceTo != null ? f.occurrenceTo : f.occurrenceFrom;
        if (lastly != null && db.sql("select ?::timestamptz > ?::timestamptz + interval '1 minute'").params(lastly, received).query(Boolean.class).single())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The offence cannot be after the time the information was received.");
        UUID id = db.sql("""
                insert into fir (station_id, fir_year, fir_no, gd_entry_no, registered_at, information_received_at,
                  occurrence_from, occurrence_to, is_zero_fir, outside_limits_place, contents_original, contents_language, action_taken,
                  action_reason, io_id, sexual_offence, identity_protected)
                values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?) returning id""")
                .params(f.stationId, f.firYear, f.firNo, f.gdEntryNo, f.registeredAt, received, f.occurrenceFrom, f.occurrenceTo,
                        f.zeroFir, f.outsideLimitsPlace, contents, language, f.actionTaken,
                        f.actionReason, f.ioId, sexualOffence, identityProtected)
                .query(UUID.class).single();
        if (f.complaintId != null)
            db.sql("update complaint set outcome = 'fir', fir_id = ?, outcome_at = clock_timestamp(), outcome_by = ? where id = ?").params(id, me, f.complaintId).update();
        if (f.ioId != null)
            db.sql("insert into fir_io_assignment (fir_id, to_io, assigned_by) values (?,?,?)").params(id, f.ioId, me).update();
        if (f.sections != null) {
            // with the offence date given, the sections follow it as added ones do (BNS 358; weekly review 21 Nov): no BNS
            // section for an offence before 1 July 2024, no IPC one for an offence from that day
            String law = f.occurrenceFrom == null ? "unknown" : db.sql("select fir_offence_law(?)").param(id).query(String.class).single();
            for (Section s : f.sections) {
                // a number, as the form and a section added later require: typed words never sit in a section (breaker, session 181)
                if (!SectionController.SECTION.matcher(s.section.trim()).matches())
                    throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Write the section as a number, like 103(1) or 21(b).");
                if ("BNS".equals(s.act) && law.equals("old"))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The offence is before 1 July 2024, so the IPC applies, not the BNS (BNS 358).");
                if ("IPC".equals(s.act) && law.equals("new"))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The offence is from 1 July 2024, so the BNS applies, not the IPC (BNS 358).");
            }
            for (Section s : f.sections) {
                db.sql("insert into fir_section (fir_id, act, section) values (?,?,?)")
                        .params(id, s.act, s.section.trim()).update();
            }
        }
        // the facts the desk confirmed on the signed complaint stay true for the FIR (it carries the same text, so each quote
        // still holds); not on a protected case, where the database refuses an AI result
        if (f.complaintId != null && !identityProtected && !team.identityProtected(id))
            db.sql("""
                    insert into fir_fact (fir_id, kind, value, ai_value, quote, ai_request_id, confirmed_by, confirmed_at)
                    select ?, kind, value, ai_value, quote, ai_request_id, confirmed_by, confirmed_at from complaint_fact where complaint_id = ?""")
                    .params(id, f.complaintId).update();
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    /** Officers who can be made IO of this FIR (active IOs and SHOs of its station). For the case team. */
    @GetMapping("/{id}/io-candidates")
    List<Map<String, Object>> ioCandidates(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        team.requireTeam(CaseTeam.user(jwt), id);
        return db.sql("""
                select u.id, u.full_name, u.rank, u.role from app_user u join fir f on f.station_id = u.station_id
                where f.id = ? and u.active and """ + team.caseLead("u") + " order by u.full_name").param(id).query().listOfRows();
    }

    /**
     * Assigns the IO, or gives the case to another IO. Only the SHO of the station or the SP of the district.
     * A change from one IO to another needs a written reason (10+ characters). Every assignment is kept.
     */
    @PostMapping("/{id}/io")
    @Transactional
    ResponseEntity<Void> assignIo(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody AssignIo a) {
        UUID me = CaseTeam.user(jwt);
        team.requireSupervisor(me, id);
        var fir = db.sql("select station_id, io_id from fir where id = ? for update").param(id).query().singleRow();
        UUID from = (UUID) fir.get("io_id");
        String reason = VisibleTextConfig.optional(a.reason);
        if (a.ioId.equals(from)) throw new ResponseStatusException(HttpStatus.CONFLICT, "This officer is already the IO.");
        if (!team.canBeIo(a.ioId, (UUID) fir.get("station_id")))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The IO must be an active IO or SHO of this police station.");
        if (from != null && (reason == null || reason.length() < 10))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Give the reason for changing the IO (at least 10 characters).");
        db.sql("update fir set io_id = ? where id = ?").params(a.ioId, id).update();
        db.sql("insert into fir_io_assignment (fir_id, from_io, to_io, assigned_by, reason) values (?,?,?,?,?)")
                .params(id, from, a.ioId, me, reason).update();
        return ResponseEntity.noContent().build();
    }

    /** Who was IO when, newest first. */
    @GetMapping("/{id}/io-history")
    List<Map<String, Object>> ioHistory(@PathVariable UUID id) {
        return db.sql("""
                select a.at, f.full_name as from_name, t.full_name as to_name, b.full_name as assigned_by_name, a.reason
                from fir_io_assignment a left join app_user f on f.id = a.from_io join app_user t on t.id = a.to_io
                join app_user b on b.id = a.assigned_by where a.fir_id = ? order by a.at desc, a.id""").param(id).query().listOfRows();
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Map<String, String>> rejected(DataIntegrityViolationException e) {
        return ResponseEntity.badRequest().body(Map.of("error", "The database rejected this FIR (a rule or a duplicate)."));
    }
}
