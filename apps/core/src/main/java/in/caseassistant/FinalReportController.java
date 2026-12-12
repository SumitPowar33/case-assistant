package in.caseassistant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * Draft and sign the final report under BNSS 193 (design board 10, V41). The officer writes the facts in brief and the
 * evidence for the charges (the AI gateway may draft them later; a person always reads and decides), submits the draft
 * once the readiness check has been made and has no open gap, the holder of {@code chargesheet.approve} (packs
 * roles.json) approves it or returns it with a reason, and the officer who submitted it signs. Nobody approves their
 * own submission. A save that takes sentences the AI gateway drafted (feature chargesheet_draft, A6) names the gateway's
 * request in its step (V54); the officer has read and may have rewritten them. Every step is kept in an event list nobody can change. Filing with the court is recorded elsewhere
 * (chargesheets, V14).
 */
@RestController
@RequestMapping("/api/firs/{firId}/final-report")
class FinalReportController {
    /** Which law's sections a paper of the FIR cites: one registered before 1 July 2024 (India time) stays under the CrPC. */
    static final String LAW = "case when ist_date(f.registered_at) < date '2024-07-01' then 'crpc' else 'bnss' end as law";
    static final String APPROVE = "chargesheet.approve";
    /**
     * The chargesheets in force at :until (null = now). One recorded after it, supplementary or a correction, is left out
     * (BNSS 193(9)). When none was on record then, the first filing is still read, and nothing recorded after that.
     */
    private static final String CUT = "greatest(cast(:until as timestamptz), (select min(x.recorded_at) from chargesheet x where x.fir_id = c.fir_id))";
    private static final String CHARGESHEET_AS_OF = "(cast(:until as timestamptz) is null or c.recorded_at <= " + CUT + ")\n"
            + "and not exists (select 1 from chargesheet n where n.supersedes = c.id and (cast(:until as timestamptz) is null or n.recorded_at <= " + CUT + "))\n";

    record Words(@NotBlank @Pattern(regexp = "[a-z]{2,3}") String language, @Size(max = 40000) String facts, @Size(max = 40000) String evidence,
                 UUID aiRequestId) {}
    record Decision(@NotBlank @Pattern(regexp = "approve|return") String decision, @Size(max = 2000) String note) {}

    private final JdbcClient db;
    private final CaseTeam team;
    private final ReadinessController readiness;
    private final ProtectedReads reads;

    FinalReportController(JdbcClient db, CaseTeam team, ReadinessController readiness, ProtectedReads reads) {
        this.db = db;
        this.team = team;
        this.readiness = readiness;
        this.reads = reads;
    }

    /**
     * The report's facts, evidence and step notes, and the paper's seized items, are typed text that on a protected case may
     * name the victim (BNS 72, POCSO 23): the case team's read of them is logged before it is sent (weekly review 12 Dec 2026),
     * only when there is such text to show.
     */
    private void logRead(UUID me, UUID firId) {
        if (db.sql("""
                select identity_protected_case(f.id) and (exists (select 1 from final_report_draft where fir_id = f.id)
                       or exists (select 1 from evidence_item where fir_id = f.id)) from fir f where f.id = ?""").param(firId).query(Boolean.class).single())
            reads.fir(me, firId, "final_report");
    }

    private UUID stationOf(UUID firId) {
        return db.sql("select station_id from fir where id = ?").param(firId).query(UUID.class).single();
    }

    private Map<String, Object> draft(UUID firId) {
        return db.sql("select * from final_report_draft where fir_id = ?").param(firId).query().listOfRows().stream().findFirst().orElse(null);
    }

    private void event(UUID draft, UUID by, String action, String note) {
        event(draft, by, action, note, null);
    }

    private void event(UUID draft, UUID by, String action, String note, UUID aiRequest) {
        db.sql("insert into final_report_event (draft_id, by_user, action, note, ai_request) values (?,?,?,?,?)").params(draft, by, action, note, aiRequest).update();
    }

    @GetMapping
    Map<String, Object> get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId) {
        UUID me = CaseTeam.user(jwt);
        team.requireTeam(me, firId);
        var d = draft(firId);
        logRead(me, firId);
        var out = new LinkedHashMap<String, Object>();
        out.put("draft", d == null ? null : db.sql("""
                select d.id, d.language, d.facts_text, d.evidence_text, d.status, d.updated_at, s.full_name as submitted_by_name,
                       a.full_name as decided_by_name, g.full_name as signed_by_name, d.submitted_by, d.decided_by, d.signed_by
                from final_report_draft d left join app_user s on s.id = d.submitted_by left join app_user a on a.id = d.decided_by
                left join app_user g on g.id = d.signed_by where d.fir_id = ?""").param(firId).query().singleRow());
        out.put("events", d == null ? java.util.List.of() : db.sql("""
                select e.at, e.action, e.note, e.ai_request, u.full_name as by_name from final_report_event e join app_user u on u.id = e.by_user
                where e.draft_id = ? order by e.at, e.id""").param(d.get("id")).query().listOfRows());
        boolean checked = db.sql("select exists (select 1 from case_playbook where fir_id = ?)").param(firId).query(Boolean.class).single();
        out.put("readinessChecked", checked);
        out.put("openGaps", readiness.openGaps(firId));
        out.put("law", db.sql("select " + LAW + " from fir f where f.id = ?").param(firId).query(String.class).single());
        out.put("canApprove", team.canAt(me, APPROVE, stationOf(firId)));
        out.put("enclosures", enclosures(firId, namesWithheld(firId), null));
        out.put("particulars", db.sql("""
                select (select coalesce(string_agg(act || ' ' || section, ', ' order by act, section), '') from fir_section where fir_id = :f) as sections,
                       (select count(*) from person where fir_id = :f and role = 'accused') as accused,
                       (select count(*) from person where fir_id = :f and role = 'witness') as witnesses,
                       (select count(distinct person_id) from witness_statement where fir_id = :f) as statements_from,
                       (select count(*) from evidence_item where fir_id = :f) as evidence_items""")
                .param("f", firId).query().singleRow());
        return out;
    }

    /**
     * The final report as it goes to the court, in the order of the police form for a report under BNSS 193 (heading,
     * Acts and sections, the officer, the complainant, the accused sent up for trial and those not, the witnesses, the
     * property seized, the facts in brief and the evidence, the approval and the signature). Read only, from what is
     * recorded; nothing is typed again. A victim whose identity is protected (BNS 72) is named only by label, as everywhere
     * outside the case team's own screens, so the paper can be filed without masking by hand.
     */
    @GetMapping("/print")
    Map<String, Object> print(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId) {
        UUID me = CaseTeam.user(jwt);
        team.requireTeam(me, firId);
        logRead(me, firId);
        return paper(firId, null);
    }

    /**
     * The report's paper, as the case stands now ({@code until} null) or as it stood when the report was signed, for an
     * accused's copy: a section added, a person arrested, a thing seized, a statement or a paper recorded after that
     * moment goes with a further report (BNSS 193(9)). What was put on record later counts as later though dated before
     * (V82, V83: replies, certificates, seized items, hand-overs, arrests and their remand, release and corrections; older
     * rows have no such time and are read by the time written on them). A person added to the case later has no such time
     * kept and stays.
     */
    Map<String, Object> paper(UUID firId, Object until) {
        var out = new LinkedHashMap<String, Object>();
        out.put("head", db.sql("""
                select f.fir_no, f.fir_year, f.registered_at, f.information_received_at, s.name as station, dt.name as district, sp.name as state,
                       io.full_name as io_name, io.rank as io_rank,
                       (select coalesce(string_agg(act || ' ' || section, ', ' order by act, section), '') from fir_section where fir_id = f.id
                        and (cast(:until as timestamptz) is null or added_at is null or added_at <= cast(:until as timestamptz))) as sections,
                       d.status, d.facts_text, d.evidence_text, ap.full_name as approved_by, ap.rank as approved_rank, sg.full_name as signed_by, sg.rank as signed_rank,
                       case when d.status = 'signed' then d.updated_at end as signed_at,   -- as the database counts it (V79, V81): a signed report never changes
                       c.report_no, c.court, c.filed_on,
                       """ + LAW + """

                from fir f join police_station s on s.id = f.station_id left join district dt on dt.id = s.district_id join state_pack sp on sp.code = s.state_code
                -- the IO as at the signing for a copy (weekly review 12 Dec 2026): the newest assignment by then, or, when the only
                -- assignments came later, the IO the first of them took the case from; the paper of now names today's IO
                -- (breaker 12 Dec 2026: a first later assignment from no officer means none at the signing, not today's IO)
                left join app_user io on io.id = coalesce(
                    (select a.to_io from fir_io_assignment a where a.fir_id = f.id and a.at <= cast(:until as timestamptz) order by a.at desc, a.id desc limit 1),
                    case when exists (select 1 from fir_io_assignment a where a.fir_id = f.id and a.at > cast(:until as timestamptz))
                         then (select a.from_io from fir_io_assignment a where a.fir_id = f.id and a.at > cast(:until as timestamptz) order by a.at, a.id limit 1)
                         else f.io_id end)
                left join final_report_draft d on d.fir_id = f.id
                left join app_user ap on ap.id = d.decided_by and d.status in ('approved', 'signed') left join app_user sg on sg.id = d.signed_by
                left join lateral (select * from chargesheet c where c.fir_id = f.id and """ + CHARGESHEET_AS_OF + """
                                   order by c.recorded_at desc limit 1) c on true
                where f.id = :f""").param("f", firId).param("until", until).query().singleRow());
        out.put("people", db.sql("""
                select p.role, p.label, person_masked(p.role, p.identity_masked, p.fir_id) as masked,
                       case when person_masked(p.role, p.identity_masked, p.fir_id) then null else p.full_name end as name,
                       case when person_masked(p.role, p.identity_masked, p.fir_id) then null else p.parentage end as parentage,
                       p.age_years, p.gender, case when person_masked(p.role, p.identity_masked, p.fir_id) then null else p.address_present end as address,
                       p.nationality, a.arrested_at,
                       a.first_remand_on, a.released_on,
                       exists (select 1 from chargesheet_accused ca join chargesheet c on c.id = ca.chargesheet_id
                               where ca.person_id = p.id and """ + CHARGESHEET_AS_OF + """
                              ) as sent_up,
                       exists (select 1 from witness_statement w where w.person_id = p.id
                               and (cast(:until as timestamptz) is null or w.recorded_at <= cast(:until as timestamptz))) as has_statement
                from person p left join lateral (select * from arrest_as_of(coalesce(cast(:until as timestamptz), 'infinity')) a where a.person_id = p.id order by a.arrested_at desc limit 1) a on true
                where p.fir_id = :f order by p.role, p.label""").param("f", firId).param("until", until).query().listOfRows());
        out.put("property", db.sql("""
                select label, kind, description, seized_at, seal_no, sha256 from evidence_item
                where fir_id = :f and (cast(:until as timestamptz) is null or greatest(seized_at, recorded_at) <= cast(:until as timestamptz)) order by seized_at, label""")
                .param("f", firId).param("until", until).query().listOfRows());
        boolean withheld = namesWithheld(firId);
        out.put("enclosures", enclosures(firId, withheld, until));
        out.put("custody", custody(firId, withheld, until));
        out.put("namesWithheld", withheld);
        return out;
    }

    /** On a protected case, or with a person masked by hand, the lists that go with the report carry no free text that could name them. */
    boolean namesWithheld(UUID firId) {
        return db.sql("select identity_protected_case(:f) or exists (select 1 from person where fir_id = :f and identity_masked)")
                .param("f", firId).query(Boolean.class).single();
    }

    /**
     * The index of what goes with the report (BNSS 193(6): documents relied on and the statements under section 180;
     * 193(8): copies duly indexed for the accused), read from the records the app keeps. Each line says whether the paper
     * is on file ({@code ok}), still expected ({@code wait}) or not on file ({@code missing}), and why. People are named
     * by label only. For BNSS 193(3)(i)(h) (CrPC 173(2)(h) for an IPC FIR) a line says so when no medical report is on
     * file in an investigation of those sections; the app does not know whose examination a medical report is of.
     * A standing request to leave part of a statement out of the accused's copies (193(7)) is a line too. With
     * {@code forCopiesUntil} (when the report was signed) the list is the one of an accused's copy: no line of that
     * request, and no paper dated or recorded later.
     */
    java.util.List<Map<String, Object>> enclosures(UUID firId, boolean withheld, Object forCopiesUntil) {
        return db.sql("""
                select kind, ref, detail, on_date, state, note from (
                  select 1 as grp, 'fir' as kind, fir_no || '/' || fir_year as ref, cast(null as text) as detail, ist_date(registered_at) as on_date,
                         'ok' as state, cast(null as text) as note, registered_at as at
                  from fir where id = :f
                  union all
                  select 2, 'complaint', null, null, ist_date(signed_at), 'ok', null, signed_at from complaint where fir_id = :f and signed_at is not null
                    and (cast(:until as timestamptz) is null or signed_at <= cast(:until as timestamptz))
                  union all
                  select 3, 'statement', p.label, null, ist_date(s.recorded_at), 'ok', null, s.recorded_at
                  from witness_statement s join person p on p.id = s.person_id
                  where s.fir_id = :f and (cast(:until as timestamptz) is null or s.recorded_at <= cast(:until as timestamptz))
                  union all
                  select 4, 'arrest_memo', p.label, null, ist_date(a.arrested_at), 'ok', null, a.arrested_at
                  from arrest_as_of(coalesce(cast(:until as timestamptz), 'infinity')) a join person p on p.id = a.person_id
                  where p.fir_id = :f
                  union all
                  select 5, 'search_memo', (select string_agg(e.label, ', ' order by e.label) from evidence_item e where e.search_id = s.id), null,
                         ist_date(s.started_at), case when w.search_id is null then 'wait' else 'ok' end,
                         case when w.search_id is null then 'recording_not_sent' end, s.started_at
                  from search_seizure s left join search_forward w on w.search_id = s.id and (cast(:until as timestamptz) is null or w.recorded_at <= cast(:until as timestamptz))
                  where s.fir_id = :f and (cast(:until as timestamptz) is null or s.frozen_at <= cast(:until as timestamptz))
                  union all
                  select 6, 'notice', kind, case when :withheld then null else addressee end, ist_date(issued_at),
                         case when waits then 'wait' else 'ok' end,
                         case when not waits then null when cast(:until as timestamptz) is null and status = 'reply_incomplete' then 'reply_incomplete'
                              when cast(:until as timestamptz) is not null and replied then 'reply_incomplete' else 'no_reply' end, issued_at
                  -- for a copy, as the notice stood at the signing: a reply received later does not make it complete (weekly review 5 Dec 2026),
                  -- nor one put on record later though dated before (V82, breaker 5 Dec 2026; greatest() passes over an older row's null)
                  -- A complete notice with a later reply (one may be logged on a complete notice) is read from the replies on record by
                  -- the signing, by the reply route's own rule: every item ticked present, or (no items) one reply with every tick present
                  -- (reviewer 6 Dec 2026: a supplementary reply after the signing turned a complete notice to "wait" in the copy).
                  from (select *, (case when status = 'complete' and not exists (select 1 from notice_reply r where r.notice_id = notice.id
                                          and greatest(r.received_at, r.recorded_at) > cast(:until as timestamptz)) then false
                                     when status <> 'complete' then true
                                     when cardinality(items_requested) > 0 then exists (select 1 from unnest(items_requested) i where not exists (
                                          select 1 from notice_reply r, jsonb_array_elements(r.checks) x where r.notice_id = notice.id
                                            and greatest(r.received_at, r.recorded_at) <= cast(:until as timestamptz) and x->>'item' = i and (x->>'present')::boolean))
                                     else not exists (select 1 from notice_reply r where r.notice_id = notice.id
                                          and greatest(r.received_at, r.recorded_at) <= cast(:until as timestamptz) and jsonb_array_length(r.checks) > 0
                                          and not exists (select 1 from jsonb_array_elements(r.checks) x where (x->>'present')::boolean is not true)) end)
                                  and kind not in ('BNSS_35_3', 'BNSS_179', 'CrPC_41A', 'CrPC_160') as waits,
                               exists (select 1 from notice_reply r where r.notice_id = notice.id and greatest(r.received_at, r.recorded_at) <= cast(:until as timestamptz)) as replied
                        from notice where fir_id = :f and status in ('sent', 'reply_incomplete', 'complete')
                          -- a notice loaded from the old register was put on record when its load was approved, though dated before (reviewer 7 Dec 2026)
                          -- and one sent in the app is put on record when it is sent (V89), though the officer may date it before (weekly review 12 Dec 2026)
                          and (cast(:until as timestamptz) is null or greatest(issued_at, sent_recorded_at, (select b.approved_at from import_batch b where b.id = notice.import_batch_id))
                                                                      <= cast(:until as timestamptz))) n
                  union all
                  select 7, 'expert_' || r.kind, (select label from evidence_item e where e.id = r.evidence_item_id),
                         case when :withheld then null else r.sent_to end, coalesce(got.on_date, r.sent_on),
                         case when got.on_date is null then 'wait' else 'ok' end,
                         case when got.on_date is null then 'report_awaited' end, r.recorded_at
                  from expert_request r
                  left join lateral (select max(on_date) as on_date from expert_request_step s where s.request_id = r.id and s.status = 'report_received'
                                     and (cast(:until as timestamptz) is null or s.recorded_at <= cast(:until as timestamptz))) got on true
                  where r.fir_id = :f and (cast(:until as timestamptz) is null or r.recorded_at <= cast(:until as timestamptz))
                  union all
                  select 8, 'certificate', e.label, null, c.signed_on,
                         case when c.court_ready then 'ok' else 'missing' end,
                         case when c.court_ready then null when not c.has_part_a and not c.has_part_b then 'both_parts'
                              when not c.has_part_a then 'part_a' when not c.has_part_b then 'part_b' else 'hash' end, e.seized_at
                  -- electronic_item_readiness (V4) with only the certificates signed by the signing, for a copy (weekly review 5 Dec 2026)
                  from evidence_item e cross join lateral (
                    select bool_or(z.part = 'A') is true as has_part_a, bool_or(z.part = 'B') is true as has_part_b,
                           bool_or(z.part = 'A') is true and bool_or(z.part = 'B') is true
                             and coalesce(bool_and(z.hash_algo = 'SHA256' and lower(z.hash_value) = e.sha256), false) is true as court_ready,
                           ist_date(max(z.signed_at)) as signed_on
                    from certificate_63_4 z where z.item_id = e.id and (cast(:until as timestamptz) is null or greatest(z.signed_at, z.recorded_at) <= cast(:until as timestamptz))
                      and not exists (select 1 from certificate_63_4 n where n.supersedes = z.id and (cast(:until as timestamptz) is null or greatest(n.signed_at, n.recorded_at) <= cast(:until as timestamptz)))) c
                  where e.fir_id = :f and e.kind = 'electronic' and (cast(:until as timestamptz) is null or greatest(e.seized_at, e.recorded_at) <= cast(:until as timestamptz))
                  union all
                  select 9, 'medical_report', null, null, null, 'missing', 'no_medical', null
                  where exists (select 1 from fir_section where fir_id = :f
                                and (cast(:until as timestamptz) is null or added_at is null or added_at <= cast(:until as timestamptz))
                                and ((act = 'BNS' and section_no(section) in (64, 65, 66, 67, 68, 70, 71)) or (act = 'IPC' and section_no(section) = 376)))
                    and not exists (select 1 from expert_request r join expert_request_step s on s.request_id = r.id
                                    where r.fir_id = :f and r.kind = 'medical' and s.status = 'report_received'
                                      and (cast(:until as timestamptz) is null or s.recorded_at <= cast(:until as timestamptz)))
                  union all
                  select 10, 'exclusion_note', p.label, null, ist_date(max(e.recorded_at)), 'ok', null, max(e.recorded_at)
                  from statement_exclusion e join witness_statement s on s.id = e.statement_id join person p on p.id = s.person_id
                  where e.fir_id = :f and cast(:until as timestamptz) is null
                    and not exists (select 1 from statement_exclusion_withdrawal w where w.exclusion_id = e.id)
                  group by p.id
                ) x order by grp, at, ref""")
                .param("f", firId).param("withheld", withheld).param("until", forCopiesUntil).query().listOfRows();
    }

    /** BNSS 193(3)(i)(i): the sequence of custody of each electronic device, from its seizure through every hand-over recorded. */
    private java.util.List<Map<String, Object>> custody(UUID firId, boolean withheld, Object until) {
        return db.sql("""
                select e.label, e.seized_at, c.at, c.place, c.seal_intact,
                       case when :withheld then null else c.handed_by end as handed_by,
                       case when :withheld then null else c.received_by end as received_by,
                       case when :withheld then null else c.location end as location
                from evidence_item e left join custody_event c on c.item_id = e.id and (cast(:until as timestamptz) is null or greatest(c.at, c.recorded_at) <= cast(:until as timestamptz))
                where e.fir_id = :f and e.kind = 'electronic' and (cast(:until as timestamptz) is null or greatest(e.seized_at, e.recorded_at) <= cast(:until as timestamptz))
                order by e.label, c.at, c.id""")
                .param("f", firId).param("withheld", withheld).param("until", until).query().listOfRows();
    }

    /** Creates the draft, or changes the words of one that is a draft or returned. */
    @PutMapping
    Map<String, Object> save(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId, @Valid @RequestBody Words w) {
        UUID me = CaseTeam.user(jwt);
        team.requireTeam(me, firId);
        if (w.aiRequestId != null && team.identityProtected(firId)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The AI is not used on a case whose victim's identity is protected, so its result is not taken.");
        var d = draft(firId);
        String facts = w.facts == null ? "" : w.facts.trim(), evidence = w.evidence == null ? "" : w.evidence.trim();
        if (d == null) {
            UUID id = db.sql("insert into final_report_draft (fir_id, language, facts_text, evidence_text, created_by) values (?,?,?,?,?) returning id")
                    .params(firId, w.language, facts, evidence, me).query(UUID.class).single();
            event(id, me, "saved", null, w.aiRequestId);
            return Map.of("id", id, "status", "draft");
        }
        String status = (String) d.get("status");
        if (!status.equals("draft") && !status.equals("returned"))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The words can be changed only while the report is a draft or returned (now " + status + ").");
        db.sql("update final_report_draft set language = ?, facts_text = ?, evidence_text = ?, updated_at = clock_timestamp() where id = ?")
                .params(w.language, facts, evidence, d.get("id")).update();
        event((UUID) d.get("id"), me, "saved", null, w.aiRequestId);
        return Map.of("id", d.get("id"), "status", status);
    }

    @PostMapping("/submit")
    Map<String, Object> submit(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId) {
        UUID me = CaseTeam.user(jwt);
        team.requireTeam(me, firId);
        var d = draft(firId);
        if (d == null) throw new ResponseStatusException(HttpStatus.CONFLICT, "Write the facts and the evidence first.");
        String status = (String) d.get("status");
        if (!status.equals("draft") && !status.equals("returned"))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This report was already submitted (now " + status + ").");
        if (!VisibleTextConfig.hasVisible((String) d.get("facts_text")) || !VisibleTextConfig.hasVisible((String) d.get("evidence_text"))
                || ((String) d.get("facts_text")).trim().length() < 20 || ((String) d.get("evidence_text")).trim().length() < 20)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Write the facts in brief and the evidence (at least 20 characters each) before submitting.");
        if (!db.sql("select exists (select 1 from case_playbook where fir_id = ?)").param(firId).query(Boolean.class).single())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Choose the playbook and make the readiness check before submitting.");
        long gaps = readiness.openGaps(firId);
        if (gaps > 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, gaps + " gap(s) of the readiness check are open. Close each, or accept it in writing, before submitting.");
        db.sql("update final_report_draft set status = 'submitted', submitted_by = ?, decided_by = null, updated_at = clock_timestamp() where id = ?")
                .params(me, d.get("id")).update();
        event((UUID) d.get("id"), me, "submitted", null);
        return Map.of("status", "submitted");
    }

    @PostMapping("/decision")
    Map<String, Object> decide(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId, @Valid @RequestBody Decision x) {
        UUID me = CaseTeam.user(jwt);
        team.requireTeam(me, firId);
        if (!team.canAt(me, APPROVE, stationOf(firId)))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the station head or the district head approves or returns a final report.");
        var d = draft(firId);
        if (d == null || !"submitted".equals(d.get("status")))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "There is no submitted report to decide.");
        if (me.equals(d.get("submitted_by")))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You submitted this report; someone else approves it.");
        boolean approve = x.decision.equals("approve");
        String note = VisibleTextConfig.optional(x.note);
        if (!approve && (note == null || note.length() < 10))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Give the reason for returning the report (at least 10 characters).");
        String status = approve ? "approved" : "returned";
        db.sql("update final_report_draft set status = ?, decided_by = ?, updated_at = clock_timestamp() where id = ?").params(status, me, d.get("id")).update();
        event((UUID) d.get("id"), me, status, note);
        return Map.of("status", status);
    }

    @PostMapping("/sign")
    Map<String, Object> sign(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId) {
        UUID me = CaseTeam.user(jwt);
        team.requireTeam(me, firId);
        var d = draft(firId);
        if (d == null || !"approved".equals(d.get("status")))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only an approved report is signed.");
        if (!me.equals(d.get("submitted_by")))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "The officer who submitted the report signs it.");
        db.sql("update final_report_draft set status = 'signed', signed_by = ?, updated_at = clock_timestamp() where id = ?").params(me, d.get("id")).update();
        event((UUID) d.get("id"), me, "signed", null);
        return Map.of("status", "signed");
    }
}
