package in.caseassistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.web.servlet.MockMvc;

/** The custody clock (plan section 10): the accused in custody in exactly the user's own cases. Fictional data only. */
@SpringBootTest
@AutoConfigureMockMvc
class CustodyApiTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcClient db;
    @Autowired JwtEncoder tokens;
    @Autowired ObjectMapper json;
    int no = 0;
    UUID north, south, io, otherIo, sho, desk, farIo, mine;

    UUID station(String district) {
        return db.sql("insert into police_station (state_code, district_id, name) values ('IN',district_id_of('IN',?),?) returning id").params(district, "Fictional " + district + " PS").query(UUID.class).single();
    }

    UUID user(UUID station, String role) {
        return db.sql("insert into app_user (station_id, full_name, rank, role) values (?,?,'X',?) returning id").params(station, "Fictional " + role, role).query(UUID.class).single();
    }

    UUID fir(UUID station, UUID io) {
        return db.sql("""
                insert into fir (station_id, fir_year, fir_no, gd_entry_no, registered_at, information_received_at, contents_original, contents_language, action_taken, io_id)
                values (?,2026,?,'GD-1',now() - interval '5 days',now() - interval '5 days 1 hour','Fictional complaint','en','investigate',?) returning id""")
                .params(station, ++no, io).query(UUID.class).single();
    }

    UUID accused(UUID fir, String label) {
        return db.sql("insert into person (fir_id, role, label, full_name) values (?,'accused',?,?) returning id").params(fir, label, "Fictional " + label).query(UUID.class).single();
    }

    /** An arrest {@code hoursAgo} hours ago; a first remand {@code remandDaysAgo} days ago when not null. */
    UUID arrest(UUID person, UUID officer, int hoursAgo, Integer remandDaysAgo) {
        boolean remanded = remandDaysAgo != null;
        return db.sql("""
                insert into arrest (person_id, arrested_at, place, grounds, informed_name, arresting_officer, max_punishment, recorded_by,
                  first_remand_on, remand_recorded_by, remand_recorded_at)
                values (?, now() - make_interval(hours => ?), 'Fictional Road', array['Fictional ground'], 'Fictional Relative', ?, 'less_than_10_years', ?,
                  ist_date(now()) - ?::int, ?, ?) returning id""")
                .params(person, hoursAgo, officer, officer, remandDaysAgo, remanded ? officer : null, remanded ? java.time.OffsetDateTime.now() : null)
                .query(UUID.class).single();
    }

    JsonNode clock(UUID user) throws Exception {
        return json.readTree(mvc.perform(get("/api/custody").header("Authorization", TestAuth.bearer(tokens, user)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    static List<String> labels(JsonNode rows) {
        var out = new ArrayList<String>();
        rows.forEach(r -> out.add(r.get("person_label").asText()));
        return out;
    }

    @BeforeEach
    void cases() {
        db.sql("truncate fir, police_station, state_pack, app_user cascade").update();
        db.sql("insert into state_pack (code, name, version, languages) values ('IN','National','1',array['en'])").update();
        north = station("North");
        south = station("South");
        io = user(north, "io");
        otherIo = user(north, "io");
        sho = user(north, "sho");
        desk = user(north, "front_desk");
        farIo = user(south, "io");
        mine = fir(north, io);
        arrest(accused(mine, "A1"), io, 20, null);          // not yet produced: 4 hours left of the 24
        arrest(accused(mine, "A2"), io, 72, 2);             // remanded two days ago (60 days, BNSS 187(3))
        UUID released = arrest(accused(mine, "A3"), io, 96, 3);
        db.sql("update arrest set released_on = ist_date(now()), release_basis = 'bail', release_recorded_by = ?, release_recorded_at = now() where id = ?")
                .params(io, released).update();
        arrest(accused(fir(north, otherIo), "B1"), otherIo, 5, null);
        arrest(accused(fir(south, farIo), "C1"), farIo, 5, null);
    }

    @Test
    void theClockShowsTheAccusedInCustodyOfTheUsersOwnCasesWithTheirTimes() throws Exception {
        var rows = clock(io);
        assertThat(labels(rows)).containsExactly("A2", "A1");                        // oldest arrest first; the released A3 is gone
        var a2 = rows.get(0);
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        assertThat(a2.get("fir_id").asText()).isEqualTo(mine.toString());
        assertThat(a2.get("station").asText()).isEqualTo("Fictional North PS");
        assertThat(a2.get("first_remand_on").asText()).isEqualTo(today.minusDays(2).toString());
        assertThat(a2.get("chargesheet_last_day").asText()).isEqualTo(today.minusDays(2).plusDays(59).toString());
        assertThat(a2.get("days_left").asInt()).isEqualTo(57);
        assertThat(a2.get("chargesheet_filed_on").isNull()).isTrue();
        assertThat(a2.get("from_old_records").asBoolean()).isFalse();
        var a1 = rows.get(1);
        assertThat(a1.get("first_remand_on").isNull()).isTrue();
        assertThat(a1.get("chargesheet_last_day").isNull()).isTrue();
        assertThat(java.time.OffsetDateTime.parse(a1.get("produce_by").asText()))
                .isEqualTo(java.time.OffsetDateTime.parse(a1.get("arrested_at").asText()).plusHours(24));
        assertThat(a1.has("full_name")).isFalse();                                     // a label, never a name
        assertThat(rows.toString()).doesNotContain("Fictional A1").doesNotContain("Fictional Relative");
    }

    @Test
    void eachAccountSeesOnlyItsCaseTeamsAndTheFrontDeskNone() throws Exception {
        assertThat(labels(clock(otherIo))).containsExactly("B1");
        assertThat(labels(clock(sho))).containsExactlyInAnyOrder("A1", "A2", "B1");  // every case of the station
        assertThat(labels(clock(farIo))).containsExactly("C1");
        assertThat(clock(desk)).isEmpty();                                            // the front desk is on no case team
    }

    @Test
    void aChargesheetEndsTheLimitAndAConcludedCaseIsLeftOut() throws Exception {
        UUID b = db.sql("select p.id from person p where p.label = 'A2'").query(UUID.class).single();
        UUID cs = db.sql("insert into chargesheet (fir_id, filed_on, court, report_no, recorded_by) values (?, ist_date(now()), 'Fictional Court', 'CS-1', ?) returning id")
                .params(mine, io).query(UUID.class).single();
        db.sql("insert into chargesheet_accused (chargesheet_id, person_id) values (?,?)").params(cs, b).update();
        var a2 = clock(io).get(0);
        assertThat(a2.get("person_label").asText()).isEqualTo("A2");
        assertThat(a2.get("chargesheet_filed_on").asText()).isEqualTo(LocalDate.now(ZoneId.of("Asia/Kolkata")).toString());
        db.sql("update fir set concluded = true where id = ?").param(mine).update();
        assertThat(clock(io)).isEmpty();
    }
}
