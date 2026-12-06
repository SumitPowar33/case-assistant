package in.caseassistant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.*;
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
 * Readiness check: for each charge in the FIR that the case's playbook covers, which evidence the officer has
 * linked to each legal ingredient, and what is still missing. Electronic evidence relied on also needs a
 * complete BSA 63(4) certificate. The case team may accept a gap with a written reason; the gap stays listed
 * with that reason. Rules the app cannot check from the data are listed for a person to confirm.
 * There is no score: the report lists facts about the file, never about the people in it.
 */
@RestController
class ReadinessController {
    record Choice(@NotBlank String playbookId) {}

    record Link(@NotBlank String chargeId, @NotBlank String ingredientId, @NotNull UUID evidenceItemId, String note) {}

    record AccusedLink(@NotNull UUID personId, @NotBlank String linkType, @NotNull UUID evidenceItemId, String note) {}

    record HolderMark(@NotBlank @Size(min = 5, max = 500) String basis) {}

    record Withdrawal(@NotBlank @Size(min = 10, max = 2000) String reason) {}

    record Acceptance(@NotBlank String gapKey, @NotBlank @Size(min = 10, max = 2000) String reason) {}

    static final String CERTIFICATE_RULE = "electronic_record_certificate";
    static final String SECOND_LINK_RULE = "account_holder_second_link";

    private final JdbcClient db;
    private final CaseTeam team;
    private final Playbooks playbooks;

    ReadinessController(JdbcClient db, CaseTeam team, Playbooks playbooks) {
        this.db = db;
        this.team = team;
        this.playbooks = playbooks;
    }

    /** The playbooks of the user's state: the national ones and the user's state module's (all of them for the platform admin). */
    @GetMapping("/api/playbooks")
    List<Map<String, String>> list(@AuthenticationPrincipal Jwt jwt) {
        return playbooks.forState(team.stateOfUser(CaseTeam.user(jwt))).stream().map(p -> Map.of("id", p.id(), "version", p.version(),
                "status", p.status(), "appliesTo", p.appliesTo(), "module", playbooks.module(p.id()))).toList();
    }

    /** Those playbooks' texts in a language, to show beside the English (empty when no module gives any). */
    @GetMapping("/api/playbooks/texts")
    Playbooks.Translations texts(@AuthenticationPrincipal Jwt jwt, @RequestParam String language) {
        return playbooks.translations(team.stateOfUser(CaseTeam.user(jwt)), language);
    }

    @PutMapping("/api/firs/{firId}/playbook")
    ResponseEntity<Void> choose(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId, @Valid @RequestBody Choice c) {
        UUID user = CaseTeam.user(jwt);
        team.requireTeam(user, firId);
        var pb = playbooks.get(c.playbookId).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "No such playbook."));
        if (!playbooks.holdsFor(pb, team.stateOfFir(firId)))
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "That playbook is of another state's module; it does not hold for this FIR.");
        db.sql("""
                insert into case_playbook (fir_id, playbook_id, playbook_version, chosen_by) values (?,?,?,?)
                on conflict (fir_id) do update set playbook_id = excluded.playbook_id, playbook_version = excluded.playbook_version,
                  chosen_by = excluded.chosen_by, chosen_at = now()""")
                .params(firId, pb.id(), pb.version(), user).update();
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/firs/{firId}/readiness/links")
    ResponseEntity<Map<String, UUID>> link(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId, @Valid @RequestBody Link l) {
        UUID user = CaseTeam.user(jwt);
        team.requireTeam(user, firId);
        var pb = playbookOf(firId).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Choose a playbook first."));
        var charge = pb.charges().stream().filter(c -> c.id().equals(l.chargeId)).findFirst();
        if (charge.isEmpty() || pb.ingredient(l.chargeId, l.ingredientId).isEmpty() || !sections(firId).contains(charge.get().law()))
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "That ingredient is not part of a charge in this FIR.");
        UUID id = db.sql("""
                insert into ingredient_evidence (fir_id, charge_id, ingredient_id, evidence_item_id, note, linked_by)
                values (?,?,?,?,?,?) returning id""")
                .params(firId, l.chargeId, l.ingredientId, l.evidenceItemId, l.note, user).query(UUID.class).single();
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    /** Marks an accused as an account holder (money in the case reached their account). Kept once written. */
    @PutMapping("/api/firs/{firId}/people/{personId}/account-holder")
    ResponseEntity<Void> markHolder(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId, @PathVariable UUID personId,
                                    @Valid @RequestBody HolderMark m) {
        UUID user = CaseTeam.user(jwt);
        team.requireTeam(user, firId);
        db.sql("insert into account_holder (person_id, fir_id, basis, marked_by) values (?,?,?,?) on conflict (person_id) do nothing")
                .params(personId, firId, m.basis.trim(), user).update(); // marked once; the first basis is kept
        return ResponseEntity.noContent().build();
    }

    /** Links evidence to one accused as an independent link of a kind the playbook's second-link rule accepts. */
    @PostMapping("/api/firs/{firId}/readiness/accused-links")
    ResponseEntity<Map<String, UUID>> accusedLink(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId, @Valid @RequestBody AccusedLink l) {
        UUID user = CaseTeam.user(jwt);
        team.requireTeam(user, firId);
        var rule = playbookOf(firId).flatMap(pb -> pb.rule(SECOND_LINK_RULE))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "This case's playbook has no second-link rule."));
        if (!rule.requiresAny().contains(l.linkType))
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Link type must be one of " + rule.requiresAny() + ".");
        UUID id = db.sql("""
                insert into accused_link (fir_id, person_id, link_type, evidence_item_id, note, linked_by)
                values (?,?,?,?,?,?) returning id""")
                .params(firId, l.personId, l.linkType, l.evidenceItemId, l.note, user).query(UUID.class).single();
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    /** The readiness records that can be withdrawn, by the path segment used in the API. */
    private static final Map<String, String> WITHDRAWABLE = Map.of(
            "links", "ingredient_evidence", "accused-links", "accused_link", "overrides", "readiness_override");

    /** Withdraws a wrong link or an accepted gap. The row stays, with who withdrew it, when and why. */
    @PostMapping("/api/firs/{firId}/readiness/{kind}/{id}/withdraw")
    ResponseEntity<Void> withdraw(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId, @PathVariable String kind,
                                  @PathVariable UUID id, @Valid @RequestBody Withdrawal w) {
        String table = WITHDRAWABLE.get(kind);
        if (table == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (w.reason.trim().length() < 10) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Give a reason of at least 10 characters.");
        UUID user = CaseTeam.user(jwt);
        team.requireTeam(user, firId);
        int n = db.sql("update " + table + " set withdrawn_at = now(), withdrawn_by = ?, withdrawn_reason = ? "
                        + "where id = ? and fir_id = ? and withdrawn_at is null")
                .params(user, w.reason.trim(), id, firId).update();
        if (n == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nothing to withdraw (not in this case, or already withdrawn).");
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/firs/{firId}/readiness/overrides")
    @Transactional
    ResponseEntity<Map<String, UUID>> override(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID firId, @Valid @RequestBody Acceptance o) {
        UUID user = CaseTeam.user(jwt);
        team.requireTeam(user, firId);
        @SuppressWarnings("unchecked")
        var gaps = (List<Map<String, Object>>) report(firId).get("gaps");
        if (gaps.stream().noneMatch(g -> g.get("key").equals(o.gapKey) && g.get("override") == null))
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "That is not an open gap in this case.");
        UUID id = db.sql("insert into readiness_override (fir_id, gap_key, reason, decided_by) values (?,?,?,?) returning id")
                .params(firId, o.gapKey, o.reason.trim(), user).query(UUID.class).single();
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    @GetMapping("/api/firs/{firId}/readiness")
    Map<String, Object> readiness(@PathVariable UUID firId) {
        if (!db.sql("select exists (select 1 from fir where id = ?)").param(firId).query(Boolean.class).single())
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return report(firId);
    }

    private Optional<Playbooks.Playbook> playbookOf(UUID firId) {
        return db.sql("select playbook_id from case_playbook where fir_id = ?").param(firId).query(String.class)
                .optional().flatMap(playbooks::get);
    }

    private List<String> sections(UUID firId) {
        return db.sql("select act || ' ' || section from fir_section where fir_id = ? order by 1").param(firId).query(String.class).list();
    }

    /** Gaps of the readiness check that are still open (not accepted in writing); a final report is not submitted while any is. */
    long openGaps(UUID firId) {
        return ((Number) report(firId).get("openGaps")).longValue();
    }

    private Map<String, Object> report(UUID firId) {
        var out = new LinkedHashMap<String, Object>();
        var overrides = new HashMap<String, Map<String, Object>>();
        db.sql("""
                select o.id, o.gap_key, o.reason, o.decided_at, u.full_name as decided_by
                from readiness_override o join app_user u on u.id = o.decided_by where o.fir_id = ? and o.withdrawn_at is null""")
                .param(firId).query().listOfRows().forEach(r -> overrides.put((String) r.get("gap_key"), r));
        var pbOpt = playbookOf(firId);
        if (pbOpt.isEmpty()) {
            // a section added without a report to the Magistrate is a gap of the file with or without a playbook
            var gaps = new ArrayList<>(sectionReportGaps(firId, overrides));
            gaps.addAll(pocsoGaps(firId, overrides));
            gaps.addAll(expertGaps(firId, overrides));
            out.put("playbook", null);
            out.put("charges", List.of());
            out.put("accountHolders", List.of());
            out.put("gaps", gaps);
            out.put("openGaps", gaps.stream().filter(g -> g.get("override") == null).count());
            return out;
        }
        var pb = pbOpt.get();
        List<String> sections = sections(firId);
        var links = db.sql("""
                select l.id as link_id, l.charge_id, l.ingredient_id, e.id, e.label, e.kind, l.note, r.court_ready
                from ingredient_evidence l join evidence_item e on e.id = l.evidence_item_id
                left join electronic_item_readiness r on r.id = e.id
                where l.fir_id = ? and l.withdrawn_at is null order by e.label""").param(firId).query().listOfRows();

        var charges = new ArrayList<Map<String, Object>>();
        var gaps = new ArrayList<Map<String, Object>>();
        var notReady = new TreeMap<String, String>(); // item id -> label, electronic items relied on without a full certificate
        for (var ch : pb.charges()) {
            if (!sections.contains(ch.law())) continue;
            var ingredients = new ArrayList<Map<String, Object>>();
            for (var ing : ch.ingredients()) {
                var evidence = links.stream()
                        .filter(l -> ch.id().equals(l.get("charge_id")) && ing.id().equals(l.get("ingredient_id")))
                        .map(l -> evidence(l, notReady)).toList();
                String key = "ingredient:" + ch.id() + "/" + ing.id();
                ingredients.add(Map.of("id", ing.id(), "text", ing.text(), "suggestedProof", ing.proof(), "evidence", evidence));
                if (evidence.isEmpty()) gaps.add(gap(key, "critical", "No evidence linked for: " + ing.text() + " (" + ch.law() + ")", overrides));
            }
            charges.add(Map.of("id", ch.id(), "law", ch.law(), "label", ch.label(), "ingredients", ingredients));
        }
        var holders = new ArrayList<Map<String, Object>>();
        var secondLink = pb.rule(SECOND_LINK_RULE);
        if (secondLink.isPresent()) {
            var accepted = secondLink.get().requiresAny();
            var personLinks = db.sql("""
                    select l.id as link_id, l.person_id, l.link_type, e.id, e.label, e.kind, l.note, r.court_ready
                    from accused_link l join evidence_item e on e.id = l.evidence_item_id
                    left join electronic_item_readiness r on r.id = e.id
                    where l.fir_id = ? and l.withdrawn_at is null order by l.link_type, e.label""").param(firId).query().listOfRows();
            for (var h : db.sql("""
                    select a.person_id, p.label, p.display_name, a.basis from account_holder a join person_public p on p.id = a.person_id
                    where a.fir_id = ? order by p.label, p.display_name""").param(firId).query().listOfRows()) {
                var mine = personLinks.stream()
                        .filter(l -> h.get("person_id").equals(l.get("person_id")) && accepted.contains((String) l.get("link_type")))
                        .map(l -> {
                            var e = evidence(l, notReady);
                            e.put("linkType", l.get("link_type"));
                            return e;
                        }).toList();
                String who = Objects.requireNonNullElse((String) h.get("label"), "") + " " + Objects.requireNonNullElse((String) h.get("display_name"), "");
                var holder = new LinkedHashMap<String, Object>();
                holder.put("personId", h.get("person_id"));
                holder.put("name", who.trim());
                holder.put("basis", h.get("basis"));
                holder.put("links", mine);
                holders.add(holder);
                if (mine.isEmpty()) gaps.add(gap("second-link:" + h.get("person_id"), secondLink.get().severity(),
                        who.trim() + " is an account holder with no independent second link yet (" + String.join(", ", accepted).replace('_', ' ') + ").", overrides));
            }
        }
        if (pb.hasRule(CERTIFICATE_RULE)) {
            notReady.forEach((id, label) -> gaps.add(gap("certificate:" + id, "critical",
                    label + " is electronic evidence without a complete BSA 63(4) certificate (Part A and Part B with a matching SHA-256).",
                    overrides)));
            // A4: a BNSS 94 reply logged with "no certificate" (the officer's tick, pre-filled by the reply reader) and no later
            // reply that has one. Replies saved before the tick existed carry no such entry and make no gap.
            for (var n : db.sql("""
                    select n.id, n.addressee from notice n
                    where n.fir_id = ? and n.kind = 'BNSS_94' and n.status <> 'draft'
                      and exists (select 1 from notice_reply r, jsonb_array_elements(r.checks) x where r.notice_id = n.id and x->>'item' = 'certificate')
                      and not exists (select 1 from notice_reply r, jsonb_array_elements(r.checks) x
                                      where r.notice_id = n.id and x->>'item' = 'certificate' and (x->>'present')::boolean)
                    order by n.issued_at, n.id""").param(firId).query().listOfRows())
                gaps.add(gap("notice-certificate:" + n.get("id"), "critical",
                        "The reply of " + n.get("addressee") + " came without a BSA 63(4) certificate (Part A and Part B); ask for it.", overrides));
        }
        gaps.addAll(sectionReportGaps(firId, overrides));
        gaps.addAll(pocsoGaps(firId, overrides));
        gaps.addAll(expertGaps(firId, overrides));
        var covered = charges.stream().map(c -> (String) c.get("law")).toList();
        out.put("playbook", Map.of("id", pb.id(), "version", pb.version(), "status", pb.status(),
                "reviewNote", Objects.requireNonNullElse(pb.reviewNote(), "")));
        out.put("charges", charges);
        out.put("secondLinkRule", secondLink.orElse(null));
        out.put("accountHolders", holders);
        out.put("sectionsNotInPlaybook", sections.stream().filter(s -> !covered.contains(s)).toList());
        out.put("gaps", gaps);
        out.put("openGaps", gaps.stream().filter(g -> g.get("override") == null).count());
        out.put("withdrawn", db.sql("""
                select 'evidence link' as what, e.label || ' for ' || w.charge_id || '/' || w.ingredient_id as detail,
                       w.withdrawn_reason as reason, u.full_name as withdrawn_by, w.withdrawn_at
                from ingredient_evidence w join evidence_item e on e.id = w.evidence_item_id join app_user u on u.id = w.withdrawn_by
                where w.fir_id = ? and w.withdrawn_at is not null
                union all
                select 'accused link', e.label || ' as ' || w.link_type || ' for ' || coalesce(p.label, p.display_name, ''),
                       w.withdrawn_reason, u.full_name, w.withdrawn_at
                from accused_link w join evidence_item e on e.id = w.evidence_item_id join person_public p on p.id = w.person_id
                     join app_user u on u.id = w.withdrawn_by
                where w.fir_id = ? and w.withdrawn_at is not null
                union all
                select 'accepted gap', w.gap_key || ': ' || w.reason, w.withdrawn_reason, u.full_name, w.withdrawn_at
                from readiness_override w join app_user u on u.id = w.withdrawn_by
                where w.fir_id = ? and w.withdrawn_at is not null
                order by withdrawn_at""").params(firId, firId, firId).query().listOfRows());
        out.put("checksToConfirm", pb.rules().stream().filter(r -> !r.id().equals(CERTIFICATE_RULE) && !r.id().equals(SECOND_LINK_RULE)).toList());
        return out;
    }

    /** One linked evidence item; an electronic one without a full certificate is added to notReady. */
    private static Map<String, Object> evidence(Map<String, Object> l, Map<String, String> notReady) {
        var e = new LinkedHashMap<String, Object>();
        e.put("id", l.get("id"));
        e.put("linkId", l.get("link_id"));
        e.put("label", l.get("label"));
        e.put("kind", l.get("kind"));
        e.put("note", l.get("note"));
        if ("electronic".equals(l.get("kind"))) {
            e.put("courtReady", l.get("court_ready"));
            if (!Boolean.TRUE.equals(l.get("court_ready"))) notReady.put(l.get("id").toString(), (String) l.get("label"));
        }
        return e;
    }

    /** A2 (V64): each section added after registration that no report to the Magistrate has covered yet. */
    private List<Map<String, Object>> sectionReportGaps(UUID firId, Map<String, Map<String, Object>> overrides) {
        return SectionReportController.unreported(db, firId).stream().map(s -> {
            String law = s.get("act") + " " + s.get("section");
            var day = db.sql("select ist_date(?)").param(s.get("added_at")).query(java.time.LocalDate.class).single();
            return gap("section-report:" + law, "high", law + " was added on " + day
                    + " and the Magistrate has not been sent a report of it yet (Case details, Report to the Magistrate).", overrides);
        }).toList();
    }

    /**
     * Item 15 (decision 21): a POCSO case (V56 pocso_case) whose FIR has no POCSO Act section yet, because a child victim
     * is recorded in a sexual-offence FIR, and each POCSO step not recorded yet. Like every gap each holds back the final
     * report until it is done or accepted in writing with a reason (for example, the Special Court did not order interim
     * compensation).
     */
    private List<Map<String, Object>> pocsoGaps(UUID firId, Map<String, Map<String, Object>> overrides) {
        var fir = db.sql("""
                select pocso_case(f.id) as pocso,
                       exists (select 1 from fir_section s where s.fir_id = f.id and s.act = 'POCSO Act') as has_section
                from fir f where f.id = ?""").param(firId).query().singleRow();
        var gaps = new ArrayList<Map<String, Object>>();
        if (!(Boolean) fir.get("pocso")) return gaps;
        if (!(Boolean) fir.get("has_section"))
            gaps.add(gap("pocso-section", "high", "A victim under 18 is recorded in this sexual-offence FIR, but no POCSO Act section"
                    + " is in it. Add the POCSO section that fits the facts (POCSO 42 keeps the heavier punishment of the two laws).", overrides));
        var done = db.sql("select distinct step from pocso_step where fir_id = ?").param(firId).query(String.class).set();
        for (Object[] st : PocsoController.STEPS)
            if (!done.contains((String) st[0]))
                gaps.add(gap("pocso-step:" + st[0], "high", POCSO_STEP_TEXT.get((String) st[0]) + " is not recorded yet (" + st[1]
                        + "; Deadlines, POCSO case steps).", overrides));
        // POCSO 24: the statement at the child's place is taken by a woman officer. The latest record of the step counts;
        // the app knows only what the admin has set on the account, so an officer with no gender set is also a gap.
        var place = db.sql("""
                select coalesce(u.gender = 'female', false) as woman, u.rank from pocso_step p left join app_user u on u.id = p.taken_by
                where p.fir_id = ? and p.step = 'statement_chosen_place' order by p.recorded_at desc limit 1""")
                .param(firId).query().listOfRows().stream().findFirst().orElse(null);
        if (place != null && !((Boolean) place.get("woman") && PocsoController.notBelowSubInspector((String) place.get("rank"))))
            gaps.add(gap("pocso-woman-officer", "high", "The child's statement at the child's place is not recorded as taken by a woman officer"
                    + " not below the rank of sub-inspector (POCSO 24). Record the step again with the woman officer who took it (the state admin sets an officer's gender on the account),"
                    + " or accept this in writing with the reason.", overrides));
        // the child is not asked to repeat the account: one recorded statement, reused
        long repeated = db.sql("""
                select count(*) from (select w.person_id from witness_statement w join person p on p.id = w.person_id
                where w.fir_id = ? and p.role = 'victim' and p.age_years < 18 group by w.person_id having count(*) > 1) x""")
                .param(firId).query(Long.class).single();
        if (repeated > 0)
            gaps.add(gap("pocso-repeat-statement", "high", "More than one statement is recorded for a child victim. The child is not to be asked to repeat"
                    + " the account: reuse the first recorded statement, or accept this in writing with the reason (for example, the first was unclear).", overrides));
        return gaps;
    }

    private static final java.time.format.DateTimeFormatter DAY = java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy", java.util.Locale.ENGLISH);

    /**
     * A request to a lab or a hospital (V44) whose report has not been received: the report goes with the final report
     * (BNSS 193(6)), or the officer accepts the gap in writing, for example where it will follow with a further report
     * (193(9)). Named by its kind and day only: the subject and the lab's or hospital's name may name the victim.
     */
    private List<Map<String, Object>> expertGaps(UUID firId, Map<String, Map<String, Object>> overrides) {
        var gaps = new ArrayList<Map<String, Object>>();
        for (var r : db.sql("""
                select r.id, r.kind, r.sent_on from expert_request r where r.fir_id = ?
                  and not exists (select 1 from expert_request_step s where s.request_id = r.id and s.status = 'report_received')
                order by r.sent_on, r.id""").param(firId).query().listOfRows())
            gaps.add(gap("expert-report:" + r.get("id"), "high", "The " + r.get("kind") + " report asked for on "
                    + DAY.format(((java.sql.Date) r.get("sent_on")).toLocalDate()) + " has not been received. Record it when it comes,"
                    + " or accept this gap with the reason (for example, that it will follow with a further report).", overrides));
        return gaps;
    }

    private static final Map<String, String> POCSO_STEP_TEXT = Map.of(
            "cwc_court_report", "The report to the Child Welfare Committee and the Special Court",
            "medical_examination", "The medical examination of the child",
            "statement_chosen_place", "The child's statement at the child's home or chosen place, by a woman officer",
            "magistrate_statement", "The child's statement before the Magistrate",
            "support_person", "The support person for the child",
            "interim_compensation", "The request to the Special Court for interim compensation");

    private static Map<String, Object> gap(String key, String severity, String text, Map<String, Map<String, Object>> overrides) {
        var g = new LinkedHashMap<String, Object>();
        g.put("key", key);
        g.put("severity", severity);
        g.put("text", text);
        var o = overrides.get(key);
        g.put("override", o == null ? null
                : Map.of("id", o.get("id"), "reason", o.get("reason"), "decidedBy", o.get("decided_by"), "decidedAt", o.get("decided_at")));
        return g;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Map<String, String>> rejected() {
        return ResponseEntity.badRequest().body(Map.of("error", "The database rejected this (a record from another case, a person who is not an accused, or already linked)."));
    }
}
