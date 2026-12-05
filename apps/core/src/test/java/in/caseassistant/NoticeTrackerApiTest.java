package in.caseassistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

/** The notice reply tracker (plan section 10, screen 4): late notices of exactly the user's case teams, and the follow-up draft. Fictional data only. */
@SpringBootTest
@AutoConfigureMockMvc
class NoticeTrackerApiTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcClient db;
    @Autowired JwtEncoder tokens;
    @Autowired ObjectMapper json;
    int no = 0;
    UUID north, south, io, otherIo, sho, desk, farIo, one, two;
    UUID late94, partly, onTime, noDue, complete, draft, other, far;
    final LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));

    UUID station(String district) {
        return db.sql("insert into police_station (state_code, district_id, name) values ('IN',district_id_of('IN',?),?) returning id").params(district, "Fictional " + district + " PS").query(UUID.class).single();
    }

    UUID user(UUID station, String role) {
        return db.sql("insert into app_user (station_id, full_name, rank, role) values (?,?,'X',?) returning id").params(station, "Fictional " + role, role).query(UUID.class).single();
    }

    UUID fir(UUID station, UUID io) {
        return fir(station, io, "now() - interval '30 days'");
    }

    /** An FIR registered at the SQL time {@code at} (a CrPC notice needs one before 1 July 2024). */
    UUID fir(UUID station, UUID io, String at) {
        return db.sql("""
                insert into fir (station_id, fir_year, fir_no, gd_entry_no, registered_at, information_received_at, contents_original, contents_language, action_taken, io_id)
                values (?, extract(year from (%1$s) at time zone 'Asia/Kolkata'), ?, 'GD-1', %1$s, (%1$s) - interval '2 hours', 'Fictional complaint', 'en', 'investigate', ?) returning id"""
                .formatted(at)).params(station, ++no, io).query(UUID.class).single();
    }

    /** A notice sent {@code sentDaysAgo} days ago, its reply due {@code dueDaysAgo} days ago (null: no reply day). */
    UUID notice(UUID fir, UUID officer, String kind, String addressee, String status, int sentDaysAgo, Integer dueDaysAgo, String... items) {
        return db.sql("""
                insert into notice (fir_id, kind, addressee, items_requested, body, status, signed_by, issued_at, reply_due_on)
                values (?, ?, ?, ?, 'Fictional notice text.', ?, ?, now() - make_interval(days => ?), ist_date(now()) - ?::int) returning id""")
                .params(fir, kind, addressee, items, status, status.equals("draft") ? null : officer, status.equals("draft") ? null : sentDaysAgo,
                        dueDaysAgo).query(UUID.class).single();
    }

    JsonNode tracker(UUID user) throws Exception {
        return json.readTree(mvc.perform(get("/api/notice-replies").header("Authorization", TestAuth.bearer(tokens, user)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    static List<String> ids(JsonNode rows) {
        var out = new ArrayList<String>();
        rows.forEach(r -> out.add(r.get("notice_id").asText()));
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
        late94 = notice(one, io, "BNSS_94", "Nodal Officer, Fictional Bank", "sent", 20, 10, "Statement of account FICT00004471", "KYC of account FICT00004471");
        partly = notice(two, io, "BNSS_94", "nodal officer,  fictional bank ", "reply_incomplete", 9, 3, "CAF of 90000 00001", "Call records of 90000 00001");
        db.sql("insert into notice_reply (notice_id, received_at, channel, checks) values (?, now() - interval '1 day', 'email', '[{\"item\":\"CAF of 90000 00001\",\"present\":true}]')")
                .param(partly).update();
        onTime = notice(one, io, "BNSS_94", "Nodal Officer, Fictional Telecom", "sent", 2, -3, "CDR of 90000 00002");      // due in 3 days
        noDue = notice(one, io, "BNSS_179", "Fictional Witness", "sent", 5, null);                                          // not a request for documents
        complete = notice(two, io, "BNSS_94", "Nodal Officer, Fictional Telecom", "complete", 20, 10, "CDR of 90000 00003");
        draft = notice(two, io, "BNSS_94", "Nodal Officer, Fictional Telecom", "draft", 0, null, "CDR of 90000 00004");
        other = notice(fir(north, otherIo, "timestamptz '2024-03-01 10:00+05:30'"), otherIo, "CrPC_91", "Nodal Officer, Fictional Telecom", "sent", 15, 1, "CDR of 90000 00005");
        far = notice(fir(south, farIo), farIo, "BNSS_94", "Nodal Officer, Fictional Bank", "sent", 15, 1, "Statement");
    }

    @Test
    void theTrackerListsTheLateNoticesOfTheUsersCasesOldestFirstWithCountsAndNoItems() throws Exception {
        var rows = tracker(io);
        assertThat(ids(rows)).containsExactly(late94.toString(), partly.toString());   // on time, not BNSS 94, complete, draft: not here
        var a = rows.get(0);
        assertThat(a.get("fir_no").asInt()).isEqualTo(1);
        assertThat(a.get("fir_year").asInt()).isEqualTo(2026);
        assertThat(a.get("station").asText()).isEqualTo("Fictional North PS");
        assertThat(a.get("kind").asText()).isEqualTo("BNSS_94");
        assertThat(a.get("addressee").asText()).isEqualTo("Nodal Officer, Fictional Bank");
        assertThat(a.get("days_late").asInt()).isEqualTo(10);
        assertThat(a.get("reply_due_on").asText()).isEqualTo(today.minusDays(10).toString());
        assertThat(a.get("replies").asInt()).isZero();
        assertThat(a.get("items_asked").asInt()).isEqualTo(2);
        assertThat(a.get("items_missing").asInt()).isEqualTo(2);
        assertThat(a.get("follow_up_id").isNull()).isTrue();
        var b = rows.get(1);
        assertThat(b.get("status").asText()).isEqualTo("reply_incomplete");
        assertThat(b.get("days_late").asInt()).isEqualTo(3);
        assertThat(b.get("replies").asInt()).isEqualTo(1);
        assertThat(b.get("last_reply_at").isNull()).isFalse();
        assertThat(b.get("items_missing").asInt()).isEqualTo(1);
        assertThat(rows.toString()).doesNotContain("FICT00004471").doesNotContain("90000").doesNotContain("Fictional notice text");
    }

    @Test
    void eachAccountSeesOnlyItsCaseTeamsAndTheFrontDeskNone() throws Exception {
        assertThat(ids(tracker(otherIo))).containsExactly(other.toString());               // a CrPC 91 notice of an old case counts
        assertThat(ids(tracker(sho))).containsExactly(late94.toString(), partly.toString(), other.toString());
        assertThat(ids(tracker(farIo))).containsExactly(far.toString());
        assertThat(tracker(desk)).isEmpty();
        db.sql("update fir set concluded = true where id = ?").param(two).update();
        assertThat(ids(tracker(io))).containsExactly(late94.toString());                   // a concluded case is left out
    }

    @Test
    void oneClickDraftsAFollowUpWithTheMissingItemsOnlyOnce() throws Exception {
        var res = json.readTree(mvc.perform(post("/api/notice-replies/" + partly + "/follow-up").header("Authorization", TestAuth.bearer(tokens, io)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        assertThat(res.get("fir_id").asText()).isEqualTo(two.toString());
        var made = db.sql("select kind, addressee, items_requested, body, status, signed_by, issued_at, ai_request_id from notice where id = ?")
                .param(UUID.fromString(res.get("id").asText())).query().singleRow();
        assertThat(made.get("kind")).isEqualTo("follow_up");
        assertThat(made.get("status")).isEqualTo("draft");
        assertThat(made.get("signed_by")).isNull();                                        // the officer signs it on the Notices part
        assertThat(made.get("issued_at")).isNull();
        assertThat(made.get("ai_request_id")).isNull();                                    // written by the app, not the AI
        assertThat(made.get("addressee")).isEqualTo("nodal officer,  fictional bank ");
        assertThat((String[]) ((java.sql.Array) made.get("items_requested")).getArray()).containsExactly("Call records of 90000 00001");
        String body = (String) made.get("body");
        assertThat(body).contains("Reminder, FIR No. 2/2026, Fictional North PS").contains("section 94 of the Bharatiya Nagarik Suraksha Sanhita")
                .contains("does not include everything").contains("1. Call records of 90000 00001").doesNotContain("CAF");
        var row = tracker(io).get(1);
        assertThat(row.get("follow_up_id").asText()).isEqualTo(res.get("id").asText());    // the late notice now shows its follow-up
        assertThat(row.get("follow_up_status").asText()).isEqualTo("draft");
        mvc.perform(post("/api/notice-replies/" + partly + "/follow-up").header("Authorization", TestAuth.bearer(tokens, io)))
                .andExpect(status().isConflict());                                         // never a second one
        mvc.perform(post("/api/notice-replies/" + late94 + "/follow-up").header("Authorization", TestAuth.bearer(tokens, io)))
                .andExpect(status().isCreated());                                          // the other case's notice to the same bank is its own
        String none = db.sql("select body from notice where fir_id = ? and kind = 'follow_up'").param(one).query(String.class).single();
        assertThat(none).contains("No reply has been received").contains("1. Statement of account").contains("2. KYC of account");
    }

    @Test
    void clicksAtOnceOnTwoLateNoticesToOneAddresseeDraftOneFollowUp() throws Exception {   // weekly review 5 Dec 2026: each drafted its own
        UUID again = notice(one, io, "BNSS_94", "Nodal Officer, Fictional Bank", "sent", 18, 8, "Statement of account FICT00009999");
        var pool = java.util.concurrent.Executors.newFixedThreadPool(8);
        try {
            var start = new java.util.concurrent.CountDownLatch(1);
            var clicks = java.util.stream.IntStream.range(0, 8).mapToObj(i -> pool.submit(() -> {
                start.await();
                return mvc.perform(post("/api/notice-replies/" + (i % 2 == 0 ? late94 : again) + "/follow-up")
                        .header("Authorization", TestAuth.bearer(tokens, io))).andReturn().getResponse().getStatus();
            })).toList();
            start.countDown();
            var answers = new ArrayList<Integer>();
            for (var click : clicks) answers.add(click.get(30, java.util.concurrent.TimeUnit.SECONDS));
            assertThat(answers).containsOnlyOnce(201).containsOnly(201, 409);
        } finally {
            pool.shutdown();
        }
        assertThat(db.sql("select count(*) from notice where fir_id = ? and kind = 'follow_up'").param(one).query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void aSentFollowUpCountsAndAnEarlierOneDoesNot() throws Exception {
        UUID old = notice(one, io, "follow_up", "Nodal Officer, Fictional Bank", "sent", 25, 21);   // sent before the late notice
        assertThat(tracker(io).get(1).get("follow_up_id").isNull()).isTrue();
        assertThat(ids(tracker(io))).contains(old.toString());                             // a late follow-up is itself chased
        UUID later = notice(one, io, "follow_up", "NODAL OFFICER, FICTIONAL BANK", "sent", 5, -2);
        JsonNode row = null;
        for (var r : tracker(io)) if (r.get("notice_id").asText().equals(late94.toString())) row = r;
        assertThat(row.get("follow_up_id").asText()).isEqualTo(later.toString());
        assertThat(row.get("follow_up_status").asText()).isEqualTo("sent");
        assertThat(row.get("follow_up_sent_at").isNull()).isFalse();
        mvc.perform(post("/api/notice-replies/" + late94 + "/follow-up").header("Authorization", TestAuth.bearer(tokens, io)))
                .andExpect(status().isConflict());
        db.sql("update notice set status = 'cancelled' where id = ?").param(later).update();
        mvc.perform(post("/api/notice-replies/" + late94 + "/follow-up").header("Authorization", TestAuth.bearer(tokens, io)))
                .andExpect(status().isCreated());                                          // a cancelled follow-up is no follow-up
    }

    @Test
    void aFollowUpIsRefusedOutsideTheTeamAndForANoticeThatIsNotLate() throws Exception {
        for (UUID u : List.of(otherIo, desk, farIo))
            mvc.perform(post("/api/notice-replies/" + late94 + "/follow-up").header("Authorization", TestAuth.bearer(tokens, u)))
                    .andExpect(status().isForbidden());
        mvc.perform(post("/api/notice-replies/" + UUID.randomUUID() + "/follow-up").header("Authorization", TestAuth.bearer(tokens, io)))
                .andExpect(status().isForbidden());                                        // unknown looks the same as not yours
        for (UUID n : List.of(onTime, noDue, complete, draft))
            mvc.perform(post("/api/notice-replies/" + n + "/follow-up").header("Authorization", TestAuth.bearer(tokens, io)))
                    .andExpect(status().isConflict());
        mvc.perform(post("/api/notice-replies/" + late94 + "/follow-up")).andExpect(status().isUnauthorized());
        assertThat(db.sql("select count(*) from notice where kind = 'follow_up'").query(Long.class).single()).isZero();
    }

    @Test
    void theOldLawLetterNamesTheCodeOfCriminalProcedure() throws Exception {
        mvc.perform(post("/api/notice-replies/" + other + "/follow-up").header("Authorization", TestAuth.bearer(tokens, otherIo)))
                .andExpect(status().isCreated());
        String body = db.sql("select body from notice where kind = 'follow_up'").query(String.class).single();
        assertThat(body).contains("section 91 of the Code of Criminal Procedure, 1973").contains("No reply has been received");
        UUID f = db.sql("select fir_id from notice where id = ?").param(other).query(UUID.class).single();
        UUID empty = notice(f, otherIo, "follow_up", "Fictional Office", "sent", 6, 2);           // a follow-up with no items listed
        mvc.perform(post("/api/notice-replies/" + empty + "/follow-up").header("Authorization", TestAuth.bearer(tokens, otherIo)))
                .andExpect(status().isCreated());
        String plain = db.sql("select body from notice where kind = 'follow_up' and addressee = 'Fictional Office' and status = 'draft'").query(String.class).single();
        assertThat(plain).contains("This office's reminder dated").contains("Please send the reply without further delay").doesNotContain("1. ");
    }
}
