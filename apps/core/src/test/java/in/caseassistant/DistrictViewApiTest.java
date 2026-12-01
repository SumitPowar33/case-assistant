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

/** The district view (plan section 10, screen 7): counts per station and the cases at risk of exactly the SP's district, with no name. Fictional data only. */
@SpringBootTest
@AutoConfigureMockMvc
class DistrictViewApiTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcClient db;
    @Autowired JwtEncoder tokens;
    @Autowired ObjectMapper json;
    int no = 0;
    UUID one, two, south, io, secondIo, southIo, sho, sp, farSp;
    final LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));

    UUID station(String district, String name) {
        return db.sql("insert into police_station (state_code, district_id, name) values ('IN',district_id_of('IN',?),?) returning id").params(district, name).query(UUID.class).single();
    }

    UUID user(UUID station, String role) {
        return db.sql("insert into app_user (station_id, full_name, rank, role) values (?,?,'PSI',?) returning id").params(station, "Fictional " + role + " " + (++no), role).query(UUID.class).single();
    }

    /** An FIR registered 40 days ago: its own legal deadline (the victim's progress update) is more than 21 days away. */
    UUID fir(UUID station, UUID io) {
        return db.sql("""
                insert into fir (station_id, fir_year, fir_no, gd_entry_no, registered_at, information_received_at, contents_original, contents_language, action_taken, io_id)
                values (?, 2026, ?, 'GD-1', now() - interval '40 days', now() - interval '40 days 2 hours', 'Fictional complaint', 'en', 'investigate', ?) returning id""")
                .params(station, ++no, io).query(UUID.class).single();
    }

    /** A sent notice whose reply is due the given number of days from today (India): the case's nearest deadline. */
    void replyDue(UUID fir, UUID by, int inDays) {
        db.sql("""
                insert into notice (fir_id, kind, addressee, items_requested, body, status, issued_at, reply_due_on, signed_by)
                values (?, 'BNSS_94', 'Nodal Officer, Fictional Addressee Bank', array['Fictional statement'], 'Fictional letter', 'sent', now() - interval '30 days', ?, ?)""")
                .params(fir, today.plusDays(inDays), by).update();
    }

    JsonNode view(UUID user) throws Exception {
        return json.readTree(mvc.perform(get("/api/district").header("Authorization", TestAuth.bearer(tokens, user)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    static JsonNode station(JsonNode body, String name) {
        for (var s : body.get("stations")) if (s.get("station").asText().equals(name)) return s;
        throw new AssertionError(name + " is not listed in " + body);
    }

    static List<String> cases(JsonNode body) {
        var ids = new ArrayList<String>();
        body.get("cases").forEach(c -> ids.add(c.get("fir_id").asText()));
        return ids;
    }

    @BeforeEach
    void district() {
        db.sql("truncate fir, police_station, state_pack, app_user cascade").update();
        db.sql("insert into state_pack (code, name, version, languages) values ('IN','National','1',array['en'])").update();
        one = station("North", "Fictional A PS");
        two = station("North", "Fictional B PS");
        south = station("South", "Fictional C PS");
        io = user(one, "io");
        secondIo = user(two, "io");
        southIo = user(south, "io");
        sho = user(one, "sho");
        sp = user(one, "sp");
        farSp = user(south, "sp");
    }

    @Test
    void theSpSeesEachStationOfTheDistrictByItsNearestDeadlines() throws Exception {
        UUID overdue = fir(one, io), week = fir(one, io), edge = fir(one, io), later = fir(one, io), beyond = fir(one, io), quiet = fir(one, io);
        replyDue(overdue, io, -1);
        replyDue(week, io, 0);
        replyDue(edge, io, 7);
        replyDue(later, io, 21);
        replyDue(beyond, io, 22);
        replyDue(overdue, io, 5);                       // the nearest of a case counts, once
        UUID second = fir(two, secondIo), unassigned = fir(two, null), moved = fir(two, io);
        replyDue(second, secondIo, 8);
        replyDue(fir(south, southIo), southIo, -3);     // another district

        var body = view(sp);
        assertThat(body.get("window_days").asInt()).isEqualTo(21);
        assertThat(body.get("truncated").asBoolean()).isFalse();
        assertThat(body.get("stations")).hasSize(2);
        var a = station(body, "Fictional A PS");
        assertThat(a.get("station_id").asText()).isEqualTo(one.toString());
        assertThat(a.get("open_cases").asInt()).isEqualTo(6);
        assertThat(a.get("overdue").asInt()).isEqualTo(1);
        assertThat(a.get("due_7").asInt()).isEqualTo(2);       // today and day 7
        assertThat(a.get("due_later").asInt()).isEqualTo(1);   // day 21; day 22 and the case with only far deadlines are not
        assertThat(a.get("without_io").asInt()).isZero();
        var b = station(body, "Fictional B PS");
        assertThat(b.get("open_cases").asInt()).isEqualTo(3);
        assertThat(b.get("due_later").asInt()).isEqualTo(1);
        assertThat(b.get("without_io").asInt()).isEqualTo(2);   // no IO, and an IO posted at another station
        assertThat(cases(body)).containsExactly(overdue.toString(), week.toString(), edge.toString(), second.toString(), later.toString())
                .doesNotContain(beyond.toString(), quiet.toString(), unassigned.toString(), moved.toString());
        var first = body.get("cases").get(0);
        assertThat(first.get("days_left").asInt()).isEqualTo(-1);
        assertThat(first.get("due_on").asText()).isEqualTo(today.minusDays(1).toString());
        assertThat(first.get("kind").asText()).isEqualTo("notice_reply");   // the addressee is cut off
        assertThat(first.get("station").asText()).isEqualTo("Fictional A PS");
        assertThat(first.has("station_id")).isFalse();
        assertThat(body.toString()).doesNotContain("Fictional Addressee").doesNotContain("Fictional complaint").doesNotContain("Fictional io");

        var far = view(farSp);
        assertThat(far.get("stations")).hasSize(1);
        assertThat(station(far, "Fictional C PS").get("overdue").asInt()).isEqualTo(1);
    }

    @Test
    void theOpenReadinessGapsOfTheListedCasesAreCountedAndAnAcceptedOneIsNot() throws Exception {
        UUID gap = fir(one, io), none = fir(one, io);
        replyDue(gap, io, 3);
        replyDue(none, io, 4);
        // a sexual-offence FIR with a child victim and no POCSO section: gaps of the readiness check without a playbook
        db.sql("insert into fir_section (fir_id, act, section) values (?, 'BNS', '64(1)')").param(gap).update();
        db.sql("insert into person (fir_id, role, label, full_name, age_years) values (?, 'victim', 'V1', 'Fictional Child', 12)").param(gap).update();
        var body = view(sp);
        long expected = body.get("cases").get(0).get("open_gaps").asLong();
        assertThat(expected).isPositive();
        assertThat(body.get("cases").get(1).get("open_gaps").asLong()).isZero();
        var a = station(body, "Fictional A PS");
        assertThat(a.get("open_gaps").asLong()).isGreaterThanOrEqualTo(expected);
        assertThat(a.get("cases_with_gaps").asLong()).isPositive();
        assertThat(body.toString()).doesNotContain("Fictional Child");

        db.sql("insert into readiness_override (fir_id, gap_key, reason, decided_by) values (?, 'pocso-section', 'Fictional reason for accepting', ?)").params(gap, sho).update();
        assertThat(view(sp).get("cases").findValues("open_gaps").stream().mapToLong(JsonNode::asLong).sum()).isEqualTo(a.get("open_gaps").asLong() - 1);
    }

    @Test
    void concludedCasesAndSignedReportsAreNotOpen() throws Exception {
        UUID open = fir(one, io), concluded = fir(one, io), signed = fir(one, io), draft = fir(one, io);
        for (UUID f : List.of(open, concluded, signed, draft)) replyDue(f, io, 2);
        db.sql("update fir set concluded = true where id = ?").param(concluded).update();
        db.sql("insert into final_report_draft (fir_id, language, facts_text, evidence_text, status, created_by) values (?, 'en', 'x', 'y', 'draft', ?)").params(draft, io).update();
        UUID report = db.sql("insert into final_report_draft (fir_id, language, facts_text, evidence_text, created_by) values (?, 'en', 'Fictional facts written out here', 'Fictional evidence written out here', ?) returning id").params(signed, io).query(UUID.class).single();
        db.sql("update final_report_draft set status = 'submitted', submitted_by = ? where id = ?").params(io, report).update();
        db.sql("update final_report_draft set status = 'approved', decided_by = ? where id = ?").params(sho, report).update();
        db.sql("update final_report_draft set status = 'signed', signed_by = ? where id = ?").params(io, report).update();
        var body = view(sp);
        assertThat(station(body, "Fictional A PS").get("open_cases").asInt()).isEqualTo(2);
        assertThat(cases(body)).containsExactlyInAnyOrder(open.toString(), draft.toString());
    }

    @Test
    void onlyTheHolderOfTheViewPermissionOpensIt() throws Exception {
        for (UUID who : List.of(sho, io, user(one, "front_desk"), user(one, "malkhana")))
            mvc.perform(get("/api/district").header("Authorization", TestAuth.bearer(tokens, who))).andExpect(status().isForbidden());
        mvc.perform(get("/api/district")).andExpect(status().isUnauthorized());
        var empty = view(sp);
        assertThat(empty.get("stations")).isEmpty();
        assertThat(empty.get("cases")).isEmpty();
    }

    @Test
    void onlyTheNearestHundredCasesAreListedAndTheCountsStayWhole() throws Exception {
        db.sql("""
                insert into fir (station_id, fir_year, fir_no, gd_entry_no, registered_at, information_received_at, contents_original, contents_language, action_taken, io_id)
                select ?, 2026, 1000 + g, 'GD-1', now() - interval '40 days', now() - interval '40 days 2 hours', 'Fictional complaint', 'en', 'investigate', ? from generate_series(1, ?) g""")
                .params(one, io, DistrictController.LIMIT + 2).update();
        db.sql("""
                insert into notice (fir_id, kind, addressee, items_requested, body, status, issued_at, reply_due_on, signed_by)
                select id, 'BNSS_94', 'Fictional', array['x'], 'Fictional letter', 'sent', now() - interval '30 days', ?, ? from fir""").params(today.plusDays(1), io).update();
        var body = view(sp);
        assertThat(body.get("truncated").asBoolean()).isTrue();
        assertThat(body.get("cases")).hasSize(DistrictController.LIMIT);
        assertThat(station(body, "Fictional A PS").get("due_7").asInt()).isEqualTo(DistrictController.LIMIT + 2);
    }
}
