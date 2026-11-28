package in.caseassistant;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The custody clock (plan section 10, screen 2): every accused still in custody in the cases the user is on the team of
 * (the Dashboard's rule: the IO's own cases, every case of the station for the SHO, of the district for the SP), with the
 * time of arrest, the BNSS 58 production time (24 hours, journey time excluded), the first remand and the BNSS 187(3)
 * last day. A release ends the clock; a concluded case is left out. Only the person's label (A1, A2) is given, never a name.
 */
@RestController
class CustodyController {
    private final JdbcClient db;
    private final CaseTeam team;

    CustodyController(JdbcClient db, CaseTeam team) {
        this.db = db;
        this.team = team;
    }

    @GetMapping("/api/custody")
    List<Map<String, Object>> custody(@AuthenticationPrincipal Jwt jwt) {
        UUID me = CaseTeam.user(jwt);
        String mine = "select fir.id from fir where " + team.readableFirsSql() + " and " + team.includesSql("fir.id");
        UUID[] ids = db.sql(mine).params(me, me, me).query(UUID.class).list().toArray(UUID[]::new);
        return db.sql("""
                select a.id as arrest_id, f.id as fir_id, f.fir_no, f.fir_year, s.name as station, p.label as person_label,
                  c.arrested_at, c.arrested_at + interval '24 hours' as produce_by, c.first_remand_on,
                  coalesce(c.first_remand_on > ist_date(c.arrested_at + interval '24 hours'), false) as remand_after_24_hours,
                  arrest_last_day(a.id) as chargesheet_last_day, arrest_last_day(a.id) - ist_date(now()) as days_left,
                  chargesheet_filed_for(a.person_id) as chargesheet_filed_on, a.import_batch_id is not null as from_old_records
                from arrest a join arrest_current c on c.id = a.id join person p on p.id = a.person_id
                  join fir f on f.id = p.fir_id join police_station s on s.id = f.station_id
                where f.id = any(?) and c.released_on is null and not f.concluded
                order by c.arrested_at, a.id limit 500""").param(ids).query().listOfRows();
    }
}
