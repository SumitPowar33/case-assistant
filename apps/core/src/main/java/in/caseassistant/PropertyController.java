package in.caseassistant;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Case property register (design board 15, V43): every seized physical item of the cases the caller may open (the case
 * team, the station's "fir.read_station" users and the "evidence.custody" users of the FIR's station), with where it
 * is now, read from its newest hand-over in the custody log. Hand-overs are recorded with the existing
 * {@code POST /api/firs/{id}/evidence/{itemId}/custody}; nothing here changes a record. It shows the item, its FIR
 * number and its place, never a victim's details; on a protected case (BNS 72), or with a person masked by hand, the
 * description and the newest hand-over's words are withheld from anyone but the case team and the malkhana, whose read of
 * a protected case's is logged ({@code property}). The counts are of what is listed, not a mark on anyone.
 */
@RestController
@RequestMapping("/api/property")
class PropertyController {
    static final int LIMIT = 500;
    /** An item is "due in court" when its case has a court date within this many days (the summons rule of the Court screen, decision 94). */
    static final int COURT_DAYS = 7;

    private final JdbcClient db;
    private final CaseTeam team;
    private final ProtectedReads reads;

    PropertyController(JdbcClient db, CaseTeam team, ProtectedReads reads) {
        this.db = db;
        this.team = team;
        this.reads = reads;
    }

    @GetMapping
    Map<String, Object> register(@AuthenticationPrincipal Jwt jwt) {
        UUID me = CaseTeam.user(jwt);
        var rows = db.sql("""
                select e.id, e.label, e.description, e.seal_no, e.seized_at, e.fir_id, fir.fir_no, fir.fir_year, s.name as station,
                       c.at as moved_at, c.location, c.purpose, c.received_by, c.place, c.seal_intact,
                       (select min(on_date) from court_event where fir_id = fir.id and on_date between ist_date(now()) and ist_date(now()) + ?) as court_date,
                       identity_protected_case(fir.id) as protected_case,
                       (identity_protected_case(fir.id) or exists (select 1 from person p where p.fir_id = fir.id and p.identity_masked))
                         and not (""" + team.includesSql("fir.id") + " or " + team.custodianSql() + """
                       ) as withheld
                from evidence_item e
                join fir on fir.id = e.fir_id
                join police_station s on s.id = fir.station_id
                left join lateral (select * from custody_event where item_id = e.id order by at desc, id desc limit 1) c on true
                where e.kind = 'physical' and """ + team.canSeePropertySql() + """
                order by e.seized_at desc, e.label limit ?""").params(COURT_DAYS, me, me, me, me, LIMIT + 1).query().listOfRows();
        boolean truncated = rows.size() > LIMIT;
        List<Map<String, Object>> items = truncated ? rows.subList(0, LIMIT) : rows;
        var counts = new LinkedHashMap<String, Integer>();
        for (String k : List.of("in_malkhana", "out", "released", "other", "not_stated", "not_logged", "due_in_court")) counts.put(k, 0);
        var readFirs = new java.util.LinkedHashSet<UUID>();
        for (var item : items) {
            // a protected case's item description and the words of its newest hand-over (who received it, where, why) can name
            // the victim (BNS 72), as can a person masked by hand: only the case team and the malkhana that holds it read them
            // (weekly review 12 Dec: the hand-over's words reached the front desk), and on a protected case that read is logged
            if (Boolean.TRUE.equals(item.get("withheld"))) {
                for (String k : List.of("description", "received_by", "location", "purpose")) item.put(k, null);
            } else if (Boolean.TRUE.equals(item.get("protected_case"))) readFirs.add((UUID) item.get("fir_id"));
            item.remove("protected_case");
            String status = status((String) item.get("place"), item.get("moved_at") != null);
            item.put("status", status);
            counts.merge(status, 1, Integer::sum);
            // needed in court within COURT_DAYS (item 13g): not yet at the court and not returned to its owner; the case's next date is kept for those only
            if (item.get("court_date") != null && ("court".equals(item.get("place")) || "released".equals(status))) item.put("court_date", null);
            else if (item.get("court_date") != null) counts.merge("due_in_court", 1, Integer::sum);
        }
        for (UUID f : readFirs) reads.fir(me, f, "property");
        var out = new LinkedHashMap<String, Object>();
        out.put("items", items);
        out.put("counts", counts);
        out.put("truncated", truncated);
        return out;
    }

    /**
     * Case property movement (plan section 10, screen 6): the seized physical items sent to a lab or a court and not yet
     * handed back to the malkhana or to the owner, the longest out first. An item is out from its first hand-over to a lab
     * or a court after it was last back; a later hand-over elsewhere, or with no place written, does not bring it back.
     * For the case team and the station's malkhana only (those who read a case's evidence). On a protected case, or with
     * a person masked by hand, no description and none of the hand-over's own words are sent. "report_on" is the day a
     * lab's or hospital's report on the item came in during this trip, so an item left behind after its report shows.
     */
    @GetMapping("/out")
    Map<String, Object> out(@AuthenticationPrincipal Jwt jwt) {
        UUID me = CaseTeam.user(jwt);
        var rows = db.sql("""
                select x.id, x.label, x.fir_id, x.fir_no, x.fir_year, x.station, x.sent_to, x.out_since, x.moved_at, x.place, x.seal_broken,
                       x.report_on, ist_date(now()) - ist_date(x.out_since) as days_out, ist_date(now()) - x.report_on as report_days, x.withheld,
                       case when x.withheld then null else x.description end as description,
                       case when x.withheld then null else x.received_by end as received_by,
                       case when x.withheld then null else x.location end as location,
                       case when x.withheld then null else x.purpose end as purpose
                from (
                  select e.id, e.label, e.description, e.fir_id, fir.fir_no, fir.fir_year, s.name as station, a.sent_to, a.since as out_since,
                    n.at as moved_at, n.place, n.received_by, n.location, n.purpose,
                    exists (select 1 from custody_event b where b.item_id = e.id and not b.seal_intact and b.at >= a.since) as seal_broken,
                    case when a.sent_to = 'lab' then (
                      select max(t.on_date) from expert_request r
                      join lateral (select status, on_date from expert_request_step where request_id = r.id and status <> 'reminder_sent'
                                    order by recorded_at desc, id desc limit 1) t on t.status = 'report_received'
                      where r.fir_id = e.fir_id and r.evidence_item_id = e.id and t.on_date >= ist_date(a.since)) end as report_on,
                    identity_protected_case(fir.id) or exists (select 1 from person p where p.fir_id = fir.id and p.identity_masked) as withheld
                  from evidence_item e
                  join fir on fir.id = e.fir_id
                  join police_station s on s.id = fir.station_id
                  join lateral (
                    select min(c.at) as since, (array_agg(c.place order by c.at desc, c.id desc))[1] as sent_to
                    from custody_event c where c.item_id = e.id and c.place in ('lab', 'court')
                      and not exists (select 1 from custody_event b where b.item_id = e.id and b.place in ('malkhana', 'owner') and (b.at, b.id) > (c.at, c.id))
                  ) a on a.since is not null
                  join lateral (select * from custody_event where item_id = e.id order by at desc, id desc limit 1) n on true
                  where e.kind = 'physical' and (""" + team.includesSql("fir.id") + " or " + team.custodianSql() + """
                  )
                ) x order by x.out_since, x.label, x.id limit ?""").params(me, me, LIMIT + 1).query().listOfRows();
        boolean truncated = rows.size() > LIMIT;
        return Map.of("items", truncated ? rows.subList(0, LIMIT) : rows, "truncated", truncated);
    }

    /** Where the item is by its newest hand-over: no hand-over logged, or a hand-over with no place stated, are told apart from "other". */
    static String status(String place, boolean handedOver) {
        if (!handedOver) return "not_logged";
        if (place == null) return "not_stated";
        return switch (place) {
            case "malkhana" -> "in_malkhana";
            case "lab", "court" -> "out";
            case "owner" -> "released";
            default -> "other";
        };
    }
}
