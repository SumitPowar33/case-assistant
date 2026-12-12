package in.caseassistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Forensic and medical requests (V44, design board 16): who sees and writes what, the steps, the reminder mark. Fictional data only. */
@SpringBootTest
@AutoConfigureMockMvc
class ExpertRequestApiTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcClient db;
    @Autowired org.springframework.security.oauth2.jwt.JwtEncoder tokens;
    UUID station, otherStation, fir, otherFir;
    String io, otherIo, malkhana, farMalkhana, desk, sho;

    UUID user(UUID st, String role) {
        return db.sql("insert into app_user (station_id, full_name, rank, role) values (?,?,'SI',?) returning id").params(st, "Fictional " + role, role).query(UUID.class).single();
    }

    UUID fir(UUID st, int no, UUID ioId) {
        return db.sql("""
                insert into fir (station_id, fir_year, fir_no, gd_entry_no, registered_at, information_received_at, contents_original, contents_language, action_taken, io_id)
                values (?,2026,?,'GD-1','2026-10-01T10:00Z','2026-10-01T09:00Z','Fictional complaint','en','investigate',?) returning id""").params(st, no, ioId).query(UUID.class).single();
    }

    UUID item(UUID firId, String label, String kind) {
        return db.sql("""
                insert into evidence_item (fir_id, label, description, kind, seized_at, seizure_memo, sha256)
                values (?,?,'Fictional item',?,'2026-10-02T10:00Z','SM-1',?) returning id""").params(firId, label, kind, "electronic".equals(kind) ? "a".repeat(64) : null).query(UUID.class).single();
    }

    @BeforeEach
    void setUp() {
        db.sql("truncate fir, police_station, state_pack, app_user cascade").update();
        db.sql("insert into state_pack (code, name, version, languages) values ('IN','National','1',array['en'])").update();
        station = db.sql("insert into police_station (state_code, district_id, name) values ('IN',district_id_of('IN','North'),'Fictional North PS') returning id").query(UUID.class).single();
        otherStation = db.sql("insert into police_station (state_code, district_id, name) values ('IN',district_id_of('IN','South'),'Fictional South PS') returning id").query(UUID.class).single();
        UUID ioId = user(station, "io"), otherIoId = user(otherStation, "io");
        io = TestAuth.bearer(tokens, ioId);
        otherIo = TestAuth.bearer(tokens, otherIoId);
        malkhana = TestAuth.bearer(tokens, user(station, "malkhana"));
        farMalkhana = TestAuth.bearer(tokens, user(otherStation, "malkhana"));
        desk = TestAuth.bearer(tokens, user(station, "front_desk"));
        sho = TestAuth.bearer(tokens, user(station, "sho"));
        fir = fir(station, 1, ioId);
        otherFir = fir(otherStation, 1, otherIoId);
    }

    String body(String kind, String date, UUID evidence) {
        return "{\"kind\":\"" + kind + "\",\"subject\":\"Phone extraction, fictional\",\"sentTo\":\"Fictional Lab\",\"date\":\"" + date + "\""
                + (evidence == null ? "" : ",\"evidenceId\":\"" + evidence + "\"") + "}";
    }

    String ago(int days) {
        return java.time.LocalDate.now(java.time.ZoneId.of("Asia/Kolkata")).minusDays(days).toString();
    }

    UUID send(String who, UUID firId, String kind, int daysAgo) throws Exception {
        String res = mvc.perform(post("/api/firs/" + firId + "/expert-requests").header("Authorization", who).contentType(MediaType.APPLICATION_JSON).content(body(kind, ago(daysAgo), null)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return UUID.fromString(res.replaceAll(".*\"id\":\"([^\"]+)\".*", "$1"));
    }

    ResultActions step(String who, UUID firId, UUID id, String status, String date, String note) throws Exception {
        String n = note == null ? "" : ",\"note\":\"" + note + "\"";
        return mvc.perform(post("/api/firs/" + firId + "/expert-requests/" + id + "/steps").header("Authorization", who).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"" + status + "\",\"date\":\"" + date + "\"" + n + "}"));
    }

    @Test
    void aProtectedCasesSubjectAndNotesAreLoggedWhenShownSinceTheyMayNameTheVictim() throws Exception {
        String logged = "select count(*) from protected_read where fir_id = ? and what = 'lab'";
        UUID r = send(io, fir, "medical", 3);
        mvc.perform(get("/api/expert-requests").header("Authorization", io)).andExpect(status().isOk());
        mvc.perform(get("/api/firs/" + fir + "/expert-requests/" + r + "/steps").header("Authorization", io)).andExpect(status().isOk());
        assertThat(db.sql(logged).param(fir).query(Long.class).single()).isZero();   // an ordinary case: nothing to log
        db.sql("update fir set sexual_offence = true where id = ?").param(fir).update();
        mvc.perform(get("/api/expert-requests").header("Authorization", desk)).andExpect(jsonPath("$.requests[0].withheld").value(true))
                .andExpect(jsonPath("$.requests[0].sent_to").isEmpty());   // weekly review 12 Dec: the lab or hospital may name the victim too
        assertThat(db.sql(logged).param(fir).query(Long.class).single()).isZero();   // nothing was shown
        mvc.perform(get("/api/expert-requests").header("Authorization", io)).andExpect(jsonPath("$.requests[0].subject").value("Phone extraction, fictional"));
        assertThat(db.sql(logged).param(fir).query(Long.class).single()).isEqualTo(1);
        // a reader of the steps alone is logged once a step carries a note; bare steps name nobody
        String steps = "/api/firs/" + fir + "/expert-requests/" + r + "/steps";
        mvc.perform(get(steps).header("Authorization", sho)).andExpect(status().isOk());
        assertThat(db.sql(logged).param(fir).query(Long.class).single()).isEqualTo(1);
        step(io, fir, r, "at_lab", ago(1), "Fictional note naming a person").andExpect(status().isCreated());
        mvc.perform(get(steps).header("Authorization", sho)).andExpect(status().isOk());
        assertThat(db.sql(logged).param(fir).query(Long.class).single()).isEqualTo(2);
    }

    @Test
    void aRequestStartsAsSentAndFollowsItsNewestStep() throws Exception {
        UUID r = send(io, fir, "forensic", 5);
        mvc.perform(get("/api/expert-requests").header("Authorization", io)).andExpect(status().isOk())
                .andExpect(jsonPath("$.requests[0].status").value("sent")).andExpect(jsonPath("$.requests[0].days_waiting").value(5))
                .andExpect(jsonPath("$.requests[0].reminder_due").value(false)).andExpect(jsonPath("$.counts.open").value(1));
        step(io, fir, r, "sample_sent", ago(4), "   ").andExpect(status().isCreated());   // a blank note is no note
        step(io, fir, r, "at_lab", ago(3), "Queue 14").andExpect(status().isCreated());
        mvc.perform(get("/api/expert-requests").header("Authorization", io)).andExpect(jsonPath("$.requests[0].status").value("at_lab"))
                .andExpect(jsonPath("$.requests[0].note").value("Queue 14"));
        step(io, fir, r, "report_received", ago(0), null).andExpect(status().isCreated());
        mvc.perform(get("/api/expert-requests").header("Authorization", io)).andExpect(jsonPath("$.requests[0].status").value("report_received"))
                .andExpect(jsonPath("$.requests[0].days_waiting").isEmpty()).andExpect(jsonPath("$.counts.open").value(0)).andExpect(jsonPath("$.counts.report_received").value(1));
        mvc.perform(get("/api/firs/" + fir + "/expert-requests/" + r + "/steps").header("Authorization", io)).andExpect(jsonPath("$.length()").value(4));
        step(io, fir, r, "at_lab", ago(0), null).andExpect(status().isConflict());   // nothing after the report
    }

    @Test
    void stepsSentAtOnceLeaveNothingAfterTheReport() throws Exception {   // breaker 5 Dec 2026: the check and the insert were apart
        for (int round = 0; round < 5; round++) {
            UUID r = send(io, fir, "forensic", 5);
            var pool = java.util.concurrent.Executors.newFixedThreadPool(6);
            try {
                var start = new java.util.concurrent.CountDownLatch(1);
                var sent = java.util.stream.IntStream.range(0, 6).mapToObj(i -> pool.submit(() -> {
                    start.await();
                    return step(io, fir, r, i == 0 ? "report_received" : "at_lab", ago(1), null).andReturn().getResponse().getStatus();
                })).toList();
                start.countDown();
                for (var s : sent) assertThat(s.get(30, java.util.concurrent.TimeUnit.SECONDS)).isIn(201, 409);
            } finally {
                pool.shutdown();
            }
            // the report is the newest step, so the list (newest step) and the readiness check (any report) agree
            assertThat(db.sql("select status from expert_request_step where request_id = ? order by recorded_at desc, id desc limit 1")
                    .param(r).query(String.class).single()).isEqualTo("report_received");
        }
    }

    @Test
    void aRequestWithNoReplyAfterThirtyDaysIsMarkedAndAReminderStepKeepsTheStatus() throws Exception {
        UUID late = send(io, fir, "medical", 31), fresh = send(io, fir, "medical", 29);
        mvc.perform(get("/api/expert-requests").header("Authorization", io)).andExpect(jsonPath("$.counts.reminder_due").value(1))
                .andExpect(jsonPath("$.requests[?(@.id=='" + late + "')].reminder_due").value(true))
                .andExpect(jsonPath("$.requests[?(@.id=='" + fresh + "')].reminder_due").value(false));
        step(io, fir, late, "reminder_sent", ago(0), "Reminder sent to the hospital").andExpect(status().isCreated());
        mvc.perform(get("/api/expert-requests").header("Authorization", io)).andExpect(jsonPath("$.requests[?(@.id=='" + late + "')].status").value("sent"));
    }

    @Test
    void aReminderSentStopsTheMarkUntilTheDaysHavePassedAgainFromIt() throws Exception {   // session 165: the mark stayed after a reminder
        UUID twice = send(io, fir, "forensic", 70), once = send(io, fir, "forensic", 40), sameDay = send(io, fir, "medical", 30);
        step(io, fir, sameDay, "reminder_sent", ago(30), "Asked on the day it went").andExpect(status().isCreated());
        step(io, fir, twice, "reminder_sent", ago(35), null).andExpect(status().isCreated());
        step(io, fir, twice, "reminder_sent", ago(30), "Second reminder").andExpect(status().isCreated());
        step(io, fir, once, "reminder_sent", ago(29), null).andExpect(status().isCreated());
        mvc.perform(get("/api/expert-requests").header("Authorization", io))
                .andExpect(jsonPath("$.requests[?(@.id=='" + twice + "')].reminder_due").value(true))    // 30 days from the newest reminder
                .andExpect(jsonPath("$.requests[?(@.id=='" + twice + "')].reminded_on").value(ago(30)))
                .andExpect(jsonPath("$.requests[?(@.id=='" + twice + "')].days_waiting").value(70))     // still counted from the request
                .andExpect(jsonPath("$.requests[?(@.id=='" + once + "')].reminder_due").value(false))
                .andExpect(jsonPath("$.requests[?(@.id=='" + once + "')].reminded_on").value(ago(29)))
                .andExpect(jsonPath("$.requests[?(@.id=='" + sameDay + "')].reminder_due").value(true))
                .andExpect(jsonPath("$.counts.reminder_due").value(2));
    }

    @Test
    void twoClicksAtOnceOnReminderSentRecordOneReminderForTheDay() throws Exception {   // breaker 6 Dec 2026: the steps are kept as written
        UUID r = send(io, fir, "forensic", 40);
        var pool = java.util.concurrent.Executors.newFixedThreadPool(4);
        try {
            var start = new java.util.concurrent.CountDownLatch(1);
            var sent = java.util.stream.IntStream.range(0, 4).mapToObj(i -> pool.submit(() -> {
                start.await();
                return step(io, fir, r, "reminder_sent", ago(0), "Reminder letter").andReturn().getResponse().getStatus();
            })).toList();
            start.countDown();
            for (var s : sent) assertThat(s.get(30, java.util.concurrent.TimeUnit.SECONDS)).isIn(201, 409);
        } finally {
            pool.shutdown();
        }
        assertThat(db.sql("select count(*) from expert_request_step where request_id = ? and status = 'reminder_sent'").param(r).query(Long.class).single()).isEqualTo(1);
        step(io, fir, r, "reminder_sent", ago(1), "An earlier reminder written late").andExpect(status().isCreated());   // another day may still be written
    }

    @Test
    void aHandOverIsReadByItsDayInIndiaNotInUtc() throws Exception {   // breaker 6 Dec 2026 (held): 00:30 India time is the day before in UTC
        UUID early = item(fir, "1/E-11", "electronic"), late = item(fir, "1/E-12", "electronic");
        UUID onTheDay = sendWith(early, "forensic", 5), dayBefore = sendWith(late, "forensic", 5);
        db.sql("""
                insert into custody_event (item_id, at, handed_by, received_by, location, purpose, seal_intact, place)
                values (?, (?::date + time '00:30') at time zone 'Asia/Kolkata', 'Fictional A', 'Fictional B', 'Fictional lab', 'Fictional', true, 'lab'),
                       (?, (?::date - 1 + time '23:30') at time zone 'Asia/Kolkata', 'Fictional A', 'Fictional B', 'Fictional lab', 'Fictional', true, 'lab')""")
                .params(early, ago(5), late, ago(5)).update();
        for (UUID r : List.of(onTheDay, dayBefore)) step(io, fir, r, "sample_sent", ago(5), null).andExpect(status().isCreated());
        mvc.perform(get("/api/expert-requests").header("Authorization", io))
                .andExpect(jsonPath("$.requests[?(@.id=='" + onTheDay + "')].sample_not_logged").value(false))
                .andExpect(jsonPath("$.requests[?(@.id=='" + dayBefore + "')].sample_not_logged").value(true));
    }

    UUID sendWith(UUID evidence, String kind, int daysAgo) throws Exception {
        String res = mvc.perform(post("/api/firs/" + fir + "/expert-requests").header("Authorization", io).contentType(MediaType.APPLICATION_JSON).content(body(kind, ago(daysAgo), evidence)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return UUID.fromString(res.replaceAll(".*\"id\":\"([^\"]+)\".*", "$1"));
    }

    void handOver(UUID item, String place, int daysAgo) {
        db.sql("""
                insert into custody_event (item_id, at, handed_by, received_by, location, purpose, seal_intact, place)
                values (?, (?::date + time '12:00') at time zone 'Asia/Kolkata', 'Fictional A', 'Fictional B', 'Fictional shelf', 'Fictional', true, ?)""")
                .params(item, ago(daysAgo), place).update();
    }

    @Test
    void aSampleSaidToHaveGoneIsMarkedUntilThePropertyRegisterShowsItHandedToALab() throws Exception {   // item 13h: sample custody tied to the register
        UUID phone = item(fir, "1/E-01", "electronic"), cloth = item(fir, "1/P-01", "physical"), knife = item(fir, "1/P-02", "physical"), blood = item(fir, "1/P-03", "physical");
        UUID logged = sendWith(phone, "forensic", 10), unlogged = sendWith(cloth, "forensic", 10), waiting = sendWith(knife, "forensic", 10),
                early = sendWith(blood, "medical", 10), none = send(io, fir, "medical", 10);
        handOver(phone, "malkhana", 9);
        handOver(phone, "lab", 8);
        handOver(cloth, "malkhana", 9);
        handOver(blood, "lab", 12);      // a trip before the request was sent is not this sample's
        handOver(blood, "malkhana", 11);
        for (UUID r : List.of(logged, unlogged, early)) step(io, fir, r, "sample_sent", ago(8), null).andExpect(status().isCreated());
        step(io, fir, none, "at_lab", ago(8), null).andExpect(status().isCreated());
        mvc.perform(get("/api/expert-requests").header("Authorization", io))
                .andExpect(jsonPath("$.requests[?(@.id=='" + logged + "')].sample_not_logged").value(false))
                .andExpect(jsonPath("$.requests[?(@.id=='" + logged + "')].item_status").value("out"))
                .andExpect(jsonPath("$.requests[?(@.id=='" + logged + "')].evidence_label").value("1/E-01"))
                .andExpect(jsonPath("$.requests[?(@.id=='" + unlogged + "')].sample_not_logged").value(true))
                .andExpect(jsonPath("$.requests[?(@.id=='" + unlogged + "')].item_status").value("in_malkhana"))
                .andExpect(jsonPath("$.requests[?(@.id=='" + waiting + "')].sample_not_logged").value(false))    // only the letter has gone so far
                .andExpect(jsonPath("$.requests[?(@.id=='" + waiting + "')].item_status").value("not_logged"))
                .andExpect(jsonPath("$.requests[?(@.id=='" + early + "')].sample_not_logged").value(true))
                .andExpect(jsonPath("$.requests[?(@.id=='" + none + "')].sample_not_logged").value(false))      // no item named: nothing to tie
                .andExpect(jsonPath("$.requests[?(@.id=='" + none + "')].item_status").value(org.hamcrest.Matchers.contains(org.hamcrest.Matchers.nullValue())))
                .andExpect(jsonPath("$.counts.sample_not_logged").value(2));
        // the report in, the hand-over to the lab still not written: still marked; once written (late), it is not
        step(io, fir, unlogged, "report_received", ago(1), null).andExpect(status().isCreated());
        mvc.perform(get("/api/expert-requests").header("Authorization", io)).andExpect(jsonPath("$.requests[?(@.id=='" + unlogged + "')].sample_not_logged").value(true));
        handOver(cloth, "lab", 8);
        handOver(cloth, "malkhana", 1);
        mvc.perform(get("/api/expert-requests").header("Authorization", io))
                .andExpect(jsonPath("$.requests[?(@.id=='" + unlogged + "')].sample_not_logged").value(false))
                .andExpect(jsonPath("$.requests[?(@.id=='" + unlogged + "')].item_status").value("in_malkhana"));
        // a hospital is not a lab on the register: a medical sample handed "elsewhere" counts
        handOver(blood, "other", 7);
        mvc.perform(get("/api/expert-requests").header("Authorization", io))
                .andExpect(jsonPath("$.requests[?(@.id=='" + early + "')].sample_not_logged").value(false))
                .andExpect(jsonPath("$.counts.sample_not_logged").value(0));
        // the station's readers outside the case team see the same codes and no hand-over words
        mvc.perform(get("/api/expert-requests").header("Authorization", desk)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Fictional shelf"))));
    }

    ResultActions policy(String who, int days) throws Exception {
        return mvc.perform(post("/api/policy-settings").header("Authorization", who).contentType(MediaType.APPLICATION_JSON).content(
                "{\"level\":\"station\",\"stateCode\":\"IN\",\"stationId\":\"" + station + "\",\"key\":\"expert_reminder_days\",\"value\":" + days
                        + ",\"reason\":\"Fictional station order 12\"}"));
    }

    @Test
    void aStationMayAskForTheReminderEarlierButNotLaterAndEachRequestFollowsItsOwnStation() throws Exception {
        UUID thirty = send(io, fir, "forensic", 30), ten = send(io, fir, "forensic", 10), nine = send(io, fir, "medical", 9);
        UUID far = send(otherIo, otherFir, "forensic", 10);
        mvc.perform(get("/api/expert-requests").header("Authorization", io))
                .andExpect(jsonPath("$.requests[?(@.id=='" + thirty + "')].reminder_due").value(true))      // the 30th day is the first day due
                .andExpect(jsonPath("$.requests[?(@.id=='" + ten + "')].reminder_due").value(false))
                .andExpect(jsonPath("$.requests[?(@.id=='" + ten + "')].reminder_days").value(30));
        policy(sho, 31).andExpect(status().isBadRequest());   // a unit may only choose fewer days than the national 30
        policy(io, 10).andExpect(status().isForbidden());
        policy(sho, 10).andExpect(status().is2xxSuccessful());
        mvc.perform(get("/api/expert-requests").header("Authorization", io)).andExpect(jsonPath("$.counts.reminder_due").value(2))
                .andExpect(jsonPath("$.requests[?(@.id=='" + ten + "')].reminder_due").value(true))
                .andExpect(jsonPath("$.requests[?(@.id=='" + nine + "')].reminder_due").value(false))
                .andExpect(jsonPath("$.requests[?(@.id=='" + ten + "')].reminder_days").value(10));
        mvc.perform(get("/api/expert-requests").header("Authorization", otherIo))   // another station keeps the national 30 days
                .andExpect(jsonPath("$.requests[?(@.id=='" + far + "')].reminder_due").value(false))
                .andExpect(jsonPath("$.requests[?(@.id=='" + far + "')].reminder_days").value(30));
    }

    @Test
    void refusalsAreFriendly400sAnd403sAnd404s() throws Exception {
        UUID e = item(otherFir, "F-01", "physical");
        String bad = "{\"kind\":\"x\",\"subject\":\"ok\",\"sentTo\":\"ok\",\"date\":\"" + ago(1) + "\"}";
        mvc.perform(post("/api/firs/" + fir + "/expert-requests").header("Authorization", io).contentType(MediaType.APPLICATION_JSON).content(bad)).andExpect(status().isBadRequest());
        for (String date : new String[] {java.time.LocalDate.now().plusDays(3).toString(), "yesterday"})
            mvc.perform(post("/api/firs/" + fir + "/expert-requests").header("Authorization", io).contentType(MediaType.APPLICATION_JSON).content(body("forensic", date, null))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/firs/" + fir + "/expert-requests").header("Authorization", io).contentType(MediaType.APPLICATION_JSON).content(body("forensic", ago(1), e))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/firs/" + fir + "/expert-requests").header("Authorization", io).contentType(MediaType.APPLICATION_JSON).content(body("forensic", ago(1), null).replace("}", ",\"evidenceId\":\"nope\"}")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/firs/" + fir + "/expert-requests").header("Authorization", io).contentType(MediaType.APPLICATION_JSON).content(body("forensic", ago(1), null).replace("}", ",\"evidenceId\":\" \"}")))
                .andExpect(status().isCreated());   // blank id means none
        UUID r = send(io, fir, "forensic", 4);
        step(io, fir, r, "at_lab", ago(9), null).andExpect(status().isBadRequest());   // before it was sent
        step(io, fir, r, "at_lab", ago(-2), null).andExpect(status().isBadRequest());   // in the future
        step(io, fir, r, "sent", ago(1), null).andExpect(status().isBadRequest());   // "sent" is only the first step
        step(io, fir, UUID.randomUUID(), "at_lab", ago(1), null).andExpect(status().isNotFound());
        step(io, otherFir, r, "at_lab", ago(1), null).andExpect(status().isForbidden());
    }

    @Test
    void aLabOfOnlyInvisibleSpacesIsNoLab() throws Exception {   // builder 7 Dec 2026: every @NotBlank refuses it, not only the ordinary space
        for (String blanks : new String[] {"\\u00a0\\u00a0", "\\u3000\\u3000", "\\u200b\\u200b\\u200b", "\\u2003 \\u00ad", "\\ufeff\\u2060"})
            mvc.perform(post("/api/firs/" + fir + "/expert-requests").header("Authorization", io).contentType(MediaType.APPLICATION_JSON)
                    .content(body("forensic", ago(1), null).replace("Fictional Lab", blanks))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/firs/" + fir + "/expert-requests").header("Authorization", io).contentType(MediaType.APPLICATION_JSON)
                .content(body("forensic", ago(1), null).replace("Fictional Lab", "Fictional\\u00a0Lab"))).andExpect(status().isCreated());   // a no-break space inside a name is fine
    }

    @Test
    void onlyTheCaseTeamWritesAndStationReadersSeeOnlyTheirStation() throws Exception {
        UUID r = send(io, fir, "forensic", 2);
        mvc.perform(post("/api/firs/" + fir + "/expert-requests").header("Authorization", otherIo).contentType(MediaType.APPLICATION_JSON).content(body("forensic", ago(1), null))).andExpect(status().isForbidden());
        step(desk, fir, r, "at_lab", ago(1), null).andExpect(status().isForbidden());   // reads the station, is not on the case team
        step(sho, fir, r, "at_lab", ago(1), null).andExpect(status().isCreated());   // the SHO is on the case team
        mvc.perform(get("/api/firs/" + fir + "/expert-requests/" + r + "/steps").header("Authorization", otherIo)).andExpect(status().isNotFound());
        send(otherIo, otherFir, "medical", 1);
        for (String who : new String[] {io, sho, desk})
            mvc.perform(get("/api/expert-requests").header("Authorization", who)).andExpect(jsonPath("$.requests.length()").value(1)).andExpect(jsonPath("$.requests[0].station").value("Fictional North PS"));
        mvc.perform(get("/api/expert-requests").header("Authorization", otherIo)).andExpect(jsonPath("$.requests.length()").value(1)).andExpect(jsonPath("$.requests[0].station").value("Fictional South PS"));
        mvc.perform(get("/api/expert-requests").header("Authorization", TestAuth.bearer(tokens, user(station, "io")))).andExpect(jsonPath("$.requests.length()").value(0));
        mvc.perform(get("/api/expert-requests")).andExpect(status().isUnauthorized());
    }

    @Test
    void theSubjectAndNoteOfAProtectedCaseAreWithheldFromStationReadersOutsideTheTeam() throws Exception {
        // weekly review 7 Nov: a medical request's subject ("examination of <the victim>") was shown to the front desk on a BNS 64 case
        db.sql("insert into fir_section (fir_id, act, section) values (?, 'BNS', '64(1)')").param(fir).update();
        UUID r = send(io, fir, "medical", 2);
        step(io, fir, r, "at_lab", ago(1), "Fictional note naming someone").andExpect(status().isCreated());
        mvc.perform(get("/api/expert-requests").header("Authorization", desk)).andExpect(jsonPath("$.requests.length()").value(1))
                .andExpect(jsonPath("$.requests[0].subject").isEmpty()).andExpect(jsonPath("$.requests[0].note").isEmpty())
                .andExpect(jsonPath("$.requests[0].withheld").value(true)).andExpect(jsonPath("$.requests[0].status").value("at_lab"));
        for (String who : new String[] {io, sho})
            mvc.perform(get("/api/expert-requests").header("Authorization", who)).andExpect(jsonPath("$.requests[0].subject").value("Phone extraction, fictional"))
                    .andExpect(jsonPath("$.requests[0].note").value("Fictional note naming someone")).andExpect(jsonPath("$.requests[0].withheld").value(false));
        send(otherIo, otherFir, "medical", 1);
        mvc.perform(get("/api/expert-requests").header("Authorization", TestAuth.bearer(tokens, user(otherStation, "front_desk"))))
                .andExpect(jsonPath("$.requests[0].subject").value("Phone extraction, fictional")).andExpect(jsonPath("$.requests[0].withheld").value(false));
    }

    @Test
    void aPersonMaskedByHandWithholdsTheTypedWordsFromStationReadersOutsideTheTeamAsThePropertyRegisterDoes() throws Exception {
        // breaker 12 Dec 2026: the property register withheld them for a person masked by hand, this list did not
        db.sql("insert into person (fir_id, role, label, full_name, identity_masked) values (?, 'witness', 'W1', 'Fictional Witness', true)").param(fir).update();
        UUID r = send(io, fir, "medical", 2);
        step(io, fir, r, "at_lab", ago(1), "Fictional note naming someone").andExpect(status().isCreated());
        mvc.perform(get("/api/expert-requests").header("Authorization", desk)).andExpect(jsonPath("$.requests[0].withheld").value(true))
                .andExpect(jsonPath("$.requests[0].subject").isEmpty()).andExpect(jsonPath("$.requests[0].note").isEmpty())
                .andExpect(jsonPath("$.requests[0].sent_to").isEmpty()).andExpect(jsonPath("$.requests[0].status").value("at_lab"));
        mvc.perform(get("/api/expert-requests").header("Authorization", io)).andExpect(jsonPath("$.requests[0].withheld").value(false))
                .andExpect(jsonPath("$.requests[0].sent_to").value("Fictional Lab"));
        assertThat(db.sql("select count(*) from protected_read where fir_id = ?").param(fir).query(Long.class).single()).isZero();   // not a protected case
    }

    @Test
    void anEvidenceItemOfTheCaseCanBeNamed() throws Exception {
        UUID e = item(fir, "E-09", "electronic");
        mvc.perform(post("/api/firs/" + fir + "/expert-requests").header("Authorization", io).contentType(MediaType.APPLICATION_JSON).content(body("forensic", ago(1), e))).andExpect(status().isCreated());
        mvc.perform(get("/api/expert-requests").header("Authorization", io)).andExpect(jsonPath("$.requests[0].evidence_label").value("E-09"));
    }

    @Test
    void anItemCannotBeSentForExaminationBeforeItWasSeized() throws Exception {   // breaker 6 Dec 2026: the chain of custody would start at the lab
        UUID e = item(fir, "E-10", "electronic");   // seized 2 Oct 2026, 15:30 India time
        mvc.perform(post("/api/firs/" + fir + "/expert-requests").header("Authorization", io).contentType(MediaType.APPLICATION_JSON).content(body("forensic", "2026-10-01", e)))
                .andExpect(status().isBadRequest()).andExpect(status().reason("The request cannot be sent before the item was seized."));
        assertThat(db.sql("select count(*) from expert_request where evidence_item_id = ?").param(e).query(Long.class).single()).isZero();
        mvc.perform(post("/api/firs/" + fir + "/expert-requests").header("Authorization", io).contentType(MediaType.APPLICATION_JSON).content(body("forensic", "2026-10-02", e)))
                .andExpect(status().isCreated());   // the day of the seizure itself
    }
}
