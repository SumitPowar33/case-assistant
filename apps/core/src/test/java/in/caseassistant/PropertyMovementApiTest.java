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

/** Property out of the malkhana (plan section 10, screen 6): which items are out and not back, since when, and who sees them. Fictional data only. */
@SpringBootTest
@AutoConfigureMockMvc
class PropertyMovementApiTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcClient db;
    @Autowired JwtEncoder tokens;
    @Autowired ObjectMapper json;
    int no = 0;
    UUID north, south, io, otherIo, sho, desk, keeper, farKeeper, farIo, fir, farFir;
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
                values (?, 2026, ?, 'GD-1', now() - interval '90 days', now() - interval '90 days 2 hours', 'Fictional complaint', 'en', 'investigate', ?) returning id""")
                .params(station, ++no, io).query(UUID.class).single();
    }

    UUID item(UUID firId, String label, String kind) {
        return db.sql("""
                insert into evidence_item (fir_id, label, description, kind, seized_at, seizure_memo, sha256)
                values (?, ?, ?, ?, now() - interval '80 days', 'SM-1', ?) returning id""")
                .params(firId, label, "Fictional thing " + label, kind, "electronic".equals(kind) ? "a".repeat(64) : null).query(UUID.class).single();
    }

    /** A hand-over at noon India time, the given number of days ago. */
    void moved(UUID item, int daysAgo, String place, boolean sealIntact) {
        db.sql("""
                insert into custody_event (item_id, at, handed_by, received_by, location, purpose, seal_intact, place)
                values (?, ((ist_date(now()) - ?) + time '12:00') at time zone 'Asia/Kolkata', 'HC Fictional Store', ?, ?, 'Fictional purpose', ?, ?)""")
                .params(item, daysAgo, "Fictional receiver " + daysAgo, "Fictional location " + daysAgo, sealIntact, place).update();
    }

    void moved(UUID item, int daysAgo, String place) {
        moved(item, daysAgo, place, true);
    }

    UUID request(UUID firId, UUID item, int sentDaysAgo) {
        return db.sql("insert into expert_request (fir_id, kind, subject, sent_to, sent_on, evidence_item_id, recorded_by) values (?, 'forensic', 'Fictional examination', 'Fictional Lab', ?, ?, ?) returning id")
                .params(firId, today.minusDays(sentDaysAgo), item, io).query(UUID.class).single();
    }

    void step(UUID request, UUID firId, String status, int daysAgo) {
        db.sql("insert into expert_request_step (request_id, fir_id, status, on_date, recorded_by) values (?, ?, ?, ?, ?)").params(request, firId, status, today.minusDays(daysAgo), io).update();
    }

    JsonNode out(UUID user) throws Exception {
        return json.readTree(mvc.perform(get("/api/property/out").header("Authorization", TestAuth.bearer(tokens, user)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    static List<String> labels(JsonNode body) {
        var labels = new ArrayList<String>();
        body.get("items").forEach(i -> labels.add(i.get("label").asText()));
        return labels;
    }

    static JsonNode row(JsonNode body, String label) {
        for (var i : body.get("items")) if (i.get("label").asText().equals(label)) return i;
        throw new AssertionError(label + " is not listed in " + body);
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
        keeper = user(north, "malkhana");
        farKeeper = user(south, "malkhana");
        farIo = user(south, "io");
        fir = fir(north, io);
        farFir = fir(south, farIo);
    }

    @Test
    void anItemIsOutFromItsFirstHandOverToALabOrCourtUntilItIsBack() throws Exception {
        UUID atLab = item(fir, "E-01", "physical");
        moved(atLab, 20, "malkhana");
        moved(atLab, 10, "lab");
        UUID returned = item(fir, "E-02", "physical");
        moved(returned, 10, "lab");
        moved(returned, 5, "malkhana");
        UUID toOwner = item(fir, "E-03", "physical");
        moved(toOwner, 10, "court");
        moved(toOwner, 5, "owner");
        UUID elsewhere = item(fir, "E-04", "physical");
        moved(elsewhere, 9, "lab");
        moved(elsewhere, 2, "other");                 // not back: only the malkhana or the owner brings an item back
        UUID onward = item(fir, "E-05", "physical");
        moved(onward, 40, "lab");
        moved(onward, 3, "court");                    // one trip, out since the lab, now in court
        UUID again = item(fir, "E-06", "physical");
        moved(again, 50, "lab");
        moved(again, 30, "malkhana");
        moved(again, 1, "lab");                       // the second trip counts from its own start
        UUID unnamed = item(fir, "E-07", "physical");
        moved(unnamed, 8, "lab");
        moved(unnamed, 7, null);                      // a hand-over with no place written does not bring it back
        item(fir, "E-08", "physical");                // never handed over
        moved(item(fir, "E-09", "physical"), 4, "other");   // never sent to a lab or a court
        moved(item(fir, "E-10", "electronic"), 6, "lab");   // the screen is for the physical property of the register

        var body = out(io);
        assertThat(body.get("truncated").asBoolean()).isFalse();
        assertThat(labels(body)).containsExactly("E-05", "E-01", "E-04", "E-07", "E-06");   // the longest out first
        var one = row(body, "E-01");
        assertThat(one.get("sent_to").asText()).isEqualTo("lab");
        assertThat(one.get("days_out").asInt()).isEqualTo(10);
        assertThat(one.get("place").asText()).isEqualTo("lab");
        assertThat(one.get("received_by").asText()).isEqualTo("Fictional receiver 10");
        assertThat(one.get("location").asText()).isEqualTo("Fictional location 10");
        assertThat(one.get("purpose").asText()).isEqualTo("Fictional purpose");
        assertThat(one.get("description").asText()).isEqualTo("Fictional thing E-01");
        assertThat(one.get("fir_id").asText()).isEqualTo(fir.toString());
        assertThat(one.get("station").asText()).isEqualTo("Fictional North PS");
        assertThat(one.get("seal_broken").asBoolean()).isFalse();
        assertThat(one.get("report_on").isNull()).isTrue();
        assertThat(one.get("report_days").isNull()).isTrue();
        assertThat(one.get("withheld").asBoolean()).isFalse();
        assertThat(row(body, "E-04").get("sent_to").asText()).isEqualTo("lab");
        assertThat(row(body, "E-04").get("place").asText()).isEqualTo("other");
        assertThat(row(body, "E-05").get("sent_to").asText()).isEqualTo("court");
        assertThat(row(body, "E-05").get("days_out").asInt()).isEqualTo(40);
        assertThat(row(body, "E-06").get("days_out").asInt()).isEqualTo(1);
        assertThat(row(body, "E-07").get("place").isNull()).isTrue();
        assertThat(body.toString()).doesNotContain("Fictional complaint");
    }

    @Test
    void aBrokenSealCountsOnlyFromTheTripTheItemIsOn() throws Exception {
        UUID before = item(fir, "E-01", "physical");
        moved(before, 30, "lab", false);
        moved(before, 20, "malkhana");
        moved(before, 10, "lab");
        UUID during = item(fir, "E-02", "physical");
        moved(during, 12, "lab", false);
        moved(during, 11, "lab");                     // a later intact entry does not hide it
        var body = out(io);
        assertThat(row(body, "E-01").get("seal_broken").asBoolean()).isFalse();
        assertThat(row(body, "E-02").get("seal_broken").asBoolean()).isTrue();
    }

    @Test
    void aReportCountsWhenItCameInDuringThisTripAndIsTheNewestStep() throws Exception {
        UUID in = item(fir, "E-01", "physical");
        moved(in, 20, "lab");
        UUID r = request(fir, in, 21);
        step(r, fir, "report_received", 8);
        step(r, fir, "reminder_sent", 1);             // a reminder after it does not take the report back
        UUID earlier = item(fir, "E-02", "physical");
        step(request(fir, earlier, 60), fir, "report_received", 30);   // the report of an earlier trip
        moved(earlier, 15, "lab");
        UUID corrected = item(fir, "E-03", "physical");
        moved(corrected, 14, "lab");
        UUID c = request(fir, corrected, 14);
        step(c, fir, "report_received", 5);
        step(c, fir, "at_lab", 4);                    // the newest step says it is still at the lab
        UUID court = item(fir, "E-04", "physical");
        moved(court, 13, "lab");
        step(request(fir, court, 13), fir, "report_received", 6);
        moved(court, 2, "court");                     // now in court: the lab's report is not what keeps it out
        UUID sameDay = item(fir, "E-05", "physical");
        moved(sameDay, 3, "lab");
        step(request(fir, sameDay, 3), fir, "report_received", 3);

        var body = out(io);
        assertThat(row(body, "E-01").get("report_on").asText()).isEqualTo(today.minusDays(8).toString());
        assertThat(row(body, "E-01").get("report_days").asInt()).isEqualTo(8);
        assertThat(row(body, "E-02").get("report_on").isNull()).isTrue();
        assertThat(row(body, "E-03").get("report_on").isNull()).isTrue();
        assertThat(row(body, "E-04").get("report_on").isNull()).isTrue();
        assertThat(row(body, "E-05").get("report_days").asInt()).isEqualTo(3);
    }

    @Test
    void onlyTheCaseTeamAndTheStationsMalkhanaSeeIt() throws Exception {
        moved(item(fir, "E-01", "physical"), 5, "lab");
        moved(item(farFir, "F-01", "physical"), 5, "court");
        for (UUID who : List.of(io, sho, keeper)) assertThat(labels(out(who))).containsExactly("E-01");
        assertThat(labels(out(farKeeper))).containsExactly("F-01");
        assertThat(labels(out(farIo))).containsExactly("F-01");
        assertThat(labels(out(desk))).isEmpty();      // reads the station's FIRs, not their records
        assertThat(labels(out(otherIo))).isEmpty();
        db.sql("update app_user set station_id = ? where id = ?").params(south, io).update();
        assertThat(labels(out(io))).isEmpty();        // an IO who left the station keeps none of its cases
        db.sql("update app_user set active = false where id = ?").params(keeper).update();
        mvc.perform(get("/api/property/out").header("Authorization", TestAuth.bearer(tokens, keeper))).andExpect(status().isUnauthorized());   // a closed account
        mvc.perform(get("/api/property/out")).andExpect(status().isUnauthorized());
    }

    @Test
    void aProtectedCaseOrAMaskedPersonSendsNoDescriptionOrWordsOfAHandOver() throws Exception {
        moved(item(fir, "E-01", "physical"), 5, "lab");
        db.sql("insert into fir_section (fir_id, act, section) values (?, 'BNS', '64(1)')").param(fir).update();
        UUID masked = fir(north, io);
        db.sql("insert into person (fir_id, role, label, full_name, identity_masked) values (?, 'witness', 'W1', 'Fictional Masked', true)").param(masked).update();
        moved(item(masked, "E-02", "physical"), 4, "court");
        for (UUID who : List.of(io, sho, keeper)) {
            var body = out(who);
            for (String label : List.of("E-01", "E-02")) {
                var r = row(body, label);
                assertThat(r.get("withheld").asBoolean()).isTrue();
                for (String field : List.of("description", "received_by", "location", "purpose")) assertThat(r.get(field).isNull()).as(label + " " + field).isTrue();
                assertThat(r.get("days_out").asInt()).isPositive();
            }
            assertThat(body.toString()).doesNotContain("Fictional thing").doesNotContain("Fictional receiver").doesNotContain("Fictional location")
                    .doesNotContain("Fictional purpose").doesNotContain("Fictional Masked");
        }
    }

    @Test
    void theListStopsAtTheLimitAndSaysSo() throws Exception {
        db.sql("""
                insert into evidence_item (fir_id, label, description, kind, seized_at, seizure_memo)
                select ?, 'P-' || g, 'Fictional item', 'physical', now(), 'SM' from generate_series(1, ?) g""").params(fir, PropertyController.LIMIT + 3).update();
        db.sql("""
                insert into custody_event (item_id, at, handed_by, received_by, location, purpose, seal_intact, place)
                select id, now() - interval '1 day', 'A', 'B', 'C', 'D', true, 'lab' from evidence_item where fir_id = ?""").param(fir).update();
        var body = out(io);
        assertThat(body.get("truncated").asBoolean()).isTrue();
        assertThat(body.get("items").size()).isEqualTo(PropertyController.LIMIT);
    }
}
