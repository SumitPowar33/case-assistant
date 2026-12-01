package in.caseassistant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Collectors;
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
 * (BNSS 193(7), CrPC 173(6), V78). For the case team only.
 *
 * <p>A part is words of one statement exactly as kept; the statement is never changed. A request is kept as written and
 * taken back only with a reason. While it stands, the server takes those words out of every text of every accused's copy
 * (the statements, the report and the FIR, also where they are repeated in other spacing or letter case), so neither the
 * words nor the officer's reasons ever reach a copy. The Magistrate decides (BNSS 230, first proviso).
 *
 * <p>A copy is prepared only from a signed report, and holds the statements recorded up to its signing (later ones go
 * with a further report, BNSS 193(9)). On a case that protects the victim's identity, or with a person masked by hand,
 * a copy holds the index only: no statement, report, FIR text or name (BNS 72, POCSO 23); the officer prepares the copies
 * under the court's direction.
 */
@RestController
@RequestMapping("/api/firs/{firId}/final-report")
class AccusedCopyController {
    static final String WITHHELD = "[withheld]";
    static final int SHORTEST_PART = 10;

    record Part(@NotNull UUID statementId, @NotBlank @Size(max = 20000) String passage,
                @NotBlank @Pattern(regexp = "not_relevant|not_essential") String ground, @NotBlank @Size(max = 2000) String reason) {}
    record TakeBack(@NotBlank @Size(max = 2000) String reason) {}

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
                       u.full_name as recorded_by_name, w.reason as withdrawn_reason, w.withdrawn_at, wu.full_name as withdrawn_by_name
                from statement_exclusion x join witness_statement s on s.id = x.statement_id join person p on p.id = s.person_id
                join app_user u on u.id = x.recorded_by
                left join statement_exclusion_withdrawal w on w.exclusion_id = x.id left join app_user wu on wu.id = w.withdrawn_by
                where x.fir_id = ? order by p.label, s.recorded_at, x.recorded_at, x.id""").param(firId).query().listOfRows();
        boolean withheld = report.namesWithheld(firId);
        // the parts are words of statements, so on a protected case seeing them is a read of the statements
        if (withheld && !rows.isEmpty()) reads.fir(me, firId, "statements");
        var out = new LinkedHashMap<String, Object>();
        out.put("exclusions", rows);
        out.put("head", db.sql("""
                select f.fir_no, f.fir_year, s.name as station, io.full_name as io_name, io.rank as io_rank,
                       case when ist_date(f.registered_at) < date '2024-07-01' then 'crpc' else 'bnss' end as law,
                       (select c.court from chargesheet c where c.fir_id = f.id and not exists (select 1 from chargesheet n where n.supersedes = c.id)
                        order by c.recorded_at desc limit 1) as court
                from fir f join police_station s on s.id = f.station_id left join app_user io on io.id = f.io_id where f.id = ?""")
                .param(firId).query().singleRow());
        out.put("accused", db.sql("""
                select id, label, case when person_masked(role, identity_masked, fir_id) then null else full_name end as name
                from person where fir_id = ? and role = 'accused' order by label, id""").param(firId).query().listOfRows());
        out.put("signed", db.sql("select exists (select 1 from final_report_draft where fir_id = ? and status = 'signed')")
                .param(firId).query(Boolean.class).single());
        out.put("namesWithheld", withheld);
        return out;
    }

    @PostMapping("/exclusions")
    ResponseEntity<Map<String, Object>> ask(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId, @Valid @RequestBody Part x) {
        UUID me = CaseTeam.user(jwt);
        team.requireTeam(me, firId);
        String said = db.sql("select original_text from witness_statement where id = ? and fir_id = ?").params(x.statementId, firId)
                .query(String.class).optional().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var words = WORDS.matcher(x.passage);
        String passage = words.find() ? words.group() : "", reason = reason(x.reason);
        // counted as it is searched for: a run of spaces is one space
        if (SPACES.matcher(passage).replaceAll(" ").length() < SHORTEST_PART)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Copy at least 10 characters of the statement.");
        // a text box may send other line ends than the ones kept
        if (!said.contains(passage)) passage = passage.replace("\r\n", "\n");
        if (!said.contains(passage))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The words to leave out must be copied exactly from that statement.");
        if (db.sql("""
                select exists (select 1 from statement_exclusion e where e.statement_id = ? and e.passage = ?
                  and not exists (select 1 from statement_exclusion_withdrawal w where w.exclusion_id = e.id))""")
                .params(x.statementId, passage).query(Boolean.class).single())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "These words of the statement are already asked to be left out.");
        UUID id = db.sql("""
                insert into statement_exclusion (fir_id, statement_id, passage, ground, reason, recorded_by) values (?,?,?,?,?,?) returning id""")
                .params(firId, x.statementId, passage, x.ground, reason, me).query(UUID.class).single();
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

    private static String reason(String written) {
        String reason = written.strip();
        if (reason.length() < 10) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Give a reason of at least 10 characters.");
        return reason;
    }

    /** Everything one accused's copy holds. {@code alsoWithheldIn} is for the officer's screen, never for the paper. */
    @GetMapping("/copies/{personId}")
    Map<String, Object> copy(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId, @PathVariable UUID personId) {
        team.requireTeam(CaseTeam.user(jwt), firId);
        var accused = db.sql("select label, full_name as name from person where id = ? and fir_id = ? and role = 'accused'")
                .params(personId, firId).query().listOfRows().stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var paper = report.print(jwt, firId);
        @SuppressWarnings("unchecked") var head = (Map<String, Object>) paper.get("head");
        if (!"signed".equals(head.get("status")))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The copies for the accused are prepared from the signed final report.");
        Object signedAt = head.get("signed_at");
        var fir = firCopy.copy(jwt, firId);
        @SuppressWarnings("unchecked") var firHead = (Map<String, Object>) fir.get("head");
        boolean withheld = (Boolean) paper.get("namesWithheld");
        var statements = db.sql("""
                select s.id, p.label, p.role, p.full_name as name, s.recorded_at, u.full_name as recorded_by_name, s.language, s.medium, s.original_text as text
                from witness_statement s join person p on p.id = s.person_id join app_user u on u.id = s.recorded_by
                where s.fir_id = ? and s.recorded_at <= ? order by p.label, s.recorded_at, s.id""").params(firId, signedAt).query().listOfRows();
        long later = db.sql("select count(*) from witness_statement where fir_id = ? and recorded_at > ?").params(firId, signedAt)
                .query(Long.class).single();
        var standing = db.sql("""
                select e.statement_id, e.passage from statement_exclusion e
                where e.fir_id = ? and not exists (select 1 from statement_exclusion_withdrawal w where w.exclusion_id = e.id)""")
                .param(firId).query().listOfRows();
        var enclosures = report.enclosures(firId, withheld, signedAt);

        var out = new LinkedHashMap<String, Object>();
        var also = new TreeSet<String>();
        if (withheld) {
            accused.put("name", null);
            statements.forEach(s -> {
                for (String hidden : List.of("name", "recorded_by_name", "text")) s.put(hidden, null);
            });
            out.put("report", null);
            out.put("fir", null);
            out.put("enclosures", enclosures);   // with no free text: the report's own rule
        } else {
            var parts = standing.stream().map(e -> anySpacing((String) e.get("passage"))).toList();
            var marked = standing.stream().map(e -> e.get("statement_id")).collect(Collectors.toSet());
            paper.put("enclosures", enclosures);
            var cleanReport = without(paper, parts);
            var cleanFir = without(fir, parts);
            if (!cleanReport.equals(without(paper, List.of()))) also.add("report");
            if (!cleanFir.equals(without(fir, List.of()))) also.add("fir");
            out.put("report", cleanReport);
            out.put("fir", cleanFir);
            out.put("enclosures", without(enclosures, parts));   // an addressee or a detail of the index may repeat a part
            for (var s : statements) {
                Object said = s.get("text");
                s.replaceAll((key, value) -> without(value, parts));
                if (!marked.contains(s.get("id")) && !said.equals(s.get("text"))) also.add((String) s.get("label"));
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
        return out;
    }

    private static final java.util.regex.Pattern SPACES = java.util.regex.Pattern.compile("\\s+", java.util.regex.Pattern.UNICODE_CHARACTER_CLASS);
    /** From the first to the last character that is no space of any kind (a no-break space too). */
    private static final java.util.regex.Pattern WORDS = java.util.regex.Pattern.compile("(?s)\\S(.*\\S)?", java.util.regex.Pattern.UNICODE_CHARACTER_CLASS);

    /** The words of a part, wherever they stand: any run of spaces or line ends between them, in either letter case. */
    static java.util.regex.Pattern anySpacing(String passage) {
        String words = Arrays.stream(SPACES.split(passage.strip())).map(java.util.regex.Pattern::quote).collect(Collectors.joining("\\s+"));
        return java.util.regex.Pattern.compile(words, java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.UNICODE_CASE
                | java.util.regex.Pattern.UNICODE_CHARACTER_CLASS);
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
        var found = new ArrayList<int[]>();
        for (var part : parts) {
            var m = part.matcher(text);
            // start again one character on, so a part that overlaps its own last place leaves no tail behind
            for (int from = 0; from < text.length() && m.find(from); from = m.start() + 1) found.add(new int[] {m.start(), m.end()});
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
