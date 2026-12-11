package in.caseassistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.OffsetDateTime;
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

/** The money hold tracker (plan section 10, screen 3): the online-fraud cases of exactly the user's case teams. Fictional data only. */
@SpringBootTest
@AutoConfigureMockMvc
class MoneyHoldApiTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcClient db;
    @Autowired JwtEncoder tokens;
    @Autowired ObjectMapper json;
    int no = 0;
    UUID north, south, io, otherIo, sho, desk, farIo, fraud;
    final LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));

    UUID station(String district) {
        return db.sql("insert into police_station (state_code, district_id, name) values ('IN',district_id_of('IN',?),?) returning id").params(district, "Fictional " + district + " PS").query(UUID.class).single();
    }

    UUID user(UUID station, String role) {
        return db.sql("insert into app_user (station_id, full_name, rank, role) values (?,?,'X',?) returning id").params(station, "Fictional " + role, role).query(UUID.class).single();
    }

    UUID fir(UUID station, UUID io) {
        return db.sql("""
                insert into fir (station_id, fir_year, fir_no, gd_entry_no, registered_at, information_received_at, contents_original, contents_language, action_taken, io_id)
                values (?,2026,?,'GD-1',now() - interval '5 days',now() - interval '5 days 2 hours','Fictional complaint of an online fraud','en','investigate',?) returning id""")
                .params(station, ++no, io).query(UUID.class).single();
    }

    /** The signed complaint of the given kind the FIR was registered from (same station, text and time, as V30 asks). */
    UUID complaint(UUID fir, String kind) {
        return db.sql("""
                insert into complaint (station_id, received_at, mode, informant_name, kind, text_original, text_language, recorded_by, signed_at, signed_recorded_by,
                  outcome, fir_id, outcome_at, outcome_by)
                select station_id, information_received_at, 'written', 'Fictional Informant', ?, contents_original, 'en', io_id, information_received_at, io_id,
                  'fir', id, registered_at, io_id from fir where id = ? returning id""").params(kind, fir).query(UUID.class).single();
    }

    UUID freezeNotice(UUID fir, UUID officer, String status) {
        return db.sql("""
                insert into notice (fir_id, kind, addressee, items_requested, body, status, signed_by, issued_at, reply_due_on)
                values (?, 'BNSS_106', 'Nodal Officer, Fictional Bank', array['FICT 0000 4471', 'FICT00005588'], 'Debit-freeze the accounts listed.', ?, ?,
                  now() - interval '3 days', ist_date(now()) - 1) returning id""").params(fir, status, officer).query(UUID.class).single();
    }

    JsonNode tracker(UUID user) throws Exception {
        return json.readTree(mvc.perform(get("/api/money-holds").header("Authorization", TestAuth.bearer(tokens, user)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    static List<Integer> firNos(JsonNode rows) {
        var out = new ArrayList<Integer>();
        rows.forEach(r -> out.add(r.get("fir_no").asInt()));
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
        fraud = fir(north, io);                                  // FIR 1: from an online-fraud complaint, reported on 1930
        UUID c = complaint(fraud, "cyber_financial_fraud");
        db.sql("insert into complaint_step (complaint_id, step_id, done_at, done_by, note) select ?, 'report_1930', received_at + interval '40 minutes', ?, 'Ack 31415 (fictional)' from complaint where id = ?")
                .params(c, io, c).update();
        db.sql("insert into money_transfer (fir_id, from_account, to_account, amount_paise, transferred_on, recorded_by) values (?, 'FICTVICTIM01', 'FICT 0000 4471', 980000, ?, ?)")
                .params(fraud, today.minusDays(5), io).update();
        db.sql("insert into money_hold (fir_id, account, amount_paise, held_on, recorded_by) values (?, 'fict00004471', 620000, ?, ?), (?, 'OTHER0001', 10000, ?, ?)")
                .params(fraud, today.minusDays(2), io, fraud, today.minusDays(2), io).update();
        UUID n = freezeNotice(fraud, io, "reply_incomplete");
        db.sql("insert into notice_reply (notice_id, received_at, channel) values (?, now() - interval '1 day', 'email')").param(n).update();
        db.sql("insert into freeze_step (notice_id, kind, on_date, reference, recorded_by) values (?, 'reported', ist_date(now()) - 2, 'Fictional JMFC Court', ?)").params(n, io).update();
        freezeNotice(fraud, io, "draft");                         // a draft was never sent: not a freeze
        fir(north, io);                                          // FIR 2: a theft, nothing about money: not on the tracker
        UUID other = fir(north, otherIo);                        // FIR 3: no complaint, only a freeze notice sent
        freezeNotice(other, otherIo, "sent");
        complaint(fir(north, io), "cyber_financial_fraud");      // FIR 4: from an online-fraud complaint, 1930 not yet recorded
        UUID far = fir(south, farIo);                            // FIR 5: another station
        db.sql("insert into money_hold (fir_id, account, amount_paise, held_on, recorded_by) values (?, 'FICTFAR01', 5000, ?, ?)").params(far, today, farIo).update();
    }

    @Test
    void aReleasedHoldNoLongerCountsAsHeldOnTheCaseOrOnItsFreeze() throws Exception {
        db.sql("insert into money_hold_release (fir_id, hold_id, released_on, reason, recorded_by) select fir_id, id, ?, 'Fictional bank unfroze', ? from money_hold where account = 'fict00004471'")
                .params(today, io).update();
        var one = tracker(io).get(0);
        assertThat(one.get("held_paise").asLong()).isEqualTo(10000);                // only the other account's hold is still held
        assertThat(one.get("freezes").get(0).get("held_paise").asLong()).isZero();
    }

    @Test
    void theTrackerShowsThe1930ReportTheMoneyAndEachFreezeOfTheUsersOnlineFraudCases() throws Exception {
        var rows = tracker(io);
        assertThat(firNos(rows)).containsExactly(1, 4);          // the theft and the other IO's case are not here
        var one = rows.get(0);
        assertThat(one.get("station").asText()).isEqualTo("Fictional North PS");
        assertThat(one.get("protected").asBoolean()).isFalse();
        assertThat(one.get("report_1930_asked").asBoolean()).isTrue();
        assertThat(one.get("report_1930_note").asText()).isEqualTo("Ack 31415 (fictional)");
        var received = OffsetDateTime.parse(one.get("complaint_received_at").asText());
        assertThat(OffsetDateTime.parse(one.get("report_1930_due_at").asText())).isEqualTo(received.plusMinutes(60));   // the pack's golden hour
        assertThat(OffsetDateTime.parse(one.get("report_1930_at").asText())).isEqualTo(received.plusMinutes(40));
        assertThat(one.get("transferred_paise").asLong()).isEqualTo(980000);
        assertThat(one.get("held_paise").asLong()).isEqualTo(630000);
        var freezes = one.get("freezes");
        assertThat(freezes).hasSize(1);                          // the draft is left out
        var f = freezes.get(0);
        assertThat(f.get("addressee").asText()).isEqualTo("Nodal Officer, Fictional Bank");
        assertThat(f.get("accounts").asInt()).isEqualTo(2);
        assertThat(f.get("status").asText()).isEqualTo("reply_incomplete");
        assertThat(f.get("last_reply_at").isNull()).isFalse();
        assertThat(f.get("reply_due_on").asText()).isEqualTo(today.minusDays(1).toString());
        assertThat(f.get("reported_on").asText()).isEqualTo(today.minusDays(2).toString());
        assertThat(f.get("released_on").isNull()).isTrue();
        assertThat(f.get("held_paise").asLong()).isEqualTo(620000);   // only the hold on an account the notice names
        assertThat(rows.toString()).doesNotContain("FICT 0000 4471").doesNotContain("FICTVICTIM01").doesNotContain("Fictional Informant")
                .doesNotContain("complaint_kind");               // no account number and no name
        var four = rows.get(1);
        assertThat(four.get("report_1930_asked").asBoolean()).isTrue();
        assertThat(four.get("report_1930_at").isNull()).isTrue();
        assertThat(four.get("freezes")).isEmpty();
        assertThat(four.get("held_paise").asLong()).isZero();
    }

    @Test
    void eachAccountSeesOnlyItsCaseTeamsAndTheFrontDeskNone() throws Exception {
        var other = tracker(otherIo);
        assertThat(firNos(other)).containsExactly(3);
        assertThat(other.get(0).get("report_1930_asked").asBoolean()).isFalse();   // no complaint: the 1930 step was not asked here
        assertThat(other.get(0).get("report_1930_due_at").isNull()).isTrue();
        assertThat(other.get(0).get("freezes").get(0).get("status").asText()).isEqualTo("sent");
        assertThat(other.get(0).get("freezes").get(0).get("reported_on").isNull()).isTrue();
        assertThat(firNos(tracker(sho))).containsExactly(1, 3, 4);                  // every case of the station
        assertThat(firNos(tracker(farIo))).containsExactly(5);
        assertThat(tracker(desk)).isEmpty();                                         // the front desk is on no case team
    }

    @Test
    void aPersonMaskedByHandKeepsTheNoteBackToo() throws Exception {   // weekly review 5 Dec 2026: only a protected case did
        db.sql("insert into person (fir_id, role, label, full_name, identity_masked) values (?, 'witness', 'W1', 'Fictional Witness', true)").param(fraud).update();
        var one = tracker(io).get(0);
        assertThat(one.get("protected").asBoolean()).isFalse();
        assertThat(one.get("report_1930_note").isNull()).isTrue();
        assertThat(one.get("report_1930_at").isNull()).isFalse();
    }

    @Test
    void aProtectedCaseKeepsItsNoteBackAndAConcludedOrCancelledOneIsLeftOut() throws Exception {
        db.sql("insert into fir_section (fir_id, act, section) values (?, 'BNS', '64(1)')").param(fraud).update();
        var one = tracker(io).get(0);
        assertThat(one.get("protected").asBoolean()).isTrue();
        assertThat(one.get("report_1930_note").isNull()).isTrue();                  // free text written by hand
        assertThat(one.get("report_1930_at").isNull()).isFalse();                   // the time is still shown
        UUID three = db.sql("select id from fir where fir_no = 3").query(UUID.class).single();
        db.sql("update notice set status = 'cancelled' where fir_id = ?").param(three).update();
        assertThat(tracker(otherIo)).isEmpty();                                     // a cancelled notice is not a freeze
        db.sql("update fir set concluded = true where id = ?").param(fraud).update();
        assertThat(firNos(tracker(io))).containsExactly(4);
    }
}
