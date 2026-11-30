package in.caseassistant;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * The district view (plan section 10, screen 7): for each police station in the user's reach, how many open cases have a
 * deadline past or coming and how many have no investigating officer at the station, and the cases whose nearest deadline
 * is within {@link #WINDOW_DAYS} days with the gaps their readiness check still has open. Needs the permission
 * {@code district.view}; the cases are exactly those the user may read as case team (CaseTeam), less the concluded ones
 * and those whose final report is signed. It sends no person's name, no section and no addressee: only numbers, FIR
 * numbers, station names and the kind of deadline. It counts what the files hold; it rates no station and no officer.
 */
@RestController
class DistrictController {
    static final String VIEW = "district.view";
    static final int WINDOW_DAYS = 21;
    /** The readiness check is worked out case by case, so only this many cases, the nearest deadlines first, are listed. */
    static final int LIMIT = 100;

    /** Each of the cases' nearest deadline (one ? = the case ids). A notice reply's kind carries its addressee: cut off. */
    private static final String NEAREST = """
            (select distinct on (d.fir_id) d.fir_id, split_part(d.kind, ':', 1) as kind, d.due_on, d.due_on - ist_date(now()) as days_left
             from case_deadline d where d.fir_id = any(?) and d.due_on is not null order by d.fir_id, d.due_on, d.kind) n""";

    private final JdbcClient db;
    private final CaseTeam team;
    private final ReadinessController readiness;

    DistrictController(JdbcClient db, CaseTeam team, ReadinessController readiness) {
        this.db = db;
        this.team = team;
        this.readiness = readiness;
    }

    @GetMapping("/api/district")
    Map<String, Object> view(@AuthenticationPrincipal Jwt jwt) {
        UUID me = CaseTeam.user(jwt);
        if (!team.can(me, VIEW)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only an officer in charge of a district can open the district view.");
        String open = "select fir.id from fir where " + team.readableFirsSql() + " and " + team.includesSql("fir.id")
                + " and not fir.concluded and not exists (select 1 from final_report_draft r where r.fir_id = fir.id and r.status = 'signed')";
        UUID[] ids = db.sql(open).params(me, me, me).query(UUID.class).list().toArray(UUID[]::new);

        var near = db.sql("select f.id as fir_id, f.fir_no, f.fir_year, f.station_id, s.name as station, n.kind, n.due_on, n.days_left from "
                        + NEAREST + " join fir f on f.id = n.fir_id join police_station s on s.id = f.station_id"
                        + " where n.days_left <= ? order by n.due_on, f.fir_year, f.fir_no, f.id limit ?")
                .params(ids, WINDOW_DAYS, LIMIT + 1).query().listOfRows();
        boolean truncated = near.size() > LIMIT;
        var cases = new ArrayList<Map<String, Object>>();
        var gaps = new LinkedHashMap<UUID, long[]>();   // station -> {listed cases with an open gap, open gaps}
        for (var r : truncated ? near.subList(0, LIMIT) : near) {
            var c = new LinkedHashMap<String, Object>(r);
            long openGaps = readiness.openGaps((UUID) r.get("fir_id"));
            c.put("open_gaps", openGaps);
            var sum = gaps.computeIfAbsent((UUID) r.get("station_id"), k -> new long[2]);
            if (openGaps > 0) sum[0]++;
            sum[1] += openGaps;
            c.remove("station_id");
            cases.add(c);
        }

        List<Map<String, Object>> stations = db.sql("""
                select s.id as station_id, s.name as station, count(*) as open_cases,
                  count(*) filter (where n.days_left < 0) as overdue,
                  count(*) filter (where n.days_left between 0 and 7) as due_7,
                  count(*) filter (where n.days_left between 8 and ?) as due_later,
                  count(*) filter (where io.id is null or not io.active or io.station_id is distinct from f.station_id) as without_io
                from fir f join police_station s on s.id = f.station_id left join app_user io on io.id = f.io_id
                  left join %s on n.fir_id = f.id
                where f.id = any(?) group by s.id, s.name order by s.name, s.id""".formatted(NEAREST))
                .params(WINDOW_DAYS, ids, ids).query().listOfRows();
        var rows = new ArrayList<Map<String, Object>>();
        for (var s : stations) {
            var row = new LinkedHashMap<String, Object>(s);
            var sum = gaps.getOrDefault((UUID) s.get("station_id"), new long[2]);
            row.put("cases_with_gaps", sum[0]);
            row.put("open_gaps", sum[1]);
            rows.add(row);
        }
        var out = new LinkedHashMap<String, Object>();
        out.put("window_days", WINDOW_DAYS);
        out.put("stations", rows);
        out.put("cases", cases);
        out.put("truncated", truncated);
        return out;
    }
}
