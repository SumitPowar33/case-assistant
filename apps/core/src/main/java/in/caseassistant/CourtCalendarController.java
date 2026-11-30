package in.caseassistant;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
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
 * The court calendar (plan section 10, screen 5): every court date of the user's case teams from today (India) for the
 * next {@link #DAYS} days, with the case's investigating officer, how many witnesses' summons are not yet served, and the
 * officer's duty roster entries of that day, so the screen can point out a clash. The case team's rule decides which
 * cases (the custody clock's: the IO's own, the SHO the station's, the SP the district's). No witness is named here:
 * only counts; the names are on the case's Court part. Who attends court is for people to decide.
 */
@RestController
class CourtCalendarController {
    static final int DAYS = 30;

    private final JdbcClient db;
    private final CaseTeam team;
    private final ObjectMapper json;

    CourtCalendarController(JdbcClient db, CaseTeam team, ObjectMapper json) {
        this.db = db;
        this.team = team;
        this.json = json;
    }

    /** The latest summons step per witness of the case (the Court part's rule). */
    private static final String LATEST = """
            (select distinct on (lower(btrim(witness))) status from court_summons where fir_id = f.id
             order by lower(btrim(witness)), recorded_at desc, id desc) w""";

    /** A duty roster entry of the station not cancelled. */
    private static final String LIVE = "not exists (select 1 from duty_assignment_cancel x where x.assignment_id = %s.id)";

    @GetMapping("/api/court-calendar")
    Map<String, Object> list(@AuthenticationPrincipal Jwt jwt) throws JsonProcessingException {
        UUID me = CaseTeam.user(jwt);
        String mine = "select fir.id from fir where " + team.readableFirsSql() + " and " + team.includesSql("fir.id");
        UUID[] ids = db.sql(mine).params(me, me, me).query(UUID.class).list().toArray(UUID[]::new);
        List<Map<String, Object>> rows = db.sql("""
                select c.id as event_id, c.on_date, c.on_date - ist_date(now()) as days_away, c.kind, c.court, c.case_no,
                  f.id as fir_id, f.fir_no, f.fir_year, s.name as station, f.io_id, u.full_name as io_name, u.rank as io_rank,
                  (select count(*) from %s where w.status in ('sent', 'not_served')) as summons_open,
                  (select count(*) from %s) as summons_total,
                  coalesce((select jsonb_agg(jsonb_build_object('kind', a.kind, 'shift', a.shift, 'post', a.post)
                                             order by array_position(array['morning','evening','night'], a.shift) nulls first, a.post)
                            from duty_assignment a where a.officer_id = f.io_id and a.on_date = c.on_date and a.station_id = f.station_id
                              and %s), '[]'::jsonb)::text as duties,
                  exists (select 1 from duty_assignment r where r.station_id = f.station_id and r.on_date >= ist_date(now()) and %s) as roster_used
                from court_event c join fir f on f.id = c.fir_id join police_station s on s.id = f.station_id
                  left join app_user u on u.id = f.io_id
                where c.fir_id = any(?) and c.on_date >= ist_date(now()) and c.on_date < ist_date(now()) + ?
                order by c.on_date, f.fir_year, f.fir_no, c.recorded_at, c.id limit 500"""
                .formatted(LATEST, LATEST, LIVE.formatted("a"), LIVE.formatted("r")))
                .params(ids, DAYS).query().listOfRows();
        List<Map<String, Object>> out = new java.util.ArrayList<>();
        for (var r : rows) {
            var row = new HashMap<>(r);
            row.put("duties", json.readTree((String) r.get("duties")));   // built by the query above, always a JSON list
            out.add(row);
        }
        return Map.of("days", DAYS, "hearings", out);
    }
}
