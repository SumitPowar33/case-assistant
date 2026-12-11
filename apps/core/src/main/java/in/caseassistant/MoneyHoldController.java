package in.caseassistant;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The money hold tracker (plan section 10, screen 3): for each online-fraud case the user is on the team of (the Dashboard's
 * rule, as the custody clock), the report on the 1930 helpline or the NCRP taken at the front desk (its golden-hour step,
 * when the FIR came from such a complaint), the money moved out and held by banks (the money trail) and each BNSS 106 freeze
 * notice with the bank's reply and the report to the Magistrate. A case counts as online fraud when its complaint's kind has
 * the 1930 step, or when it has a transfer, a hold or a freeze notice sent. Nothing new is kept; no account number, no name.
 * On a case that protects the victim's identity the 1930 step's free-text note is left out (it is written by hand).
 */
@RestController
class MoneyHoldController {
    static final String STEP_1930 = "report_1930";

    private final JdbcClient db;
    private final CaseTeam team;
    private final ComplaintKinds kinds;

    MoneyHoldController(JdbcClient db, CaseTeam team, ComplaintKinds kinds) {
        this.db = db;
        this.team = team;
        this.kinds = kinds;
    }

    @GetMapping("/api/money-holds")
    List<Map<String, Object>> holds(@AuthenticationPrincipal Jwt jwt) {
        UUID me = CaseTeam.user(jwt);
        String mine = "select fir.id from fir where " + team.readableFirsSql() + " and " + team.includesSql("fir.id");
        UUID[] ids = db.sql(mine).params(me, me, me).query(UUID.class).list().toArray(UUID[]::new);
        var within = new HashMap<String, Integer>();   // the kinds with the 1930 step, and its minutes from the receipt
        for (var k : kinds.all())
            for (var s : k.steps())
                if (s.id().equals(STEP_1930)) within.put(k.id(), s.withinMinutes());
        var cases = db.sql("""
                select f.id as fir_id, f.fir_no, f.fir_year, s.name as station, identity_protected_case(f.id) as protected,
                  c.kind as complaint_kind, c.received_at as complaint_received_at, st.done_at as report_1930_at,
                  case when identity_protected_case(f.id) or exists (select 1 from person p where p.fir_id = f.id and p.identity_masked) then null else st.note end as report_1930_note,
                  (select coalesce(sum(t.amount_paise), 0) from money_transfer t where t.fir_id = f.id) as transferred_paise,
                  (select coalesce(sum(h.amount_paise), 0) from money_hold h where h.fir_id = f.id and not exists (select 1 from money_hold_release rr where rr.hold_id = h.id)) as held_paise
                from fir f join police_station s on s.id = f.station_id
                  left join complaint c on c.fir_id = f.id
                  left join complaint_step st on st.complaint_id = c.id and st.step_id = ?
                where f.id = any(?) and not f.concluded
                  and (c.kind = any(?) or exists (select 1 from money_transfer t where t.fir_id = f.id)
                       or exists (select 1 from money_hold h where h.fir_id = f.id)
                       or exists (select 1 from notice n where n.fir_id = f.id and n.kind = 'BNSS_106' and n.status not in ('draft', 'cancelled')))
                order by f.registered_at, f.id limit 500""")
                .params(STEP_1930, ids, within.keySet().toArray(String[]::new)).query().listOfRows();
        UUID[] shown = cases.stream().map(r -> (UUID) r.get("fir_id")).toArray(UUID[]::new);
        var freezes = new HashMap<Object, List<Map<String, Object>>>();
        for (var n : db.sql("""
                select n.id as notice_id, n.fir_id, n.addressee, cardinality(n.items_requested) as accounts, n.status, n.issued_at, n.reply_due_on,
                  (select max(r.received_at) from notice_reply r where r.notice_id = n.id) as last_reply_at,
                  ist_date(n.issued_at) + effective_policy_days(f.station_id, 'freeze_report_days', 1) as report_due_on,
                  (select on_date from freeze_step s where s.notice_id = n.id and s.kind = 'reported') as reported_on,
                  (select on_date from freeze_step s where s.notice_id = n.id and s.kind = 'released') as released_on,
                  (select coalesce(sum(h.amount_paise), 0) from money_hold h where h.fir_id = n.fir_id and not exists (select 1 from money_hold_release rr where rr.hold_id = h.id)
                     and upper(regexp_replace(h.account, '\\s', '', 'g')) in (select upper(regexp_replace(a, '\\s', '', 'g')) from unnest(n.items_requested) a)) as held_paise
                from notice n join fir f on f.id = n.fir_id
                where n.fir_id = any(?) and n.kind = 'BNSS_106' and n.status not in ('draft', 'cancelled')
                order by n.issued_at, n.id""").param(shown).query().listOfRows())
            freezes.computeIfAbsent(n.remove("fir_id"), k -> new ArrayList<>()).add(n);
        for (var c : cases) {
            Integer minutes = within.get((String) c.get("complaint_kind"));
            boolean has1930 = within.containsKey((String) c.get("complaint_kind"));
            Instant received = instant(c, "complaint_received_at");
            instant(c, "report_1930_at");
            c.put("report_1930_due_at", minutes == null ? null : received.plus(Duration.ofMinutes(minutes)));   // a step without minutes has no due time
            c.put("report_1930_asked", has1930);
            c.remove("complaint_kind");
            c.put("freezes", freezes.getOrDefault(c.get("fir_id"), List.of()));
        }
        return cases;
    }

    /** A time of the row as an Instant (to the microsecond, as the database keeps it), put back in the row. */
    private static Instant instant(Map<String, Object> row, String key) {
        Instant at = row.get(key) == null ? null : ((java.sql.Timestamp) row.get(key)).toInstant();
        row.put(key, at);
        return at;
    }
}
