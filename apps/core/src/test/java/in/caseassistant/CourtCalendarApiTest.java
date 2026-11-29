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

/** The court calendar (plan section 10, screen 5): the coming court dates of exactly the user's case teams, with summons counts and the IO's roster. Fictional data only. */
@SpringBootTest
@AutoConfigureMockMvc
class CourtCalendarApiTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcClient db;
    @Autowired JwtEncoder tokens;
    @Autowired ObjectMapper json;
    int no = 0;
    UUID north, south, io, otherIo, sho, desk, farIo, one, two, three, far;
    UUID soon, later, others, farAway;
    final LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));

    UUID station(String district) {
        return db.sql("insert into police_station (state_code, district_id, name) values ('IN',district_id_of('IN',?),?) returning id").params(district, "Fictional " + district + " PS").query(UUID.class).single();
    }

    UUID user(UUID station, String role) {
        return db.sql("insert into app_user (station_id, full_name, rank, role) values (?,?,'PSI',?) returning id").params(station, "Fictional " + role + " " + (++no), role).query(UUID.class).single();
    }

    UUID fir(UUID station, UUID io) {
        return db.sql("""
                insert into fir (station_id, fir_year, fir_no, gd_entry_no, registered_at, information_received_at, contents_original, contents_language, action_taken, io_id)
                values (?, extract(year from now() at time zone 'Asia/Kolkata'), ?, 'GD-1', now() - interval '60 days', now() - interval '60 days 2 hours', 'Fictional complaint', 'en', 'investigate', ?) returning id""")
                .params(station, ++no, io).query(UUID.class).single();
    }

    UUID hearing(UUID fir, UUID by, String kind, int inDays) {
        return db.sql("insert into court_event (fir_id, kind, on_date, court, case_no, recorded_by) values (?, ?, ?, 'Fictional Sessions Court', 'SC 12/2026', ?) returning id")
                .params(fir, kind, today.plusDays(inDays), by).query(UUID.class).single();
    }

    void summons(UUID fir, UUID by, String witness, String status) {
        db.sql("insert into court_summons (fir_id, witness, status, on_date, recorded_by) values (?, ?, ?, ?, ?)").params(fir, witness, status, today, by).update();
    }

    UUID duty(UUID station, UUID officer, int inDays, String kind, String shift, String post, UUID by) {
        return db.sql("insert into duty_assignment (station_id, officer_id, on_date, kind, shift, post, recorded_by) values (?, ?, ?, ?, ?, ?, ?) returning id")
                .params(station, officer, today.plusDays(inDays), kind, shift, post, by).query(UUID.class).single();
    }

    JsonNode calendar(UUID user) throws Exception {
        return json.readTree(mvc.perform(get("/api/court-calendar").header("Authorization", TestAuth.bearer(tokens, user)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    static List<String> ids(JsonNode body) {
        var out = new ArrayList<String>();
        body.get("hearings").forEach(r -> out.add(r.get("event_id").asText()));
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
        one = fir(north, io);
        two = fir(north, io);
        three = fir(north, otherIo);
        far = fir(south, farIo);
        hearing(one, io, "charge_framing", -1);                     // past: not on the calendar
        soon = hearing(one, io, "prosecution_evidence", 2);
        later = hearing(two, io, "arguments", 29);                  // the last day of the 30
        hearing(two, io, "judgment", 30);                           // one day too far
        others = hearing(three, otherIo, "cognizance", 0);          // today counts
        farAway = hearing(far, farIo, "other", 5);
        summons(one, io, "Fictional Witness A", "sent");
        summons(one, io, "fictional witness a ", "served");         // the latest step of a witness counts
        summons(one, io, "Fictional Witness B", "not_served");
        summons(one, io, "Fictional Witness C", "appeared");
        summons(two, io, "Fictional Witness D", "sent");
        duty(north, io, 2, "weekly_off", null, null, sho);
        UUID cancelled = duty(north, io, 2, "duty", "morning", "court", sho);
        db.sql("insert into duty_assignment_cancel (assignment_id, reason, cancelled_by) values (?, 'Fictional change of plan', ?)").params(cancelled, sho).update();
        duty(north, otherIo, 0, "duty", "evening", "patrol", sho);
        duty(north, otherIo, 0, "duty", "morning", "court", sho);
    }

    @Test
    void theCalendarListsTheComingCourtDatesOfTheUsersCasesWithCountsAndTheRoster() throws Exception {
        var body = calendar(io);
        assertThat(body.get("days").asInt()).isEqualTo(30);
        assertThat(ids(body)).containsExactly(soon.toString(), later.toString());   // past, 30 days away and others' cases: not here
        var a = body.get("hearings").get(0);
        assertThat(a.get("on_date").asText()).isEqualTo(today.plusDays(2).toString());
        assertThat(a.get("days_away").asInt()).isEqualTo(2);
        assertThat(a.get("kind").asText()).isEqualTo("prosecution_evidence");
        assertThat(a.get("court").asText()).isEqualTo("Fictional Sessions Court");
        assertThat(a.get("case_no").asText()).isEqualTo("SC 12/2026");
        assertThat(a.get("fir_id").asText()).isEqualTo(one.toString());
        assertThat(a.get("station").asText()).isEqualTo("Fictional North PS");
        assertThat(a.get("io_id").asText()).isEqualTo(io.toString());
        assertThat(a.get("io_rank").asText()).isEqualTo("PSI");
        assertThat(a.get("summons_open").asInt()).isEqualTo(1);                  // A served, B not served, C appeared
        assertThat(a.get("summons_total").asInt()).isEqualTo(3);
        assertThat(a.get("duties").size()).isEqualTo(1);                        // the cancelled court duty is left out
        assertThat(a.get("duties").get(0).get("kind").asText()).isEqualTo("weekly_off");
        assertThat(a.get("duties").get(0).get("shift").isNull()).isTrue();
        assertThat(a.get("roster_used").asBoolean()).isTrue();
        var b = body.get("hearings").get(1);
        assertThat(b.get("days_away").asInt()).isEqualTo(29);
        assertThat(b.get("summons_open").asInt()).isEqualTo(1);
        assertThat(b.get("duties").isArray()).isTrue();
        assertThat(b.get("duties").size()).isZero();
        assertThat(body.toString()).doesNotContain("Fictional Witness").doesNotContain("Fictional complaint");   // counts only, never names
    }

    @Test
    void eachAccountSeesOnlyItsCaseTeamsAndTheFrontDeskNone() throws Exception {
        var mine = calendar(otherIo);
        assertThat(ids(mine)).containsExactly(others.toString());
        var d = mine.get("hearings").get(0).get("duties");
        assertThat(d.get(0).get("shift").asText()).isEqualTo("morning");          // the day's entries in shift order
        assertThat(d.get(0).get("post").asText()).isEqualTo("court");
        assertThat(d.get(1).get("post").asText()).isEqualTo("patrol");
        assertThat(ids(calendar(sho))).containsExactly(others.toString(), soon.toString(), later.toString());
        var south = calendar(farIo);
        assertThat(ids(south)).containsExactly(farAway.toString());
        assertThat(south.get("hearings").get(0).get("roster_used").asBoolean()).isFalse();   // that station writes no roster
        assertThat(south.get("hearings").get(0).get("summons_total").asInt()).isZero();
        assertThat(calendar(desk).get("hearings")).isEmpty();
    }

    @Test
    void anOfficerWhoLeftTheStationKeepsNoCalendarOfItsCases() throws Exception {
        db.sql("update app_user set station_id = ? where id = ?").params(south, io).update();
        assertThat(calendar(io).get("hearings")).isEmpty();
        assertThat(ids(calendar(sho))).contains(soon.toString());                // the station's SHO still sees the case
        mvc.perform(get("/api/court-calendar")).andExpect(status().isUnauthorized());
    }
}
