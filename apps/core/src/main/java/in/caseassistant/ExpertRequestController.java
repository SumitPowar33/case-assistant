package in.caseassistant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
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

/**
 * Forensic and medical requests (design board 16, V44): requests sent to a lab or a hospital and the steps until the
 * report is back. The list is of the cases the caller may open (case team, station readers); writing is for the case
 * team. Steps are kept as written; the status of a request is its newest step. A request with no report for the days of
 * the policy {@code expert_reminder_days} of its FIR's station (30 nationally; a unit may only choose fewer), counted from
 * the request or from the newest reminder sent, is marked "reminder due" (the officer decides to send it; the screen drafts
 * the letter). A report not yet received is a gap of the readiness check
 * ({@code ReadinessController}). A request that names an item says where the item is by the property register, and is
 * marked when a step says the sample went but no hand-over of it to a lab is written there since the request was sent
 * (the custody log is the proof of the sample's chain; the officer writes the hand-over). Nothing here judges a report.
 */
@RestController
class ExpertRequestController {
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    record NewRequest(@NotBlank @Pattern(regexp = "forensic|medical") String kind, @NotBlank @Size(min = 2, max = 200) String subject,
            @NotBlank @Size(min = 2, max = 160) String sentTo, @NotBlank String date, String evidenceId) {}

    record NewStep(@NotBlank @Pattern(regexp = "at_lab|sample_sent|report_received|reminder_sent") String status, @NotBlank String date,
            @Size(max = 500) String note) {}

    private final JdbcClient db;
    private final CaseTeam team;

    private final ProtectedReads reads;

    ExpertRequestController(JdbcClient db, CaseTeam team, ProtectedReads reads) {
        this.reads = reads;
        this.db = db;
        this.team = team;
    }

    @GetMapping("/api/expert-requests")
    Map<String, Object> list(@AuthenticationPrincipal Jwt jwt) {
        UUID me = CaseTeam.user(jwt);
        var rows = db.sql("""
                select r.id, r.fir_id, r.kind, r.subject, r.sent_to, r.sent_on, fir.fir_no, fir.fir_year, s.name as station,
                       n.status, n.on_date as status_on, n.note, e.label as evidence_label,
                       (select max(on_date) from expert_request_step where request_id = r.id and status = 'reminder_sent') as reminded_on,
                       cp.place as item_place, cp.id is not null as item_handed_over,
                       -- a step says the sample went, but the property register shows no hand-over of the item to a lab (or, for a
                       -- medical request, elsewhere: a hospital is not a lab on its list) since the request was sent
                       e.id is not null and exists (select 1 from expert_request_step where request_id = r.id and status in ('sample_sent', 'at_lab', 'report_received'))
                         and not exists (select 1 from custody_event c where c.item_id = e.id and ist_date(c.at) >= r.sent_on
                                         and (c.place = 'lab' or (r.kind = 'medical' and c.place = 'other'))) as sample_not_logged,
                       effective_policy_days(fir.station_id, 'expert_reminder_days', 30) as reminder_days,
                       identity_protected_case(fir.id) as protected_case,
                       -- as on the property register: a person masked by hand withholds them too (breaker 12 Dec 2026)
                       (identity_protected_case(fir.id) or exists (select 1 from person p where p.fir_id = fir.id and p.identity_masked))
                         and not (""" + team.includesSql("fir.id") + """
                       ) as withheld
                from expert_request r
                join fir on fir.id = r.fir_id
                join police_station s on s.id = fir.station_id
                left join evidence_item e on e.id = r.evidence_item_id
                left join lateral (select id, place from custody_event where item_id = e.id order by at desc, id desc limit 1) cp on true
                left join lateral (select * from expert_request_step where request_id = r.id and status <> 'reminder_sent'
                                   order by recorded_at desc, id desc limit 1) n on true
                where """ + " " + team.canReadFirSql() + """
                 order by (n.status = 'report_received') nulls first, r.sent_on, r.id limit 500""").params(me, me).query().listOfRows();
        LocalDate today = LocalDate.now(IST);
        var counts = new LinkedHashMap<String, Integer>();
        for (String k : List.of("open", "reminder_due", "report_received", "sample_not_logged")) counts.put(k, 0);
        for (var r : rows) {
            // where the named item is by its newest hand-over, as the property register says it (a code, never the hand-over's words)
            String place = (String) r.remove("item_place");
            boolean handed = (Boolean) r.remove("item_handed_over");
            r.put("item_status", r.get("evidence_label") == null ? null : PropertyController.status(place, handed));
            if (Boolean.TRUE.equals(r.get("sample_not_logged"))) counts.merge("sample_not_logged", 1, Integer::sum);
            // the subject, note and lab or hospital of a protected case can name the victim (BNS 72; the final report's index
            // withholds the lab too, weekly review 12 Dec 2026): the station's readers outside the case team do not see them
            boolean protectedCase = (Boolean) r.remove("protected_case");
            if (Boolean.TRUE.equals(r.get("withheld"))) {
                r.put("subject", null);
                r.put("note", null);
                r.put("sent_to", null);
            } else if (protectedCase) {
                reads.fir(me, (UUID) r.get("fir_id"), "lab");
            }
            boolean done = "report_received".equals(r.get("status"));
            LocalDate sent = ((java.sql.Date) r.get("sent_on")).toLocalDate();
            LocalDate from = r.get("reminded_on") instanceof java.sql.Date d && d.toLocalDate().isAfter(sent) ? d.toLocalDate() : sent;
            r.put("days_waiting", done ? null : ChronoUnit.DAYS.between(sent, today));
            // the days run again from the newest reminder sent, so a reminder sent stops the mark until they have passed once more
            boolean due = !done && ChronoUnit.DAYS.between(from, today) >= ((Number) r.get("reminder_days")).intValue();
            r.put("reminder_due", due);
            counts.merge(done ? "report_received" : "open", 1, Integer::sum);
            if (due) counts.merge("reminder_due", 1, Integer::sum);
        }
        return Map.of("requests", rows, "counts", counts);
    }

    @GetMapping("/api/firs/{firId}/expert-requests/{id}/steps")
    List<Map<String, Object>> steps(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId, @PathVariable UUID id) {
        UUID me = CaseTeam.user(jwt);
        team.requireTeam(me, firId);
        var steps = db.sql("select id, status, on_date, note, recorded_at from expert_request_step where request_id = ? and fir_id = ? order by recorded_at, id")
                .params(id, firId).query().listOfRows();
        if (steps.stream().anyMatch(x -> x.get("note") != null) && team.identityProtected(firId)) reads.fir(me, firId, "lab");
        return steps;
    }

    @PostMapping("/api/firs/{firId}/expert-requests")
    @Transactional
    ResponseEntity<Map<String, Object>> add(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId, @Valid @RequestBody NewRequest r) {
        UUID me = CaseTeam.user(jwt);
        team.requireTeam(me, firId);
        LocalDate on = pastDate(r.date);
        UUID evidence = optionalId(r.evidenceId);
        // an item is examined after it was seized, or its chain of custody would begin at the lab (breaker 6 Dec 2026)
        if (evidence != null && db.sql("select ist_date(seized_at) > ? from evidence_item where id = ? and fir_id = ?").params(on, evidence, firId)
                .query(Boolean.class).optional().orElse(false))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The request cannot be sent before the item was seized.");
        try {
            UUID id = db.sql("""
                    insert into expert_request (fir_id, kind, subject, sent_to, sent_on, evidence_item_id, recorded_by)
                    values (?, ?, ?, ?, ?, ?, ?) returning id""")
                    .params(firId, r.kind, r.subject.trim(), r.sentTo.trim(), on, evidence, me).query(UUID.class).single();
            db.sql("insert into expert_request_step (request_id, fir_id, status, on_date, recorded_by) values (?, ?, 'sent', ?, ?)").params(id, firId, on, me).update();
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
        } catch (DataIntegrityViolationException notOfThisCase) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The evidence item must belong to this case.");
        }
    }

    @PostMapping("/api/firs/{firId}/expert-requests/{id}/steps")
    @Transactional
    ResponseEntity<Map<String, Object>> step(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId, @PathVariable UUID id, @Valid @RequestBody NewStep s) {
        UUID me = CaseTeam.user(jwt);
        team.requireTeam(me, firId);
        // the request's row is locked, so steps sent at once cannot put one after the report (breaker 5 Dec 2026); a lock fires no trigger
        LocalDate sentOn = db.sql("select sent_on from expert_request where id = ? and fir_id = ? for no key update").params(id, firId).query(LocalDate.class).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No such request in this case."));
        LocalDate on = pastDate(s.date);
        if (on.isBefore(sentOn)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The date cannot be before the request was sent.");
        if (db.sql("select count(*) from expert_request_step where request_id = ? and status = 'report_received'").param(id).query(Long.class).single() > 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The report has already been received for this request.");
        // one reminder a day: two clicks on "reminder sent" must not write it twice in a log kept as written (breaker 6 Dec 2026)
        if ("reminder_sent".equals(s.status) && db.sql("select count(*) from expert_request_step where request_id = ? and status = 'reminder_sent' and on_date = ?")
                .params(id, on).query(Long.class).single() > 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A reminder is already recorded for this request on that day.");
        String note = VisibleTextConfig.optional(s.note);
        UUID stepId = db.sql("insert into expert_request_step (request_id, fir_id, status, on_date, note, recorded_by) values (?, ?, ?, ?, ?, ?) returning id")
                .params(id, firId, s.status, on, note, me).query(UUID.class).single();
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", stepId));
    }

    /** The day of the step: a real date, not in the future (Indian time). */
    private static LocalDate pastDate(String text) {
        try {
            LocalDate d = LocalDate.parse(text);
            if (d.isAfter(LocalDate.now(IST))) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The date cannot be in the future.");
            return d;
        } catch (DateTimeException bad) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The date must be written as YYYY-MM-DD.");
        }
    }

    private static UUID optionalId(String text) {
        if (text == null || text.isBlank()) return null;
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException bad) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An id must be one of this case.");
        }
    }
}
