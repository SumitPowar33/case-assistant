package in.caseassistant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * The copies of the final report for the accused (BNSS 193(8) and 230; CrPC 173(7) and 207 for an FIR registered before
 * 1 July 2024, India time), and the officer's request to the Magistrate to leave a part of a statement out of them
 * (BNSS 193(7), CrPC 173(6), V78), with the record of which accused's copy went to the court or the accused, and when
 * (V79). For the case team only.
 *
 * <p>A part is words of one statement exactly as kept; the statement is never changed. A request is kept as written and
 * taken back only with a reason. While it stands, the server takes those words out of every text of every accused's copy
 * (the statements, the report and the FIR, also where they are repeated in other spacing, letter case, Unicode form,
 * digits, quote marks or dashes, or with hidden characters inside), so neither the words nor the officer's reasons reach
 * a copy. The Magistrate decides (BNSS 230, first proviso).
 *
 * <p>Where the statement has a checked English translation (V52), the officer marks in it the words that say the same
 * (V80); they are taken out of every text of a copy as well. The translation itself goes into a copy only when asked for,
 * only if it was checked by the signing, only once every standing request on every statement of the case not made in
 * English has words marked in its checked translation (until then the English words are not known, so no translation can be searched for them), and not where
 * words asked to be left out of another statement stand in this one: those are not marked in its translation.
 *
 * <p>A copy is prepared only from a signed report, and holds the case as it stood at its signing: what is recorded later
 * goes with a further report (BNSS 193(9)). On a case that protects the victim's identity, or with a person masked by hand,
 * a copy holds the index only: no statement, report, FIR text or name (BNS 72, POCSO 23); the officer prepares the copies
 * under the court's direction.
 */
@RestController
@RequestMapping("/api/firs/{firId}/final-report")
class AccusedCopyController {
    static final String WITHHELD = "[withheld]";
    static final int SHORTEST_PART = 10;
    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

    record Part(@NotNull UUID statementId, @NotNull @Size(max = 20000) String passage,   // a passage and a reason of nothing visible are refused by the checks below, with their own words
                @NotBlank @Pattern(regexp = "not_relevant|not_essential") String ground, @NotNull @Size(max = 2000) String reason) {}
    record TakeBack(@NotNull @Size(max = 2000) String reason) {}
    record Translated(@NotNull @Size(max = 20000) String passage) {}
    record Given(@NotNull UUID personId, @NotBlank @Pattern(regexp = "court|accused") String to, @NotNull LocalDate on, Boolean translations) {}
    record NotGiven(@NotBlank @Pattern(regexp = "wrong_accused|wrong_day|wrong_receiver|not_given|wrong_translation") String reason) {}

    private final JdbcClient db;
    private final CaseTeam team;
    private final ProtectedReads reads;
    private final FinalReportController report;
    private final FirCopyController firCopy;

    AccusedCopyController(JdbcClient db, CaseTeam team, ProtectedReads reads, FinalReportController report, FirCopyController firCopy) {
        this.db = db;
        this.team = team;
        this.reads = reads;
        this.report = report;
        this.firCopy = firCopy;
    }

    /** The requests of the case (standing and taken back), with what the note to the Magistrate and the copies screen need. */
    @GetMapping("/exclusions")
    Map<String, Object> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId) {
        UUID me = CaseTeam.user(jwt);
        team.requireTeam(me, firId);
        var rows = db.sql("""
                select x.id, x.statement_id, p.label, s.recorded_at as statement_recorded_at, x.passage, x.ground, x.reason, x.recorded_at,
                       u.full_name as recorded_by_name, w.reason as withdrawn_reason, w.withdrawn_at, wu.full_name as withdrawn_by_name,
                       t.translated_text as translation
                from statement_exclusion x join witness_statement s on s.id = x.statement_id join person p on p.id = s.person_id
                join app_user u on u.id = x.recorded_by left join statement_translation t on t.statement_id = s.id
                left join statement_exclusion_withdrawal w on w.exclusion_id = x.id left join app_user wu on wu.id = w.withdrawn_by
                where x.fir_id = ? order by p.label, s.recorded_at, x.recorded_at, x.id""").param(firId).query().listOfRows();
        boolean withheld = report.namesWithheld(firId);
        // the parts are words of statements, so on a protected case seeing them is a read of the statements
        if (withheld && !rows.isEmpty()) reads.fir(me, firId, "statements");
        var out = new LinkedHashMap<String, Object>();
        out.put("exclusions", rows);
        out.put("translationWords", db.sql("""
                select m.exclusion_id, m.passage, m.recorded_at, u.full_name as recorded_by_name
                from translation_exclusion m join statement_exclusion x on x.id = m.exclusion_id join app_user u on u.id = m.recorded_by
                where x.fir_id = ? order by m.recorded_at, m.id""").param(firId).query().listOfRows());
        out.put("translated", db.sql("""
                select exists (select 1 from statement_translation t join witness_statement s on s.id = t.statement_id where s.fir_id = ?)""")
                .param(firId).query(Boolean.class).single());
        out.put("head", db.sql("""
                select f.fir_no, f.fir_year, s.name as station, io.full_name as io_name, io.rank as io_rank,
                       """ + FinalReportController.LAW + """
                       ,
                       (select c.court from chargesheet c where c.fir_id = f.id and not exists (select 1 from chargesheet n where n.supersedes = c.id)
                        order by c.recorded_at desc limit 1) as court
                from fir f join police_station s on s.id = f.station_id left join app_user io on io.id = f.io_id where f.id = ?""")
                .param(firId).query().singleRow());
        out.put("accused", db.sql("""
                select id, label, case when person_masked(role, identity_masked, fir_id) then null else full_name end as name
                from person where fir_id = ? and role = 'accused' order by label, id""").param(firId).query().listOfRows());
        var signedOn = signedOn(firId);
        out.put("signed", signedOn != null);
        out.put("signedOn", signedOn);
        out.put("translationsAsked", mayHoldTranslations(firId));
        out.put("given", db.sql("""
                select g.id, g.person_id, p.label, g.given_to, g.given_on, g.with_translations, g.recorded_at, u.full_name as recorded_by_name,
                       w.reason as withdrawn_reason, w.withdrawn_at, wu.full_name as withdrawn_by_name,
                       (select count(distinct e.id) from statement_exclusion e
                          -- the day it was asked, and each day words of its translation were marked
                          cross join lateral (select e.recorded_at as at union all
                                              select m.recorded_at from translation_exclusion m where m.exclusion_id = e.id) a
                          where e.fir_id = g.fir_id
                          and (a.at > g.recorded_at or ist_date(a.at) > g.given_on
                               -- after the signing on the day of the copy: which came first that day is not kept, so say so
                               or ist_date(a.at) = g.given_on
                                  and a.at > (select r.updated_at from final_report_draft r where r.fir_id = g.fir_id and r.status = 'signed'))
                          and not exists (select 1 from statement_exclusion_withdrawal x where x.exclusion_id = e.id)) as parts_asked_after
                from accused_copy_given g join person p on p.id = g.person_id join app_user u on u.id = g.recorded_by
                left join accused_copy_given_withdrawal w on w.given_id = g.id left join app_user wu on wu.id = w.withdrawn_by
                where g.fir_id = ? order by p.label, g.given_on, g.recorded_at, g.id""").param(firId).query().listOfRows());
        out.put("namesWithheld", withheld);
        return out;
    }

    @PostMapping("/exclusions")
    ResponseEntity<Map<String, Object>> ask(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId, @Valid @RequestBody Part x) {
        UUID me = CaseTeam.user(jwt);
        team.requireTeam(me, firId);
        String said = db.sql("select original_text from witness_statement where id = ? and fir_id = ?").params(x.statementId, firId)
                .query(String.class).optional().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        String passage = trimmed(x.passage), reason = reason(x.reason);
        if (tooShort(passage)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Copy at least 10 characters of the statement.");
        passage = asKept(said, passage);
        if (!said.contains(passage))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The words to leave out must be copied exactly from that statement.");
        if (db.sql("""
                select exists (select 1 from statement_exclusion e where e.statement_id = ? and e.passage = ?
                  and not exists (select 1 from statement_exclusion_withdrawal w where w.exclusion_id = e.id))""")
                .params(x.statementId, passage).query(Boolean.class).single())
            throw alreadyAsked();
        UUID id;
        try {
            id = db.sql("""
                    insert into statement_exclusion (fir_id, statement_id, passage, ground, reason, recorded_by) values (?,?,?,?,?,?) returning id""")
                    .params(firId, x.statementId, passage, x.ground, reason, me).query(UUID.class).single();
        } catch (DuplicateKeyException atOnce) {   // another save of the same words got there first (V79)
            throw alreadyAsked();
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    @PostMapping("/exclusions/{exclusionId}/withdraw")
    ResponseEntity<Map<String, Object>> takeBack(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId, @PathVariable UUID exclusionId,
            @Valid @RequestBody TakeBack x) {
        UUID me = CaseTeam.user(jwt);
        team.requireTeam(me, firId);
        if (!db.sql("select exists (select 1 from statement_exclusion where id = ? and fir_id = ?)").params(exclusionId, firId).query(Boolean.class).single())
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        try {
            db.sql("insert into statement_exclusion_withdrawal (exclusion_id, reason, withdrawn_by) values (?,?,?)")
                    .params(exclusionId, reason(x.reason), me).update();
        } catch (DuplicateKeyException twice) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This request was already taken back.");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", exclusionId));
    }

    /** Words of the statement's checked translation that say what the request asks to be left out (V80). */
    @PostMapping("/exclusions/{exclusionId}/translation")
    ResponseEntity<Map<String, Object>> mark(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId, @PathVariable UUID exclusionId,
            @Valid @RequestBody Translated x) {
        UUID me = CaseTeam.user(jwt);
        team.requireTeam(me, firId);
        var request = db.sql("""
                select t.translated_text, exists (select 1 from statement_exclusion_withdrawal w where w.exclusion_id = e.id) as taken_back
                from statement_exclusion e left join statement_translation t on t.statement_id = e.statement_id
                where e.id = ? and e.fir_id = ?""").params(exclusionId, firId).query().listOfRows().stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        String translation = (String) request.get("translated_text");
        if (translation == null) throw new ResponseStatusException(HttpStatus.CONFLICT, "This statement has no checked translation.");
        if ((Boolean) request.get("taken_back")) throw new ResponseStatusException(HttpStatus.CONFLICT, "This request was already taken back.");
        String passage = trimmed(x.passage);
        if (tooShort(passage)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Copy at least 10 characters of the translation.");
        passage = asKept(translation, passage);
        if (!translation.contains(passage))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The words must be copied exactly from the checked translation.");
        try {
            UUID id = db.sql("insert into translation_exclusion (exclusion_id, passage, recorded_by) values (?,?,?) returning id")
                    .params(exclusionId, passage, me).query(UUID.class).single();
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
        } catch (DuplicateKeyException twice) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "These words of the translation are already marked.");
        }
    }

    /** Counted as it is read and as it is searched for: a run of spaces is one space, a hidden character none. */
    private static boolean tooShort(String passage) {
        return Math.min(length(passage), length(trimmed(fold(passage).text()))) < SHORTEST_PART;
    }

    /** A text box may send other line ends than the ones kept. */
    private static String asKept(String text, String passage) {
        return text.contains(passage) ? passage : passage.replace("\r\n", "\n");
    }

    private static ResponseStatusException alreadyAsked() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "These words of the statement are already asked to be left out.");
    }

    /** The day (India) the final report was signed, null until it is; a signed report is never changed again (V41). */
    private LocalDate signedOn(UUID firId) {
        return db.sql("select ist_date(updated_at) as on_date from final_report_draft where fir_id = ? and status = 'signed'")
                .param(firId).query().listOfRows().stream().findFirst().map(r -> ((java.sql.Date) r.get("on_date")).toLocalDate()).orElse(null);
    }

    /** Whether a checked translation could be in a copy of this case (V81): then a record of a copy says yes or no. */
    private boolean mayHoldTranslations(UUID firId) {
        return db.sql("select copy_may_hold_translations(?)").param(firId).query(Boolean.class).single();
    }

    /**
     * Records that one accused's copy was submitted to the court (BNSS 193(8)) or handed to the accused (230), on a day
     * from the signing to today (V79). No free text, and no deadline: the 14 days of section 230 are the Magistrate's.
     * Where a checked translation could be in the copy, the officer says whether the translations were (V81).
     */
    @PostMapping("/given")
    ResponseEntity<Map<String, Object>> given(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId, @Valid @RequestBody Given x) {
        UUID me = CaseTeam.user(jwt);
        team.requireTeam(me, firId);
        if (!db.sql("select exists (select 1 from person where id = ? and fir_id = ? and role = 'accused')").params(x.personId, firId)
                .query(Boolean.class).single())
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var signedOn = signedOn(firId);
        if (signedOn == null) throw new ResponseStatusException(HttpStatus.CONFLICT, "A copy is recorded once the final report is signed.");
        if (x.on.isBefore(signedOn) || x.on.isAfter(LocalDate.now(INDIA)))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Give a day from the signing of the report up to today.");
        boolean may = mayHoldTranslations(firId);
        if (may && x.translations == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Say whether the checked translations were in this copy.");
        if (!may && Boolean.TRUE.equals(x.translations))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No checked translation can be in a copy of this case.");
        try {
            UUID id = db.sql("""
                    insert into accused_copy_given (fir_id, person_id, given_to, given_on, recorded_by, with_translations)
                    values (?,?,?,?,?,?) returning id""")
                    .params(firId, x.personId, x.to, x.on, me, x.translations).query(UUID.class).single();
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
        } catch (DuplicateKeyException twice) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This copy is already recorded.");
        }
    }

    @PostMapping("/given/{givenId}/withdraw")
    ResponseEntity<Map<String, Object>> notGiven(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId, @PathVariable UUID givenId,
            @Valid @RequestBody NotGiven x) {
        UUID me = CaseTeam.user(jwt);
        team.requireTeam(me, firId);
        if (!db.sql("select exists (select 1 from accused_copy_given where id = ? and fir_id = ?)").params(givenId, firId).query(Boolean.class).single())
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (x.reason.equals("wrong_translation")
                && db.sql("select with_translations is null from accused_copy_given where id = ?").param(givenId).query(Boolean.class).single())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This record has no answer about translations to correct.");
        try {
            db.sql("insert into accused_copy_given_withdrawal (given_id, reason, withdrawn_by) values (?,?,?)").params(givenId, x.reason, me).update();
        } catch (DuplicateKeyException twice) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This record was already taken back.");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", givenId));
    }

    /** From the first to the last character that is no space of any kind. */
    private static String trimmed(String text) {
        var words = WORDS.matcher(text);
        return words.find() ? words.group() : "";
    }

    /** Characters as the database counts them (an emoji is one), a run of spaces as one. */
    private static int length(String text) {
        String one = SPACES.matcher(text).replaceAll(" ");
        return one.codePointCount(0, one.length());
    }

    private static String reason(String written) {
        String reason = trimmed(written);
        if (length(reason) < 10) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Give a reason of at least 10 characters.");
        return reason;
    }

    /** Everything one accused's copy holds. {@code alsoWithheldIn} is for the officer's screen, never for the paper. */
    @GetMapping("/copies/{personId}")
    Map<String, Object> copy(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId, @PathVariable UUID personId,
            @RequestParam(defaultValue = "false") boolean translations) {
        team.requireTeam(CaseTeam.user(jwt), firId);
        var accused = db.sql("select label, full_name as name from person where id = ? and fir_id = ? and role = 'accused'")
                .params(personId, firId).query().listOfRows().stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var paper = report.print(jwt, firId);
        @SuppressWarnings("unchecked") var head = (Map<String, Object>) paper.get("head");
        if (!"signed".equals(head.get("status")))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The copies for the accused are prepared from the signed final report.");
        Object signedAt = head.get("signed_at");
        paper = report.paper(firId, signedAt);
        var fir = firCopy.copy(jwt, firId);
        @SuppressWarnings("unchecked") var firHead = (Map<String, Object>) fir.get("head");
        firHead.put("later_sections", db.sql("select count(*) from fir_section where fir_id = ? and added_at <= ?").params(firId, signedAt)
                .query(Long.class).single());
        boolean withheld = (Boolean) paper.get("namesWithheld");
        var statements = db.sql("""
                select s.id, p.label, p.role, p.full_name as name, s.recorded_at, u.full_name as recorded_by_name, s.language, s.medium, s.original_text as text,
                       t.translated_text as translation, t.checked_at as translation_checked_at, tu.full_name as translation_checked_by_name,
                       t.checked_at <= ? as translation_in_time
                from witness_statement s join person p on p.id = s.person_id join app_user u on u.id = s.recorded_by
                left join statement_translation t on t.statement_id = s.id left join app_user tu on tu.id = t.checked_by
                where s.fir_id = ? and s.recorded_at <= ? order by p.label, s.recorded_at, s.id""").params(signedAt, firId, signedAt).query().listOfRows();
        long later = db.sql("select count(*) from witness_statement where fir_id = ? and recorded_at > ?").params(firId, signedAt)
                .query(Long.class).single();
        var standing = db.sql("""
                select e.id, e.statement_id, e.passage from statement_exclusion e
                where e.fir_id = ? and not exists (select 1 from statement_exclusion_withdrawal w where w.exclusion_id = e.id)""")
                .param(firId).query().listOfRows();
        var marked = db.sql("""
                select e.id as exclusion_id, e.statement_id, m.passage from translation_exclusion m join statement_exclusion e on e.id = m.exclusion_id
                where e.fir_id = ? and not exists (select 1 from statement_exclusion_withdrawal w where w.exclusion_id = e.id)""")
                .param(firId).query().listOfRows();
        var enclosures = paper.get("enclosures");

        var out = new LinkedHashMap<String, Object>();
        var also = new TreeSet<String>();
        var unmarked = new TreeSet<String>();
        var leftOut = new ArrayList<Map<String, Object>>();
        if (withheld) {
            accused.put("name", null);
            statements.forEach(s -> {
                for (String hidden : List.of("name", "recorded_by_name", "text")) s.put(hidden, null);
                noTranslation(s);
                s.remove("translation_in_time");
            });
            out.put("report", null);
            out.put("fir", null);
            out.put("enclosures", enclosures);   // with no free text: the report's own rule
        } else {
            var parts = Stream.concat(standing.stream(), marked.stream()).map(e -> anySpacing((String) e.get("passage"))).toList();
            var done = marked.stream().map(m -> m.get("exclusion_id")).collect(Collectors.toSet());
            // statements not in English where a standing request has no words marked in a checked translation (none made yet
            // included): its English words are not known, so nothing was searched for them in English
            var open = standing.stream().filter(e -> !done.contains(e.get("id"))).map(e -> e.get("statement_id")).collect(Collectors.toSet());
            unmarked.addAll(db.sql("""
                    select s.id, p.label from witness_statement s join person p on p.id = s.person_id
                    where s.fir_id = ? and s.language <> 'en'""").param(firId).query().listOfRows().stream().filter(r -> open.contains(r.get("id")))
                    .map(AccusedCopyController::who).toList());
            var cleanReport = without(paper, parts);
            var cleanFir = without(fir, parts);
            if (!cleanReport.equals(without(paper, List.of()))) also.add("report");
            if (!cleanFir.equals(without(fir, List.of()))) also.add("fir");
            out.put("report", cleanReport);
            out.put("fir", cleanFir);
            out.put("enclosures", without(enclosures, parts));   // an addressee or a detail of the index may repeat a part
            for (var s : statements) {
                // told when words marked in another statement stood here too, beyond this statement's own parts
                var own = Stream.concat(standing.stream(), marked.stream()).filter(e -> e.get("statement_id").equals(s.get("id")))
                        .map(e -> anySpacing((String) e.get("passage"))).toList();
                Object ownText = without(s.get("text"), own), ownTranslation = without(s.get("translation"), own);
                Boolean inTime = (Boolean) s.remove("translation_in_time");
                s.replaceAll((key, value) -> without(value, parts));
                boolean repeats = !Objects.equals(ownText, s.get("text"));
                // while the English words of any request are unknown, no translation can be searched for them, so none is added
                String why = inTime == null ? null : !inTime ? "after_signing" : open.contains(s.get("id")) ? "not_marked"
                        : repeats ? "repeats" : !unmarked.isEmpty() ? "other_not_marked" : null;
                if (repeats || translations && why == null && !Objects.equals(ownTranslation, s.get("translation")))
                    also.add(who(s));
                if (translations && why != null)
                    leftOut.add(Map.of("label", who(s), "recorded_at", s.get("recorded_at"), "why", why));
                if (!translations || why != null) noTranslation(s);
            }
            accused.replaceAll((key, value) -> without(value, parts));
        }
        out.put("accused", accused);
        out.put("head", Map.of("fir_no", firHead.get("fir_no"), "fir_year", firHead.get("fir_year"), "station", firHead.get("station"),
                "law", firHead.get("law")));
        out.put("withheld", withheld);
        out.put("statements", statements);
        out.put("laterStatements", later);
        out.put("withheldParts", standing.size());
        out.put("alsoWithheldIn", new ArrayList<>(also));
        out.put("translationUnmarked", new ArrayList<>(unmarked));
        out.put("translationsLeftOut", leftOut);
        return out;
    }

    /** The person's label as the officer's lines name them; a person may have none. */
    private static String who(Map<String, Object> statement) {
        return Objects.toString(statement.get("label"), "—");
    }

    private static void noTranslation(Map<String, Object> statement) {
        for (String key : List.of("translation", "translation_checked_at", "translation_checked_by_name")) statement.put(key, null);
    }

    private static final java.util.regex.Pattern SPACES = java.util.regex.Pattern.compile("\\s+", java.util.regex.Pattern.UNICODE_CHARACTER_CLASS);
    /** From the first to the last character that is no space of any kind (a no-break space too). */
    private static final java.util.regex.Pattern WORDS = java.util.regex.Pattern.compile("(?s)\\S(.*\\S)?", java.util.regex.Pattern.UNICODE_CHARACTER_CLASS);

    /** A text as it is compared, and for each of its characters the place in the text as written that it came from. */
    record Folded(String text, int[] from, int[] to) {}

    /** Joiners, soft hyphens, direction marks and the like: they change nothing a reader sees as a different word. */
    private static boolean hidden(int c) {
        return Character.getType(c) == Character.FORMAT || c == 0x034F || (c >= 0xFE00 && c <= 0xFE0F) || (c >= 0xE0100 && c <= 0xE01EF);
    }

    private static boolean mark(int c) {
        int type = Character.getType(c);
        return type == Character.NON_SPACING_MARK || type == Character.COMBINING_SPACING_MARK || type == Character.ENCLOSING_MARK;
    }

    /**
     * No hidden characters, one Unicode form (NFKD, a letter with its marks at a time), a run of spaces or line ends as
     * one space, plain digits, quote marks and dashes: the same words typed on another keyboard compare as the same. Decomposed, never composed, so words copied
     * out of a text are still found in it.
     */
    static Folded fold(String text) {
        var out = new StringBuilder();
        var from = new ArrayList<Integer>();
        var to = new ArrayList<Integer>();
        for (int i = 0; i < text.length(); ) {
            int start = i, c = text.codePointAt(i);
            i += Character.charCount(c);
            if (hidden(c)) continue;
            var letter = new StringBuilder().appendCodePoint(c);
            int end = i;
            while (i < text.length()) {
                int next = text.codePointAt(i);
                if (!hidden(next) && !mark(next)) break;
                i += Character.charCount(next);
                if (!hidden(next)) {
                    letter.appendCodePoint(next);
                    end = i;
                }
            }
            for (char each : Normalizer.normalize(letter, Normalizer.Form.NFKD).toCharArray()) {
                if (space(each) && !out.isEmpty() && out.charAt(out.length() - 1) == ' ') {
                    to.set(to.size() - 1, end);
                    continue;
                }
                out.append(plain(each));
                from.add(start);
                to.add(end);
            }
        }
        return new Folded(out.toString(), from.stream().mapToInt(Integer::intValue).toArray(), to.stream().mapToInt(Integer::intValue).toArray());
    }

    /** A space or line end of any kind, as {@link #SPACES} knows them. */
    private static boolean space(char c) {
        return Character.isSpaceChar(c) || (c >= '\t' && c <= '\r') || c == 0x85;
    }

    private static char plain(char c) {
        if (space(c)) return ' ';
        if (Character.isDigit(c)) return (char) ('0' + Character.digit(c, 10));
        if ("\u2018\u2019\u201A\u201B\u02BC\u2032".indexOf(c) >= 0) return '\'';
        if ("\u201C\u201D\u201E\u201F\u2033".indexOf(c) >= 0) return '"';
        if ("\u2010\u2011\u2012\u2013\u2014\u2015\u2212".indexOf(c) >= 0) return '-';
        return c;
    }

    /** The words of a part, wherever they stand: any run of spaces or line ends between them, in either letter case. */
    static java.util.regex.Pattern anySpacing(String passage) {
        // one literal, since the spaces are folded: a pattern of a word and a gap at a time overran the stack on a long part
        return java.util.regex.Pattern.compile(trimmed(fold(passage).text()),
                java.util.regex.Pattern.LITERAL | java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.UNICODE_CASE);
    }

    /** A copy of an answer (maps, lists and values) with every part taken out of every text in it. */
    static Object without(Object value, List<java.util.regex.Pattern> parts) {
        if (value instanceof String text) return cut(text, parts);
        if (value instanceof List<?> list) return list.stream().map(v -> without(v, parts)).toList();
        if (value instanceof Map<?, ?> map) {
            var copy = new LinkedHashMap<Object, Object>();
            map.forEach((k, v) -> copy.put(k, without(v, parts)));
            return copy;
        }
        return value;
    }

    /** The text with every place any part matches replaced; places that overlap or touch become one mark. */
    static String cut(String text, List<java.util.regex.Pattern> parts) {
        if (parts.isEmpty()) return text;
        var found = new ArrayList<int[]>();
        var read = fold(text);
        for (var part : parts) {
            var m = part.matcher(read.text());
            // start again one character on, so a part that overlaps its own last place leaves no tail behind
            for (int from = 0; from < read.text().length() && m.find(from); from = m.start() + 1)
                if (m.end() > m.start()) found.add(new int[] {read.from()[m.start()], read.to()[m.end() - 1]});
        }
        if (found.isEmpty()) return text;
        found.sort((a, b) -> Integer.compare(a[0], b[0]));
        var out = new StringBuilder();
        int done = 0, start = found.get(0)[0], end = found.get(0)[1];
        for (int[] each : found) {
            if (each[0] > end) {
                out.append(text, done, start).append(WITHHELD);
                done = end;
                start = each[0];
            }
            end = Math.max(end, each[1]);
        }
        return out.append(text, done, start).append(WITHHELD).append(text.substring(end)).toString();
    }
}
