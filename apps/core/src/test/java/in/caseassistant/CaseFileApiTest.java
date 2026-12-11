package in.caseassistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.web.servlet.MockMvc;

/** The passages "Ask the case file" may answer from (board 19): one case, its team only, labels not names. Fictional data only. */
@SpringBootTest
@AutoConfigureMockMvc
class CaseFileApiTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcClient db;
    @Autowired ObjectMapper json;
    @Autowired JwtEncoder tokens;
    UUID station, fir, other, ioId;
    String io, outsider, desk;

    UUID user(UUID st, String role) {
        return db.sql("insert into app_user (station_id, full_name, rank, role) values (?,?,'SI',?) returning id").params(st, "Fictional " + role, role).query(UUID.class).single();
    }

    UUID fir(int no, String text) {
        return db.sql("""
                insert into fir (station_id, fir_year, fir_no, gd_entry_no, registered_at, information_received_at, contents_original, contents_language, action_taken, io_id)
                values (?,2026,?,'GD-1',now() - interval '2 days',now() - interval '2 days 1 hour',?,'en','investigate',?) returning id""")
                .params(station, no, text, ioId).query(UUID.class).single();
    }

    @BeforeEach
    void setUp() {
        db.sql("truncate fir, police_station, state_pack, app_user cascade").update();
        db.sql("insert into state_pack (code, name, version, languages) values ('IN','National','1',array['en'])").update();
        station = db.sql("insert into police_station (state_code, district_id, name) values ('IN',district_id_of('IN','North'),'Fictional North PS') returning id").query(UUID.class).single();
        UUID far = db.sql("insert into police_station (state_code, district_id, name) values ('IN',district_id_of('IN','South'),'Fictional South PS') returning id").query(UUID.class).single();
        ioId = user(station, "io");
        io = TestAuth.bearer(tokens, ioId);
        outsider = TestAuth.bearer(tokens, user(far, "io"));
        desk = TestAuth.bearer(tokens, user(station, "front_desk"));
        fir = fir(1, "Fictional complaint: a transfer of Rs 5,000 on 21 August 2026.");
        other = fir(2, "Fictional second case: a lost bicycle.");
    }

    JsonNode read(UUID id, String who) throws Exception {
        return json.readTree(mvc.perform(get("/api/firs/" + id + "/case-file").header("Authorization", who)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("passages");
    }

    @Test
    void theTeamGetsThePassagesOfThisCaseOnlyAndPeopleAreNamedByLabel() throws Exception {
        UUID w = db.sql("insert into person (fir_id, role, label, full_name) values (?, 'witness', 'W1', 'Fictional Witness Name') returning id").param(fir).query(UUID.class).single();
        db.sql("insert into witness_statement (fir_id, person_id, recorded_by, language, medium, original_text) values (?,?,?,'en','written','Fictional: I saw the transfer on 22 August.')").params(fir, w, ioId).update();
        db.sql("insert into case_diary_entry (fir_id, author, text) values (?,?,'Fictional diary line about the bank.')").params(fir, ioId).update();
        db.sql("insert into evidence_item (fir_id,label,description,kind,seized_at,seizure_memo,sha256) values (?,'E-01','Fictional phone','electronic','2026-10-02T10:00Z','SM-1',?)").params(fir, "a".repeat(64)).update();
        db.sql("insert into notice (fir_id, kind, addressee, items_requested, body, issued_at, reply_due_on, status, signed_by) values (?, 'BNSS_94', 'Nodal Officer, Fictional Bank', array['Statement'], 'Fictional notice body', now(), current_date + 7, 'sent', ?)").params(fir, ioId).update();
        db.sql("insert into evidence_item (fir_id,label,description,kind,seized_at,seizure_memo,sha256) values (?,'E-09','Fictional item of the other case','electronic','2026-10-02T10:00Z','SM-9',?)").params(other, "b".repeat(64)).update();

        JsonNode p = read(fir, io);
        assertThat(p).hasSize(5);
        assertThat(p.get(0).get("kind").asText()).isEqualTo("complaint");
        assertThat(p.get(0).get("text").asText()).contains("Rs 5,000");
        assertThat(p.get(1).get("title").asText()).startsWith("Statement of W1, recorded ");
        assertThat(p.get(1).get("text").asText()).contains("22 August");
        assertThat(p.get(2).get("title").asText()).startsWith("Case diary, ");
        assertThat(p.get(3).get("title").asText()).isEqualTo("Evidence E-01");
        assertThat(p.get(4).get("title").asText()).isEqualTo("Notice BNSS_94 to Nodal Officer, Fictional Bank (sent)");
        assertThat(p.toString()).doesNotContain("Fictional Witness Name").doesNotContain("E-09").doesNotContain("bicycle");
        // ids are unique and in order
        assertThat(p.get(0).get("id").asText()).isEqualTo("P1");
        assertThat(p.get(4).get("id").asText()).isEqualTo("P5");
    }

    @Test
    void theTextOfALoggedReplyIsAPassageOfThisCaseOnly() throws Exception {
        // A4 (V59): a bank's reply saved with its notice is searchable; a reply logged with ticks only adds nothing
        UUID n = db.sql("insert into notice (fir_id, kind, addressee, items_requested, body, issued_at, reply_due_on, status, signed_by) values (?, 'BNSS_94', 'Nodal Officer, Fictional Bank', array['Statement'], 'Fictional notice body', now(), current_date + 7, 'sent', ?) returning id")
                .params(fir, ioId).query(UUID.class).single();
        db.sql("insert into notice_reply (notice_id, received_at, channel, checks, reply_text) values (?, '2026-10-10T10:00Z', 'email', '[]', 'Fictional bank: the account 000111 was frozen on 9 Oct.')").param(n).update();
        db.sql("insert into notice_reply (notice_id, received_at, channel, checks) values (?, '2026-10-11T10:00Z', 'post', '[]')").param(n).update();
        UUID n2 = db.sql("insert into notice (fir_id, kind, addressee, items_requested, body, issued_at, reply_due_on, status, signed_by) values (?, 'BNSS_94', 'Other Bank', array['Statement'], 'Fictional', now(), current_date + 7, 'sent', ?) returning id")
                .params(other, ioId).query(UUID.class).single();
        db.sql("insert into notice_reply (notice_id, received_at, channel, checks, reply_text) values (?, '2026-10-10T10:00Z', 'email', '[]', 'Fictional other case reply')").param(n2).update();
        JsonNode p = read(fir, io);
        JsonNode r = null;
        for (JsonNode x : p) if (x.get("kind").asText().equals("reply")) r = x;
        assertThat(r).isNotNull();
        assertThat(r.get("title").asText()).startsWith("Reply to notice BNSS_94 from Nodal Officer, Fictional Bank, received 10 Oct 2026");
        assertThat(r.get("text").asText()).contains("was frozen");
        assertThat(p.toString()).doesNotContain("other case reply");
        assertThat(p.toString().split("\"kind\":\"reply\"", -1)).hasSize(2);   // exactly one reply passage
    }

    @Test
    void onlyTheCaseTeamReadsThem() throws Exception {
        mvc.perform(get("/api/firs/" + fir + "/case-file").header("Authorization", outsider)).andExpect(status().isNotFound());
        mvc.perform(get("/api/firs/" + fir + "/case-file").header("Authorization", desk)).andExpect(status().isNotFound());
        mvc.perform(get("/api/firs/" + fir + "/case-file")).andExpect(status().isUnauthorized());
    }

    @Test
    void aSavedReplyTextOfAProtectedCaseIsShownToTheTeamOnlyAndTheReadIsLogged() throws Exception {
        // the saved reply text is read through this route only (reviewer 9 Dec): a reply may name the victim, so the read is the logged one
        db.sql("update fir set sexual_offence = true where id = ?").param(fir).update();
        UUID n = db.sql("insert into notice (fir_id, kind, addressee, items_requested, body, issued_at, reply_due_on, status, signed_by) values (?, 'BNSS_94', 'Nodal Officer, Fictional Bank', array['Statement'], 'Fictional notice body', now(), current_date + 7, 'sent', ?) returning id")
                .params(fir, ioId).query(UUID.class).single();
        db.sql("insert into notice_reply (notice_id, received_at, channel, checks, reply_text) values (?, '2026-10-10T10:00Z', 'email', '[]', 'Fictional bank: the account of the Fictional Victim was frozen.')").param(n).update();
        String logged = "select count(*) from protected_read where what = 'fir_text' and fir_id = ?";
        mvc.perform(get("/api/firs/" + fir + "/case-file").header("Authorization", outsider)).andExpect(status().isNotFound());
        assertThat(db.sql(logged).param(fir).query(Long.class).single()).isZero();
        assertThat(read(fir, io).toString()).contains("Fictional Victim was frozen");
        assertThat(db.sql(logged).param(fir).query(Long.class).single()).isOne();
    }

    @Test
    void readingAProtectedCaseIsLogged() throws Exception {
        db.sql("insert into fir_section (fir_id, act, section) values (?, 'BNS', '64(1)')").param(fir).update();
        read(fir, io);
        assertThat(db.sql("select count(*) from protected_read where what = 'fir_text' and fir_id = ?").param(fir).query(Long.class).single()).isOne();
        read(other, io);   // an ordinary case is not logged
        assertThat(db.sql("select count(*) from protected_read where fir_id = ?").param(other).query(Long.class).single()).isZero();
    }

    @Test
    void aCheckedEnglishTranslationComesAfterTheStatementsWithItsOwnTitle() throws Exception {
        // session 92 (item 17): an English question can find a statement made in Marathi through its checked translation
        UUID w = db.sql("insert into person (fir_id, role, label, full_name) values (?, 'witness', 'W2', 'Fictional Cashier Name') returning id").param(fir).query(UUID.class).single();
        UUID st = db.sql("insert into witness_statement (fir_id, person_id, recorded_by, language, medium, original_text) values (?,?,?,'mr','written','मी बँकेत रोखपाल आहे.') returning id")
                .params(fir, w, ioId).query(UUID.class).single();
        db.sql("insert into statement_translation (statement_id, translated_text, ai_text, ai_request_id, checked_by) values (?, 'I am a cashier at the bank.', 'I am a cashier at the bank.', gen_random_uuid(), ?)")
                .params(st, ioId).update();
        JsonNode p = read(fir, io);
        assertThat(p).hasSize(3);
        assertThat(p.get(1).get("kind").asText()).isEqualTo("statement");
        assertThat(p.get(2).get("kind").asText()).isEqualTo("translation");
        assertThat(p.get(2).get("title").asText()).startsWith("English translation of the statement of W2, recorded ");
        assertThat(p.get(2).get("text").asText()).isEqualTo("I am a cashier at the bank.");
        assertThat(p.toString()).doesNotContain("Fictional Cashier Name");
        assertThat(read(other, io).toString()).doesNotContain("cashier");
    }

    @Test
    void expertRequestsCourtEventsAndSearchMemosAreAlsoPassagesOfThisCaseOnly() throws Exception {
        // session 93 (item 17)
        UUID req = db.sql("insert into expert_request (fir_id, kind, subject, sent_to, sent_on, recorded_by) values (?, 'forensic', 'Fictional phone image', 'Fictional Regional Lab', date '2026-09-01', ?) returning id")
                .params(fir, ioId).query(UUID.class).single();
        db.sql("insert into expert_request_step (request_id, fir_id, status, on_date, note, recorded_by) values (?,?,'sent',date '2026-09-01',null,?)").params(req, fir, ioId).update();
        db.sql("insert into expert_request_step (request_id, fir_id, status, on_date, note, recorded_by) values (?,?,'report_received',date '2026-09-20','Fictional: report says the chat was deleted',?)").params(req, fir, ioId).update();
        db.sql("insert into court_event (fir_id, kind, on_date, court, case_no, note, recorded_by) values (?, 'cognizance', date '2026-10-05', 'Fictional JMFC Court', 'CC 12/2026', 'Fictional: next date 3 Dec', ?)").params(fir, ioId).update();
        db.sql("insert into court_event (fir_id, kind, on_date, recorded_by) values (?, 'other', date '2026-10-06', ?)").params(fir, ioId).update();
        db.sql("""
                with m as (insert into search_seizure (fir_id, place, grounds, started_at, ended_at, no_witness_reason, recorded_by)
                           values (?, 'Fictional shop, Demo Road', 'Fictional grounds: phone believed kept here', now() - interval '3 hours', now() - interval '2 hours', 'Fictional: no resident agreed to witness', ?)
                           returning id)
                insert into search_recording (search_id, fir_id, sha256, seconds) select id, ?, ?, 600 from m""").params(fir, ioId, fir, "c".repeat(64)).update();
        // the same kinds in another case must not appear
        UUID req2 = db.sql("insert into expert_request (fir_id, kind, subject, sent_to, sent_on, recorded_by) values (?, 'medical', 'Fictional bicycle injury', 'Fictional Hospital', date '2026-09-01', ?) returning id")
                .params(other, ioId).query(UUID.class).single();
        db.sql("insert into expert_request_step (request_id, fir_id, status, on_date, recorded_by) values (?,?,'sent',date '2026-09-01',?)").params(req2, other, ioId).update();

        JsonNode p = read(fir, io);
        assertThat(p).hasSize(5);
        assertThat(p.get(1).get("kind").asText()).isEqualTo("expert");
        assertThat(p.get(1).get("title").asText()).isEqualTo("Request to Fictional Regional Lab (forensic), sent 01 Sep 2026");
        assertThat(p.get(1).get("text").asText()).isEqualTo("Fictional phone image | sent 01 Sep 2026; report_received 20 Sep 2026: Fictional: report says the chat was deleted");
        assertThat(p.get(2).get("kind").asText()).isEqualTo("court");
        assertThat(p.get(2).get("title").asText()).isEqualTo("Court event cognizance, 05 Oct 2026");
        assertThat(p.get(2).get("text").asText()).isEqualTo("Fictional JMFC Court | case no CC 12/2026 | Fictional: next date 3 Dec");
        assertThat(p.get(3).get("title").asText()).isEqualTo("Court event other, 06 Oct 2026");
        assertThat(p.get(3).get("text").asText()).isEmpty();
        assertThat(p.get(4).get("kind").asText()).isEqualTo("search");
        assertThat(p.get(4).get("text").asText()).isEqualTo("Fictional shop, Demo Road | Fictional grounds: phone believed kept here | no witness: Fictional: no resident agreed to witness");
        assertThat(p.toString()).doesNotContain("bicycle injury").doesNotContain("Fictional Hospital");
        assertThat(read(other, io).get(1).get("title").asText()).isEqualTo("Request to Fictional Hospital (medical), sent 01 Sep 2026");
    }

    @Test
    void aSearchMemoListsTheItemsSeizedUnderItAndNotOtherItems() throws Exception {
        // session 96 (item 17): BNSS 103(5) list of things seized; items seized elsewhere or in another case stay out
        // the memo and its items go in one statement: a memo is frozen in the transaction that writes it
        db.sql("""
                with m as (insert into search_seizure (fir_id, place, grounds, started_at, ended_at, no_witness_reason, recorded_by)
                           values (?, 'Fictional shop, Demo Road', 'Fictional grounds: phone believed kept here', now() - interval '3 hours', now() - interval '2 hours', 'Fictional: no resident agreed to witness', ?)
                           returning id),
                     r as (insert into search_recording (search_id, fir_id, sha256, seconds) select id, ?, ?, 600 from m)
                insert into evidence_item (fir_id,label,description,kind,seized_at,seizure_memo,sha256,search_id)
                select ?, v.label, v.d, 'physical', now(), 'SM-2', v.h, m.id
                from m, (values ('E-02','Fictional laptop',?), ('E-01','Fictional phone',?)) as v(label,d,h)""")
                .params(fir, ioId, fir, "c".repeat(64), fir, "e".repeat(64), "f".repeat(64)).update();
        db.sql("insert into evidence_item (fir_id,label,description,kind,seized_at,seizure_memo,sha256) values (?,'E-03','Fictional bag elsewhere','physical','2026-10-02T10:00Z','SM-3',?)")
                .params(fir, "a".repeat(64)).update();
        JsonNode p = read(fir, io);
        JsonNode search = null;
        for (JsonNode x : p) if (x.get("kind").asText().equals("search")) search = x;
        assertThat(search.get("text").asText()).isEqualTo("Fictional shop, Demo Road | Fictional grounds: phone believed kept here | no witness: Fictional: no resident agreed to witness | seized: E-01 Fictional phone; E-02 Fictional laptop");
        assertThat(read(other, io).toString()).doesNotContain("Fictional laptop");
    }

    @Test
    void theMoneyTrailsTransfersAndHoldsArePassagesOfThisCaseOnly() throws Exception {
        // session 94 (item 17): amounts in rupees, a receiving accused by label, the bank reply named when linked
        UUID acc = db.sql("insert into person (fir_id, role, label, full_name) values (?, 'accused', 'A1', 'Fictional Accused Name') returning id").param(fir).query(UUID.class).single();
        UUID ev = db.sql("insert into evidence_item (fir_id,label,description,kind,seized_at,seizure_memo,sha256) values (?,'E-02','Fictional bank reply','document','2026-10-02T10:00Z','SM-2',?) returning id")
                .params(fir, "d".repeat(64)).query(UUID.class).single();
        db.sql("insert into money_transfer (fir_id, from_account, to_account, to_person_id, amount_paise, transferred_on, evidence_item_id, recorded_by) values (?, 'XX1111', 'XX2222', ?, 1250050, date '2026-08-21', ?, ?)")
                .params(fir, acc, ev, ioId).update();
        db.sql("insert into money_transfer (fir_id, from_account, to_account, amount_paise, transferred_on, recorded_by) values (?, 'XX2222', 'XX3333', 500, date '2026-08-22', ?)").params(fir, ioId).update();
        db.sql("insert into money_hold (fir_id, account, amount_paise, held_on, recorded_by) values (?, 'XX3333', 10000000, date '2026-08-25', ?)").params(fir, ioId).update();
        db.sql("insert into money_hold (fir_id, account, amount_paise, held_on, recorded_by) values (?, 'XX9999', 100, date '2026-08-25', ?)").params(other, ioId).update();

        JsonNode p = read(fir, io);
        assertThat(p).hasSize(5);
        assertThat(p.get(2).get("kind").asText()).isEqualTo("money");
        assertThat(p.get(2).get("title").asText()).isEqualTo("Transfer on 21 Aug 2026");
        assertThat(p.get(2).get("text").asText()).isEqualTo("Rs 12,500.50 from account XX1111 to account XX2222 (A1) | bank reply E-02");
        assertThat(p.get(3).get("text").asText()).isEqualTo("Rs 5.00 from account XX2222 to account XX3333");
        assertThat(p.get(4).get("title").asText()).isEqualTo("Bank hold on 25 Aug 2026");
        assertThat(p.get(4).get("text").asText()).isEqualTo("Rs 100,000.00 held in account XX3333");
        assertThat(p.toString()).doesNotContain("Fictional Accused Name").doesNotContain("XX9999");
        assertThat(read(other, io).get(1).get("text").asText()).isEqualTo("Rs 1.00 held in account XX9999");
        db.sql("insert into money_hold_release (fir_id, hold_id, released_on, reason, recorded_by) select fir_id, id, date '2026-09-02', 'Fictional court order', ? from money_hold where account = 'XX3333'").param(ioId).update();
        assertThat(read(fir, io).get(4).get("text").asText()).isEqualTo("Rs 100,000.00 held in account XX3333 | released on 02 Sep 2026: Fictional court order");
    }
    @Test
    void certificatesInForceArePassagesWithoutTheSignersName() throws Exception {
        // session 95 (item 17): a replaced certificate is left out, the signer is not named, another case's certificate is not shown
        UUID ev = db.sql("insert into evidence_item (fir_id,label,description,kind,seized_at,seizure_memo,sha256) values (?,'E-03','Fictional phone','electronic','2026-10-02T10:00Z','SM-3',?) returning id")
                .params(fir, "e".repeat(64)).query(UUID.class).single();
        UUID otherEv = db.sql("insert into evidence_item (fir_id,label,description,kind,seized_at,seizure_memo,sha256) values (?,'E-04','Fictional laptop','electronic','2026-10-02T10:00Z','SM-4',?) returning id")
                .params(other, "f".repeat(64)).query(UUID.class).single();
        UUID old = db.sql("insert into certificate_63_4 (item_id, part, signer_name, device_type, device_ids, hash_algo, hash_value, signed_at, place) values (?, 'A', 'Fictional Signer One', 'mobile phone', 'IMEI 000000000000001', 'SHA256', ?, '2026-10-03T05:00Z', 'Fictional Station') returning id")
                .params(ev, "e".repeat(64)).query(UUID.class).single();
        db.sql("insert into certificate_63_4 (item_id, part, signer_name, device_type, hash_algo, hash_value, signed_at, place, supersedes, correction_reason) values (?, 'A', 'Fictional Signer Two', 'mobile phone', 'MD5', 'abc', '2026-10-04T05:00Z', 'Fictional Station', ?, 'Fictional: wrong IMEI')")
                .params(ev, old).update();
        db.sql("insert into certificate_63_4 (item_id, part, signer_name, device_type, hash_algo, hash_value, signed_at, place) values (?, 'B', 'Fictional Expert', 'mobile phone', 'SHA256', ?, '2026-10-05T05:00Z', 'Fictional Lab')")
                .params(ev, "e".repeat(64)).update();
        db.sql("insert into certificate_63_4 (item_id, part, signer_name, device_type, hash_algo, hash_value, signed_at, place) values (?, 'A', 'Fictional Other Signer', 'laptop', 'SHA256', ?, '2026-10-05T05:00Z', 'Fictional Other Place')")
                .params(otherEv, "f".repeat(64)).update();

        JsonNode p = read(fir, io);
        assertThat(p).hasSize(4);
        assertThat(p.get(2).get("kind").asText()).isEqualTo("certificate");
        assertThat(p.get(2).get("title").asText()).isEqualTo("BSA 63(4) certificate Part A for E-03, signed 04 Oct 2026");
        assertThat(p.get(2).get("text").asText()).isEqualTo("mobile phone | MD5 abc | signed at Fictional Station");
        assertThat(p.get(3).get("title").asText()).isEqualTo("BSA 63(4) certificate Part B for E-03, signed 05 Oct 2026");
        assertThat(p.get(3).get("text").asText()).isEqualTo("mobile phone | SHA256 " + "e".repeat(64) + " | signed at Fictional Lab");
        assertThat(p.toString()).doesNotContain("Fictional Signer").doesNotContain("Fictional Expert").doesNotContain("IMEI 000000000000001").doesNotContain("Fictional Other");
        assertThat(read(other, io).get(2).get("title").asText()).isEqualTo("BSA 63(4) certificate Part A for E-04, signed 05 Oct 2026");
    }

    // weekly review 14 Nov: the statements of a person masked by hand do not go to Ask the case file, as A3 and A6 leave them out
    @Test
    void aPersonMaskedByHandIsLeftOutWithTheirStatementsAndTranslations() throws Exception {
        UUID w = db.sql("insert into person (fir_id, role, label, full_name) values (?, 'witness', 'W3', 'Fictional Masked Name') returning id").param(fir).query(UUID.class).single();
        UUID st = db.sql("insert into witness_statement (fir_id, person_id, recorded_by, language, medium, original_text) values (?,?,?,'mr','written','मी साक्षीदार आहे.') returning id")
                .params(fir, w, ioId).query(UUID.class).single();
        db.sql("insert into statement_translation (statement_id, translated_text, ai_text, ai_request_id, checked_by) values (?, 'I am a masked witness.', 'I am a masked witness.', gen_random_uuid(), ?)")
                .params(st, ioId).update();
        assertThat(read(fir, io)).hasSize(3);
        db.sql("update person set identity_masked = true where id = ?").param(w).update();
        JsonNode p = read(fir, io);
        assertThat(p).hasSize(1);
        assertThat(p.toString()).doesNotContain("W3").doesNotContain("masked witness").doesNotContain("साक्षीदार");
    }
}
