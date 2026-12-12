package in.caseassistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** The accused's copies of the final report and the parts asked to be left out of them ({@link AccusedCopyController}). Fictional data only. */
@SpringBootTest
@AutoConfigureMockMvc
class AccusedCopyApiTest {
    static final String PART = "A fictional neighbour, Mrs Quill, saw nothing that evening.";
    static final String SAID = "I saw the fictional caller's van. " + PART + " I then went home.";
    static final String WHY = "Fictional reason: the neighbour has nothing to do with the matter.";

    @Autowired MockMvc mvc;
    @Autowired javax.sql.DataSource dataSource;
    @Autowired JdbcClient db;
    @Autowired ObjectMapper json;
    @Autowired JwtEncoder tokens;
    UUID station, fir, ioId, shoId, accused, witness;
    String io, sho, outsider, desk, otherIo;

    UUID user(UUID st, String role) {
        return db.sql("insert into app_user (station_id, full_name, rank, role) values (?,?,'SI',?) returning id").params(st, "Fictional " + role, role).query(UUID.class).single();
    }

    @BeforeEach
    void setUp() {
        db.sql("truncate fir, police_station, state_pack, app_user cascade").update();
        db.sql("insert into state_pack (code, name, version, languages) values ('IN','National','1',array['en'])").update();
        station = db.sql("insert into police_station (state_code, district_id, name) values ('IN',district_id_of('IN','North'),'Fictional North PS') returning id").query(UUID.class).single();
        UUID far = db.sql("insert into police_station (state_code, district_id, name) values ('IN',district_id_of('IN','South'),'Fictional South PS') returning id").query(UUID.class).single();
        ioId = user(station, "io");
        shoId = user(station, "sho");
        io = TestAuth.bearer(tokens, ioId);
        sho = TestAuth.bearer(tokens, shoId);
        otherIo = TestAuth.bearer(tokens, user(station, "io"));
        outsider = TestAuth.bearer(tokens, user(far, "sho"));
        desk = TestAuth.bearer(tokens, user(station, "front_desk"));
        fir = fir(1, "2026-10-01T10:00:00Z", "Fictional information as given");
        accused = person(fir, "accused", "A1", "Fictional Accused One", false);
        witness = person(fir, "witness", "W1", "Fictional Witness One", false);
    }

    UUID fir(int no, String registered, String contents) {
        return db.sql("""
                insert into fir (station_id, fir_year, fir_no, gd_entry_no, registered_at, information_received_at, contents_original, contents_language, action_taken, io_id)
                values (?, 2026, ?, 'GD-1', ?::timestamptz, ?::timestamptz - interval '1 hour', ?, 'en', 'investigate', ?) returning id""")
                .params(station, no, registered, registered, contents, ioId).query(UUID.class).single();
    }

    UUID person(UUID firId, String role, String label, String name, boolean masked) {
        return db.sql("insert into person (fir_id, role, label, full_name, address_present, identity_masked) values (?,?,?,?,'Fictional Lane',?) returning id")
                .params(firId, role, label, name, masked).query(UUID.class).single();
    }

    UUID statement(UUID firId, UUID person, String words) {
        return db.sql("insert into witness_statement (fir_id, person_id, recorded_by, language, medium, original_text) values (?,?,?,'en','written',?) returning id")
                .params(firId, person, ioId, words).query(UUID.class).single();
    }

    String url(String tail) {
        return "/api/firs/" + fir + "/final-report" + tail;
    }

    ResultActions call(MockHttpServletRequestBuilder b, String who, Object body) throws Exception {
        b.header("Authorization", who);
        if (body != null) b.contentType(MediaType.APPLICATION_JSON).content(body instanceof String s ? s : json.writeValueAsString(body));
        return mvc.perform(b);
    }

    JsonNode read(String tail, String who) throws Exception {
        return json.readTree(call(get(url(tail)), who, null).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    ResultActions ask(String who, UUID statement, String passage) throws Exception {
        return call(post(url("/exclusions")), who, Map.of("statementId", statement, "passage", passage, "ground", "not_relevant", "reason", WHY));
    }

    String asked(UUID statement, String passage) throws Exception {
        return json.readTree(ask(io, statement, passage).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText();
    }

    ResultActions takeBack(String who, String id, String reason) throws Exception {
        return call(post(url("/exclusions/" + id + "/withdraw")), who, Map.of("reason", reason));
    }

    void sign(String facts, String evidence) throws Exception {
        call(put("/api/firs/" + fir + "/playbook"), io, "{\"playbookId\":\"cyber-fraud\"}").andExpect(status().isNoContent());
        call(put(url("")), io, Map.of("language", "en", "facts", facts, "evidence", evidence)).andExpect(status().isOk());
        call(post(url("/submit")), io, null).andExpect(status().isOk());
        call(post(url("/decision")), sho, "{\"decision\":\"approve\"}").andExpect(status().isOk());
        call(post(url("/sign")), io, null).andExpect(status().isOk());
    }

    static List<String> texts(JsonNode list, String field) {
        return StreamSupport.stream(list.spliterator(), false).map(n -> n.get(field).asText()).toList();
    }

    @Test
    void aPartOfAStatementIsAskedForListedAndTakenBackAndTheStatementStays() throws Exception {
        UUID s = statement(fir, witness, SAID);
        assertThat(read("/exclusions", io).get("exclusions")).isEmpty();
        String id = asked(s, "  " + PART + "  ");
        var out = read("/exclusions", sho);
        var x = out.get("exclusions").get(0);
        assertThat(x.get("passage").asText()).isEqualTo(PART);
        assertThat(x.get("label").asText()).isEqualTo("W1");
        assertThat(x.get("statement_id").asText()).isEqualTo(s.toString());
        assertThat(x.get("ground").asText()).isEqualTo("not_relevant");
        assertThat(x.get("reason").asText()).isEqualTo(WHY);
        assertThat(x.get("recorded_by_name").asText()).isEqualTo("Fictional io");
        assertThat(x.get("withdrawn_at").isNull()).isTrue();
        assertThat(out.get("signed").asBoolean()).isFalse();
        assertThat(out.get("namesWithheld").asBoolean()).isFalse();
        assertThat(out.get("head").get("law").asText()).isEqualTo("bnss");
        assertThat(out.get("head").get("station").asText()).isEqualTo("Fictional North PS");
        assertThat(out.get("head").get("court").isNull()).isTrue();
        assertThat(texts(out.get("accused"), "label")).containsExactly("A1");
        assertThat(out.get("accused").get(0).get("name").asText()).isEqualTo("Fictional Accused One");

        // the request is a line of the report's index, for the court
        assertThat(texts(read("", io).get("enclosures"), "kind")).contains("exclusion_note");
        assertThat(texts(read("/print", io).get("enclosures"), "kind")).contains("exclusion_note");

        ask(sho, s, PART).andExpect(status().isConflict()).andExpect(status().reason("These words of the statement are already asked to be left out."));
        takeBack(sho, id, "  Fictional reason to take it back  ").andExpect(status().isCreated());
        takeBack(sho, id, "Fictional reason to take it back").andExpect(status().isConflict()).andExpect(status().reason("This request was already taken back."));
        var after = read("/exclusions", io).get("exclusions").get(0);
        assertThat(after.get("withdrawn_reason").asText()).isEqualTo("Fictional reason to take it back");
        assertThat(after.get("withdrawn_by_name").asText()).isEqualTo("Fictional sho");
        assertThat(texts(read("", io).get("enclosures"), "kind")).doesNotContain("exclusion_note");
        asked(s, PART);   // may be asked again after it was taken back
        assertThat(db.sql("select original_text from witness_statement where id = ?").param(s).query(String.class).single()).isEqualTo(SAID);
        // the Final report part shows no protected read for an ordinary case
        assertThat(db.sql("select count(*) from protected_read").query(Long.class).single()).isZero();
    }

    @Test
    void aRequestIsCheckedAtTheDoor() throws Exception {
        UUID s = statement(fir, witness, "First line of the fictional statement.\nSecond line of the fictional statement.");
        ask(io, s, "Words the person never said at all").andExpect(status().isBadRequest())
                .andExpect(status().reason("The words to leave out must be copied exactly from that statement."));
        ask(io, s, "  First li ").andExpect(status().isBadRequest()).andExpect(status().reason("Copy at least 10 characters of the statement."));
        ask(io, s, "   ").andExpect(status().isBadRequest());
        call(post(url("/exclusions")), io, Map.of("statementId", s, "passage", "First line of", "ground", "private", "reason", WHY)).andExpect(status().isBadRequest());
        for (String reason : new String[] {"", "   short     ", "x".repeat(2001)})
            call(post(url("/exclusions")), io, Map.of("statementId", s, "passage", "First line of", "ground", "not_essential", "reason", reason))
                    .andExpect(status().isBadRequest());
        call(post(url("/exclusions")), io, Map.of("passage", "First line of", "ground", "not_essential", "reason", WHY)).andExpect(status().isBadRequest());
        // a statement of another case, or none
        UUID other = fir(2, "2026-10-01T10:00:00Z", "Fictional other information");
        UUID theirs = statement(other, person(other, "witness", "W1", "Fictional Witness Other", false), SAID);
        ask(io, theirs, PART).andExpect(status().isNotFound());
        ask(io, UUID.randomUUID(), PART).andExpect(status().isNotFound());
        assertThat(db.sql("select count(*) from statement_exclusion").query(Long.class).single()).isZero();
        // a text box that sends Windows line ends still names the words as kept
        String id = asked(s, "statement.\r\nSecond line");
        assertThat(db.sql("select passage from statement_exclusion").query(String.class).single()).isEqualTo("statement.\nSecond line");
        takeBack(io, id, "too short").andExpect(status().isBadRequest()).andExpect(status().reason("Give a reason of at least 10 characters."));
        takeBack(io, UUID.randomUUID().toString(), WHY).andExpect(status().isNotFound());
        // a request of this case is not taken back through another case's address
        call(post("/api/firs/" + other + "/final-report/exclusions/" + id + "/withdraw"), io, Map.of("reason", WHY)).andExpect(status().isNotFound());
        assertThat(db.sql("select count(*) from statement_exclusion_withdrawal").query(Long.class).single()).isZero();
    }

    @Test
    void onlyTheCaseTeamReadsOrWrites() throws Exception {
        UUID s = statement(fir, witness, SAID);
        String id = asked(s, PART);
        for (String who : new String[] {outsider, desk, otherIo}) {
            for (String tail : new String[] {"/exclusions", "/copies/" + accused}) {
                String body = call(get(url(tail)), who, null).andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();
                assertThat(body).doesNotContain("Quill");
            }
            ask(who, s, "I then went home.").andExpect(status().isForbidden());
            takeBack(who, id, WHY).andExpect(status().isForbidden());
        }
        mvc.perform(get(url("/exclusions"))).andExpect(status().isUnauthorized());
        mvc.perform(get(url("/copies/" + accused))).andExpect(status().isUnauthorized());
        assertThat(db.sql("select count(*) from statement_exclusion").query(Long.class).single()).isEqualTo(1);
        assertThat(db.sql("select count(*) from statement_exclusion_withdrawal").query(Long.class).single()).isZero();
    }

    @Test
    void copiesComeOnlyFromASignedReportAndOnlyForAnAccusedOfTheCase() throws Exception {
        call(get(url("/copies/" + accused)), io, null).andExpect(status().isConflict())
                .andExpect(status().reason("The copies for the accused are prepared from the signed final report."));
        call(put("/api/firs/" + fir + "/playbook"), io, "{\"playbookId\":\"cyber-fraud\"}").andExpect(status().isNoContent());
        call(put(url("")), io, Map.of("language", "en", "facts", "Fictional facts in brief of the case.", "evidence", "Fictional evidence for the charges."))
                .andExpect(status().isOk());
        call(post(url("/submit")), io, null).andExpect(status().isOk());
        call(post(url("/decision")), sho, "{\"decision\":\"approve\"}").andExpect(status().isOk());
        call(get(url("/copies/" + accused)), io, null).andExpect(status().isConflict());   // approved is not signed
        call(post(url("/sign")), io, null).andExpect(status().isOk());
        read("/copies/" + accused, io);
        assertThat(read("/exclusions", io).get("signed").asBoolean()).isTrue();
        UUID other = fir(2, "2026-10-01T10:00:00Z", "Fictional other information");
        UUID theirs = person(other, "accused", "A1", "Fictional Accused Elsewhere", false);
        for (UUID who : new UUID[] {witness, theirs, UUID.randomUUID()})
            call(get(url("/copies/" + who)), io, null).andExpect(status().isNotFound());
    }

    @Test
    void aCopyHoldsTheReportTheFirAndTheStatementsWithoutThePartsAskedToBeLeftOut() throws Exception {
        UUID s = statement(fir, witness, SAID);
        // the same words repeated in another statement, in the report (other case and spacing) and in the FIR
        UUID second = person(fir, "witness", "W2", "Fictional Witness Two", false);
        statement(fir, second, "He told me: " + PART + " That is all.");
        statement(fir, person(fir, "witness", "W3", "Fictional Witness Three", false), "A fictional statement about another matter only.");
        sign("The witness states: a FICTIONAL neighbour,  Mrs Quill,\nsaw nothing that evening. A van was seen.",
                "Fictional evidence: the statement of W1 and the van.");
        statement(fir, second, "A fictional statement recorded after the report was signed.");
        String id = asked(s, PART);

        var copy = read("/copies/" + accused, io);
        assertThat(copy.toString()).doesNotContainIgnoringCase("Quill").doesNotContain(WHY).doesNotContain("not_relevant")
                .doesNotContain("after the report was signed").doesNotContain("exclusion_note");
        assertThat(copy.get("accused").get("label").asText()).isEqualTo("A1");
        assertThat(copy.get("accused").get("name").asText()).isEqualTo("Fictional Accused One");
        assertThat(copy.get("withheld").asBoolean()).isFalse();
        assertThat(copy.get("head").get("fir_no").asInt()).isEqualTo(1);
        assertThat(copy.get("head").get("law").asText()).isEqualTo("bnss");
        assertThat(texts(copy.get("statements"), "label")).containsExactly("W1", "W2", "W3");
        assertThat(copy.get("statements").get(0).get("text").asText()).isEqualTo("I saw the fictional caller's van. [withheld] I then went home.");
        assertThat(copy.get("statements").get(0).get("name").asText()).isEqualTo("Fictional Witness One");
        assertThat(copy.get("statements").get(1).get("text").asText()).isEqualTo("He told me: [withheld] That is all.");
        assertThat(copy.get("statements").get(2).get("text").asText()).isEqualTo("A fictional statement about another matter only.");
        assertThat(copy.get("report").get("head").get("facts_text").asText()).isEqualTo("The witness states: [withheld] A van was seen.");
        assertThat(copy.get("report").get("head").get("evidence_text").asText()).isEqualTo("Fictional evidence: the statement of W1 and the van.");
        assertThat(copy.get("fir").get("head").get("contents_original").asText()).isEqualTo("Fictional information as given");
        assertThat(copy.get("alsoWithheldIn").toString()).isEqualTo("[\"W2\",\"report\"]");
        assertThat(copy.get("laterStatements").asInt()).isEqualTo(1);
        assertThat(copy.get("withheldParts").asInt()).isEqualTo(1);
        // the index of the copy: the three statements of the report, not the later one
        assertThat(texts(copy.get("enclosures"), "kind").stream().filter("statement"::equals)).hasSize(3);
        assertThat(copy.get("report").get("enclosures")).isEqualTo(copy.get("enclosures"));
        // the report for the court still has every word and its own index
        assertThat(read("/print", io).toString()).contains("Mrs Quill").contains("exclusion_note");

        takeBack(io, id, "Fictional reason to take it back").andExpect(status().isCreated());
        var whole = read("/copies/" + accused, io);
        assertThat(whole.get("statements").get(0).get("text").asText()).isEqualTo(SAID);
        assertThat(whole.get("alsoWithheldIn")).isEmpty();
        assertThat(whole.get("withheldParts").asInt()).isZero();
        assertThat(whole.get("statements").toString()).doesNotContain("[withheld]");
    }

    @Test
    void aPartRepeatedInTheFirIsTakenOutThereAndTheOfficerIsTold() throws Exception {
        db.sql("update fir set contents_original = ? where id = ?").params("Fictional information. " + PART, fir).update();
        UUID s = statement(fir, witness, SAID);
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        asked(s, PART);
        var copy = read("/copies/" + accused, sho);
        assertThat(copy.get("fir").get("head").get("contents_original").asText()).isEqualTo("Fictional information. [withheld]");
        assertThat(copy.get("alsoWithheldIn").toString()).isEqualTo("[\"fir\"]");
        assertThat(copy.toString()).doesNotContain("Quill");
    }

    @Test
    void aPartNamedInAPaperOfTheIndexIsTakenOutOfTheIndexToo() throws Exception {
        UUID s = statement(fir, witness, "I bought it at the Fictional Quill Stores that evening.");
        call(post("/api/firs/" + fir + "/notices"), io, Map.of("kind", "BNSS_94", "addressee", "Manager, the Fictional Quill Stores", "status", "sent",
                "itemsRequested", List.of("Fictional bill book"), "body", "Fictional demand for the bill book.",
                "issuedAt", "2026-10-02T10:00:00Z", "replyDueOn", "2026-10-09")).andExpect(status().isCreated());
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        asked(s, "the Fictional Quill Stores");
        var copy = read("/copies/" + accused, io);
        assertThat(copy.toString()).doesNotContain("Quill").contains("Manager, [withheld]");
        assertThat(copy.get("report").get("enclosures")).isEqualTo(copy.get("enclosures"));
        assertThat(copy.get("alsoWithheldIn").toString()).isEqualTo("[\"report\"]");
    }

    @Test
    void onAProtectedCaseOrWithAMaskedPersonACopyHoldsTheIndexOnlyAndReadingThePartsIsLogged() throws Exception {
        for (boolean byHand : new boolean[] {false, true}) {
            setUp();
            UUID victim = person(fir, "victim", "V1", "Fictional Hidden Victim", byHand);
            if (!byHand) db.sql("update fir set sexual_offence = true where id = ?").param(fir).update();
            UUID s = statement(fir, witness, SAID);
            statement(fir, victim, "Fictional words of the hidden person, kept as said.");
            sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
            var empty = read("/exclusions", io);
            assertThat(empty.get("namesWithheld").asBoolean()).isTrue();
            assertThat(db.sql("select count(*) from protected_read where what = 'statements'").query(Long.class).single()).isZero();
            asked(s, PART);
            read("/exclusions", io);
            assertThat(db.sql("select count(*) from protected_read where what = 'statements' and reader = ?").param(ioId).query(Long.class).single()).isEqualTo(1);

            var copy = read("/copies/" + accused, io);
            assertThat(copy.get("withheld").asBoolean()).isTrue();
            assertThat(copy.get("report").isNull()).isTrue();
            assertThat(copy.get("fir").isNull()).isTrue();
            assertThat(copy.get("accused").get("name").isNull()).isTrue();
            assertThat(texts(copy.get("statements"), "label")).containsExactly("V1", "W1");
            for (var statement : copy.get("statements"))
                for (String hidden : new String[] {"name", "recorded_by_name", "text"}) assertThat(statement.get(hidden).isNull()).as(hidden).isTrue();
            assertThat(copy.toString()).doesNotContain("Fictional Accused").doesNotContain("Hidden").doesNotContain("Witness One").doesNotContain("Quill")
                    .doesNotContain("van").doesNotContain("information as given").doesNotContain("facts in brief").doesNotContain("Fictional Lane");
            assertThat(texts(copy.get("enclosures"), "kind")).contains("fir", "statement");
        }
    }

    @Test
    void anFirOfBeforeJuly2024IsUnderTheCrpc() throws Exception {
        db.sql("update fir set registered_at = '2024-06-30T18:29:00Z', information_received_at = '2024-06-30T17:00:00Z' where id = ?").param(fir).update();
        assertThat(read("/exclusions", io).get("head").get("law").asText()).isEqualTo("crpc");
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        assertThat(read("/copies/" + accused, io).get("head").get("law").asText()).isEqualTo("crpc");
        // one minute later it is 1 July in India: the BNSS
        db.sql("update fir set registered_at = '2024-06-30T18:30:00Z' where id = ?").param(fir).update();
        assertThat(read("/copies/" + accused, io).get("head").get("law").asText()).isEqualTo("bnss");
    }

    @Test
    void wideSpacesAroundAPartAreNotKeptAndRunsOfSpacesDoNotCountAsWords() throws Exception {
        String nbsp = "\u00A0";
        UUID s = statement(fir, witness, nbsp + "The fictional van stood there. a" + nbsp.repeat(12) + "b");
        // a no-break space at the edge would make the part match only after a space
        String id = asked(s, nbsp + "The fictional van" + nbsp);
        assertThat(db.sql("select passage from statement_exclusion where id = ?::uuid").param(id).query(String.class).single()).isEqualTo("The fictional van");
        // spaces alone, or two letters far apart, would take words out all over the copy
        for (String thin : new String[] {nbsp.repeat(12), "a" + nbsp.repeat(12) + "b"})
            ask(io, s, thin).andExpect(status().isBadRequest()).andExpect(status().reason("Copy at least 10 characters of the statement."));
    }

    @Test
    void placesThatOverlapOrTouchBecomeOneMarkAndNoTailIsLeft() {
        var parts = List.of(AccusedCopyController.anySpacing("red van near"), AccusedCopyController.anySpacing("near the gate"));
        assertThat(AccusedCopyController.cut("A red van near the gate stood.", parts)).isEqualTo("A [withheld] stood.");
        // a part that repeats over itself
        assertThat(AccusedCopyController.cut("no no no no, he said", List.of(AccusedCopyController.anySpacing("no no no")))).isEqualTo("[withheld], he said");
        // one inside another, and two apart
        assertThat(AccusedCopyController.cut("x red van near the gate y red van near z", List.of(
                AccusedCopyController.anySpacing("red van near the gate"), AccusedCopyController.anySpacing("van near"),
                AccusedCopyController.anySpacing("red van near")))).isEqualTo("x [withheld] y [withheld] z");
        // characters that mean something in a pattern are only characters; Indian scripts and wide spaces match
        assertThat(AccusedCopyController.cut("he paid (Rs. 5?) [cash] there", List.of(AccusedCopyController.anySpacing("(Rs. 5?) [cash] there"))))
                .isEqualTo("he paid [withheld]");
        assertThat(AccusedCopyController.cut("ते म्हणाले:  शेजारी\nघरी होता.", List.of(AccusedCopyController.anySpacing("शेजारी घरी होता."))))
                .isEqualTo("ते म्हणाले:  [withheld]");
        assertThat(AccusedCopyController.cut("nothing here", parts)).isEqualTo("nothing here");
        assertThat(AccusedCopyController.cut("", parts)).isEmpty();
    }

    @Test
    void hiddenCharactersOtherUnicodeFormsAndCurledPunctuationDoNotCarryAPartIntoACopy() throws Exception {
        // as the statement keeps them: an eyelash ra with its joiner, a precomposed nukta letter, a straight apostrophe, plain digits
        String joiner = "‍", precomposed = "क़";
        String marathi = "शेजार्" + joiner + "या घरात कोणी नव्हते";
        String nukta = precomposed + "ादर साहेब गावी गेले होते";
        String plain = "the neighbour's son took 5000 rupees - in cash";
        UUID s = statement(fir, witness, "मी सांगतो: " + marathi + ". " + nukta + ". Also " + plain + ".");
        // as another hand types the same words: no joiner, the two-part letter, a curled apostrophe, other digits and dash,
        // and a soft hyphen, a zero-width space and a direction mark inside words
        sign("अहवाल: शेजार्या घर‌ात कोणी नव्हते. क़ादर साहेब गावी गेले होते.",
                "Fictional evidence: the neigh­bour’s s​on took ५००० rup‎ees – in ca⁠sh.");
        for (String part : new String[] {marathi, nukta, plain}) asked(s, part);
        var head = read("/copies/" + accused, io).get("report").get("head");
        assertThat(head.get("facts_text").asText()).isEqualTo("अहवाल: [withheld]. [withheld].");
        assertThat(head.get("evidence_text").asText()).isEqualTo("Fictional evidence: [withheld].");
        assertThat(read("/copies/" + accused, io).get("statements").get(0).get("text").asText()).isEqualTo("मी सांगतो: [withheld]. [withheld]. Also [withheld].");
    }

    @Test
    void theMarkCoversTheWholeLetterAndTheTextAroundItStaysAsWritten() {
        var parts = List.of(AccusedCopyController.anySpacing("red van near the ga"));
        // the last matched letter carries a vowel sign or a joiner: nothing of it is left behind, nothing else changes
        assertThat(AccusedCopyController.cut("“A” red van near the gáte – ５ stood.", List.of(AccusedCopyController.anySpacing("red van near the"))))
                .isEqualTo("“A” [withheld] gáte – ５ stood.");
        assertThat(AccusedCopyController.cut("x red van near the gate", parts)).isEqualTo("x [withheld]te");
        assertThat(AccusedCopyController.cut("​red​ van near the gate​!", List.of(AccusedCopyController.anySpacing("red van near the gate"))))
                .isEqualTo("​[withheld]​!");
        // a part that is nothing but hidden characters takes nothing out
        assertThat(AccusedCopyController.cut("any words", List.of(AccusedCopyController.anySpacing("‍‍")))).isEqualTo("any words");
    }

    @Test
    void everyKindOfInvisibleCharacterAndCurledDoubleQuotesAreReadThrough() {
        // a grapheme joiner, a variation selector, a supplementary selector, an enclosing mark, curled double quotes
        String typed = "re\u034Fd va\uFE0Fn ne\uDB40\uDD00ar \u201Cthe\u201D gate\u20DD";
        var parts = List.of(AccusedCopyController.anySpacing("red van near \"the\" gate"));
        // characters above those ranges are characters like any other and stay
        assertThat(AccusedCopyController.cut("\uFF01 " + typed + " \uDB80\uDC00", parts)).isEqualTo("\uFF01 [withheld] \uDB80\uDC00");
    }

    @Test
    void aPartIsCountedAsAPersonReadsItAndAReasonOfBlanksIsNoReason() throws Exception {
        String faces = "😀".repeat(5), blanks = " ".repeat(12), hidden = "van‍‍‍‍‍‍‍";
        UUID s = statement(fir, witness, faces + " " + hidden + " stood there that evening.");
        for (String thin : new String[] {faces, hidden})
            ask(io, s, thin).andExpect(status().isBadRequest()).andExpect(status().reason("Copy at least 10 characters of the statement."));
        for (String reason : new String[] {blanks, faces})
            call(post(url("/exclusions")), io, Map.of("statementId", s, "passage", "stood there that evening", "ground", "not_relevant", "reason", reason))
                    .andExpect(status().isBadRequest()).andExpect(status().reason("Give a reason of at least 10 characters."));
        String id = asked(s, "stood there that evening");
        takeBack(io, id, blanks).andExpect(status().isBadRequest()).andExpect(status().reason("Give a reason of at least 10 characters."));
        assertThat(db.sql("select count(*) from statement_exclusion_withdrawal").query(Long.class).single()).isZero();
    }

    @Test
    void theOfficerIsToldWhenAStatementWithItsOwnPartAlsoHeldAnothers() throws Exception {
        String other = "The fictional lamp was already broken.";
        UUID first = statement(fir, witness, SAID + " " + other);
        UUID second = statement(fir, person(fir, "witness", "W2", "Fictional Witness Two", false), other + " Nothing else.");
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        asked(first, PART);
        assertThat(read("/copies/" + accused, io).get("alsoWithheldIn")).isEmpty();
        asked(second, other);
        var copy = read("/copies/" + accused, io);
        assertThat(copy.get("alsoWithheldIn").toString()).isEqualTo("[\"W1\"]");
        assertThat(copy.get("statements").toString()).doesNotContain("lamp").doesNotContain("Quill");
    }

    @Test
    void whatIsRecordedAfterTheSignatureIsNotInACopyOfThatReport() throws Exception {
        UUID second = person(fir, "accused", "A2", "Fictional Accused Two", false);
        statement(fir, witness, SAID);
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        // a section given at registration and one added before the signature: both are the report's
        db.sql("insert into fir_section (fir_id, act, section) values (?,'IT Act','66D')").param(fir).update();
        db.sql("insert into fir_section (fir_id, act, section, added_at, reason, chosen_by) values (?,'IT Act','66E', '2026-10-02T10:00:00Z', 'Fictional earlier reason.', ?)")
                .params(fir, ioId).update();
        var before = read("/copies/" + accused, io);

        // further investigation: all of it goes with a further report (BNSS 193(9)), not into the copy of this one
        db.sql("insert into fir_section (fir_id, act, section, added_at, reason, chosen_by) values (?,'IT Act','66C', clock_timestamp(), 'Fictional later reason.', ?)")
                .params(fir, ioId).update();
        statement(fir, person(fir, "witness", "W9", "Fictional Later Witness", false), "A fictional statement recorded after the report was signed.");
        UUID item = db.sql("""
                insert into evidence_item (fir_id, label, description, kind, seized_at, seizure_memo, sha256)
                values (?,'1/E-LATE','Fictional later phone','electronic', clock_timestamp(),'Fictional memo',?) returning id""")
                .params(fir, "a".repeat(64)).query(UUID.class).single();
        db.sql("insert into custody_event (item_id, at, handed_by, received_by, location, purpose, seal_intact) values (?, clock_timestamp(), 'Fictional A', 'Fictional B', 'Fictional later shelf', 'Fictional', true)")
                .param(item).update();
        db.sql("""
                insert into notice (fir_id, kind, addressee, items_requested, body, status, signed_by, issued_at)
                values (?,'BNSS_94','Fictional Later Bank', array['Fictional item'], 'Fictional demand.', 'sent', ?, clock_timestamp())""")
                .params(fir, ioId).update();
        db.sql("insert into expert_request (fir_id, kind, subject, sent_to, sent_on, recorded_by) values (?,'forensic','Fictional later subject','Fictional Later Lab', current_date, ?)")
                .params(fir, ioId).update();
        db.sql("""
                insert into arrest (person_id, arrested_at, place, grounds, informed_name, arresting_officer, max_punishment)
                values (?, clock_timestamp(), 'Fictional later place', array['Fictional ground'], 'Fictional relative', ?, 'less_than_10_years')""")
                .params(second, ioId).update();

        var copy = read("/copies/" + accused, io);
        assertThat(copy.get("report").get("head").get("sections").asText()).isEqualTo("IT Act 66D, IT Act 66E");
        assertThat(copy.get("fir").get("head").get("later_sections").asInt()).isEqualTo(1);
        assertThat(copy.get("enclosures")).isEqualTo(before.get("enclosures"));
        assertThat(copy.get("report").get("property")).isEmpty();
        assertThat(copy.get("report").get("custody")).isEmpty();
        // the witness added later is still a person of the case (no time is kept for that), with no statement in this report
        for (var p : copy.get("report").get("people")) {
            assertThat(p.get("arrested_at").isNull()).isTrue();
            if (p.get("label").asText().equals("W9")) assertThat(p.get("has_statement").asBoolean()).isFalse();
        }
        assertThat(copy.get("statements")).hasSize(1);
        assertThat(copy.toString()).doesNotContain("recorded after").doesNotContain("Later Bank").doesNotContain("later shelf").doesNotContain("later place")
                .doesNotContain("later phone").doesNotContain("66C").doesNotContain("1/E-LATE");
        // the paper for the court shows the case as it stands
        assertThat(read("/print", io).toString()).contains("66C", "1/E-LATE", "Fictional Later Bank");
    }

    @Test
    void aPaperCompletedAfterTheSignatureStaysAsItStoodInTheCopy() throws Exception {   // weekly review 5 Dec 2026: the index showed today's state
        UUID notice = db.sql("""
                insert into notice (fir_id, kind, addressee, items_requested, body, status, signed_by, issued_at)
                values (?,'BNSS_94','Fictional Bank', array['Fictional statement'], 'Fictional demand.', 'sent', ?, '2026-10-02T10:00:00Z') returning id""")
                .params(fir, ioId).query(UUID.class).single();
        UUID answered = db.sql("""
                insert into notice (fir_id, kind, addressee, items_requested, body, status, signed_by, issued_at)
                values (?,'BNSS_94','Fictional Telecom', array['Fictional CAF', 'Fictional CDR'], 'Fictional demand.', 'reply_incomplete', ?, '2026-10-02T10:00:00Z') returning id""")
                .params(fir, ioId).query(UUID.class).single();
        db.sql("insert into notice_reply (notice_id, received_at, channel, checks) values (?, '2026-10-03T10:00:00Z', 'email', '[]')").param(answered).update();
        UUID item = db.sql("""
                insert into evidence_item (fir_id, label, description, kind, seized_at, seizure_memo, sha256)
                values (?,'1/E-01','Fictional phone','electronic','2026-10-02T10:00:00Z','Fictional memo',?) returning id""")
                .params(fir, "a".repeat(64)).query(UUID.class).single();
        String cert = "insert into certificate_63_4 (item_id, part, signer_name, device_type, hash_algo, hash_value, signed_at, place) values (?, ?, 'Fictional Signer', 'mobile phone', 'SHA256', ?, %s, 'Fictional Station')";
        db.sql(cert.formatted("'2026-10-03T05:00Z'")).params(item, "A", "a".repeat(64)).update();
        UUID search = db.sql("""
                with s as (insert into search_seizure (fir_id, place, grounds, started_at, ended_at, no_witness_reason, recorded_by)
                           values (?,'Fictional House','Fictional grounds for the search','2026-10-02T05:00:00Z','2026-10-02T06:00:00Z','No witness could be had in time',?) returning id, fir_id),
                     r as (insert into search_recording (search_id, fir_id, sha256, seconds) select id, fir_id, repeat('c', 64), 60 from s)
                select id from s""").params(fir, ioId).query(UUID.class).single();
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        var before = read("/copies/" + accused, io).get("enclosures");
        assertThat(texts(before, "state")).contains("wait", "missing").doesNotContain("ok_later");

        // after the signature: both replies complete, part B signed, the recording sent to the Magistrate
        db.sql("insert into notice_reply (notice_id, received_at, channel, checks) values (?, clock_timestamp(), 'email', '[]')").param(notice).update();
        db.sql("insert into notice_reply (notice_id, received_at, channel, checks) values (?, clock_timestamp(), 'email', '[]')").param(answered).update();
        db.sql("update notice set status = 'complete' where id in (?, ?)").params(notice, answered).update();
        db.sql(cert.formatted("clock_timestamp()")).params(item, "B", "a".repeat(64)).update();
        db.sql("insert into search_forward (search_id, fir_id, forwarded_on, forwarded_to, recorded_by) values (?, ?, ist_date(now()), 'Fictional Magistrate', ?)")
                .params(search, fir, ioId).update();

        assertThat(read("/copies/" + accused, io).get("enclosures")).isEqualTo(before);
        var now = read("/print", io).get("enclosures");   // the court's paper shows the case as it stands
        assertThat(StreamSupport.stream(now.spliterator(), false).filter(e -> !e.get("kind").asText().equals("fir")
                && !e.get("kind").asText().equals("exclusion_note")).map(e -> e.get("state").asText())).containsOnly("ok");
        var lines = StreamSupport.stream(before.spliterator(), false).map(e -> e.get("kind").asText() + "|" + e.get("detail").asText() + "|" + e.get("state").asText() + "|" + e.get("note").asText()).toList();
        assertThat(lines).contains("notice|Fictional Bank|wait|no_reply", "notice|Fictional Telecom|wait|reply_incomplete",
                "certificate|null|missing|part_b", "search_memo|null|wait|recording_not_sent");
    }

    @Test
    void aReplyOrCertificatePutOnRecordAfterTheSignatureButDatedBeforeItStaysOutOfTheCopy() throws Exception {   // breaker 5 Dec 2026
        UUID notice = db.sql("""
                insert into notice (fir_id, kind, addressee, items_requested, body, status, signed_by, issued_at)
                values (?,'BNSS_94','Fictional Bank', array['Fictional statement'], 'Fictional demand.', 'sent', ?, '2026-10-02T10:00:00Z') returning id""")
                .params(fir, ioId).query(UUID.class).single();
        UUID item = db.sql("""
                insert into evidence_item (fir_id, label, description, kind, seized_at, seizure_memo, sha256)
                values (?,'1/E-01','Fictional phone','electronic','2026-10-02T10:00:00Z','Fictional memo',?) returning id""")
                .params(fir, "a".repeat(64)).query(UUID.class).single();
        String cert = "insert into certificate_63_4 (item_id, part, signer_name, device_type, hash_algo, hash_value, signed_at, place) values (?, ?, 'Fictional Signer', 'mobile phone', 'SHA256', ?, '2026-10-03T05:00Z', 'Fictional Station')";
        db.sql(cert).params(item, "A", "a".repeat(64)).update();
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        var before = read("/copies/" + accused, io).get("enclosures");

        // put on record after the signature, each dated days before it
        db.sql("insert into notice_reply (notice_id, received_at, channel, checks) values (?, '2026-10-04T10:00:00Z', 'email', '[]')").param(notice).update();
        db.sql("update notice set status = 'complete' where id = ?").param(notice).update();
        db.sql(cert).params(item, "B", "a".repeat(64)).update();

        assertThat(read("/copies/" + accused, io).get("enclosures")).isEqualTo(before);
        var lines = StreamSupport.stream(before.spliterator(), false).map(e -> e.get("kind").asText() + "|" + e.get("state").asText() + "|" + e.get("note").asText()).toList();
        assertThat(lines).contains("notice|wait|no_reply", "certificate|missing|part_b");
        assertThat(texts(read("/print", io).get("enclosures"), "state")).doesNotContain("wait", "missing");   // the court's paper: as it stands
    }

    @Test
    void aNoticeCompleteAtTheSignatureStaysCompleteInTheCopyAfterALaterReply() throws Exception {   // reviewer 6 Dec 2026
        String notice = """
                insert into notice (fir_id, kind, addressee, items_requested, body, status, signed_by, issued_at)
                values (?,?,?, ?::text[], 'Fictional demand.', 'complete', ?, '2026-10-02T10:00:00Z') returning id""";
        UUID withItems = db.sql(notice).params(fir, "BNSS_94", "Fictional Bank", "{\"Fictional statement\"}", ioId).query(UUID.class).single();
        UUID noItems = db.sql(notice).params(fir, "follow_up", "Fictional Telecom", "{}", ioId).query(UUID.class).single();
        String reply = "insert into notice_reply (notice_id, received_at, channel, checks) values (?, %s, 'email', ?::jsonb)";
        db.sql(reply.formatted("'2026-10-03T10:00:00Z'")).params(withItems, "[{\"item\": \"Fictional statement\", \"present\": true}]").update();
        db.sql(reply.formatted("'2026-10-03T10:00:00Z'")).params(noItems, "[{\"item\": \"Fictional CAF\", \"present\": true}]").update();
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        var before = read("/copies/" + accused, io).get("enclosures");
        var lines = StreamSupport.stream(before.spliterator(), false).filter(e -> e.get("kind").asText().equals("notice"))
                .map(e -> e.get("detail").asText() + "|" + e.get("state").asText()).toList();
        assertThat(lines).containsExactlyInAnyOrder("Fictional Bank|ok", "Fictional Telecom|ok");

        // a supplementary reply to each, after the signature, with nothing ticked present
        db.sql(reply.formatted("clock_timestamp()")).params(withItems, "[{\"item\": \"Fictional statement\", \"present\": false}]").update();
        db.sql(reply.formatted("clock_timestamp()")).params(noItems, "[]").update();
        assertThat(read("/copies/" + accused, io).get("enclosures")).isEqualTo(before);
    }

    @Test
    void aNoticeCompletedOnlyAfterTheSignatureStillWaitsInTheCopy() throws Exception {   // reviewer 6 Dec 2026: the other side of the rule above
        UUID n = db.sql("""
                insert into notice (fir_id, kind, addressee, items_requested, body, status, signed_by, issued_at)
                values (?,'BNSS_94','Fictional Bank', array['Fictional statement', 'Fictional KYC'], 'Fictional demand.', 'reply_incomplete', ?, '2026-10-02T10:00:00Z') returning id""")
                .params(fir, ioId).query(UUID.class).single();
        db.sql("insert into notice_reply (notice_id, received_at, channel, checks) values (?, '2026-10-03T10:00:00Z', 'email', ?::jsonb)")
                .params(n, "[{\"item\": \"Fictional statement\", \"present\": true}]").update();
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        var before = read("/copies/" + accused, io).get("enclosures");
        db.sql("insert into notice_reply (notice_id, received_at, channel, checks) values (?, clock_timestamp(), 'email', ?::jsonb)")
                .params(n, "[{\"item\": \"Fictional KYC\", \"present\": true}]").update();
        db.sql("update notice set status = 'complete' where id = ?").param(n).update();
        var after = read("/copies/" + accused, io).get("enclosures");
        assertThat(after).isEqualTo(before);
        assertThat(StreamSupport.stream(after.spliterator(), false).filter(e -> e.get("kind").asText().equals("notice"))
                .map(e -> e.get("state").asText() + "|" + e.get("note").asText()).toList()).containsExactly("wait|reply_incomplete");
    }

    @Test
    void theMissingMedicalReportLineIsAlsoAsAtTheSignature() throws Exception {
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        String added = "insert into fir_section (fir_id, act, section, added_at, reason, chosen_by) values (?,'BNS','64', ?::timestamptz, 'Fictional reason.', ?)";
        // a section added after the signature does not put a line about it into the copy of this report
        db.sql(added).params(fir, "2099-01-01T00:00:00Z", ioId).update();
        assertThat(texts(read("/copies/" + accused, io).get("enclosures"), "kind")).doesNotContain("medical_report");
        // a section of the report with no medical report then: still said so, though one came in after the signature
        db.sql(added.replace("'64'", "'65'")).params(fir, "2026-10-02T10:00:00Z", ioId).update();
        UUID request = db.sql("insert into expert_request (fir_id, kind, subject, sent_to, sent_on, recorded_by, recorded_at) values (?,'medical','Fictional examination','Fictional Hospital', '2026-10-02', ?, '2026-10-02T11:00:00Z') returning id")
                .params(fir, ioId).query(UUID.class).single();
        db.sql("insert into expert_request_step (request_id, fir_id, status, on_date, recorded_by) values (?,?,'report_received', current_date, ?)")
                .params(request, fir, ioId).update();
        assertThat(texts(read("/copies/" + accused, io).get("enclosures"), "kind")).contains("medical_report", "expert_medical");
        var line = StreamSupport.stream(read("/copies/" + accused, io).get("enclosures").spliterator(), false)
                .filter(e -> e.get("kind").asText().equals("expert_medical")).findFirst().orElseThrow();
        assertThat(line.get("state").asText()).isEqualTo("wait");
        assertThat(texts(read("/print", io).get("enclosures"), "kind")).doesNotContain("medical_report");
    }

    @Test
    void whatWasOnRecordWhenTheReportWasSignedIsInTheCopy() throws Exception {
        statement(fir, witness, SAID);
        UUID item = db.sql("""
                insert into evidence_item (fir_id, label, description, kind, seized_at, seizure_memo, sha256)
                values (?,'1/E-01','Fictional phone','electronic','2026-10-02T10:00:00Z','Fictional memo',?) returning id""")
                .params(fir, "a".repeat(64)).query(UUID.class).single();
        db.sql("insert into custody_event (item_id, at, handed_by, received_by, location, purpose, seal_intact) values (?, '2026-10-03T10:00:00Z', 'Fictional A', 'Fictional B', 'Fictional shelf', 'Fictional', true)")
                .param(item).update();
        db.sql("""
                insert into arrest (person_id, arrested_at, place, grounds, informed_name, arresting_officer, max_punishment, first_remand_on, remand_recorded_by, remand_recorded_at)
                values (?, '2026-10-02T10:00:00Z', 'Fictional place', array['Fictional ground'], 'Fictional relative', ?, 'less_than_10_years', '2026-10-03', ?, '2026-10-03T10:00:00Z')""")
                .params(accused, ioId, ioId).update();
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        // a hand-over after the signature: the item stays in the copy, that move does not
        db.sql("insert into custody_event (item_id, at, handed_by, received_by, location, purpose, seal_intact) values (?, clock_timestamp(), 'Fictional B', 'Fictional C', 'Fictional court room', 'Fictional', true)")
                .param(item).update();
        var paper = read("/copies/" + accused, io).get("report");
        assertThat(texts(paper.get("property"), "label")).containsExactly("1/E-01");
        assertThat(texts(paper.get("custody"), "location")).containsExactly("Fictional shelf");
        var a1 = StreamSupport.stream(paper.get("people").spliterator(), false).filter(p -> p.get("label").asText().equals("A1")).findFirst().orElseThrow();
        assertThat(a1.get("arrested_at").isNull()).isFalse();
        assertThat(a1.get("first_remand_on").asText()).startsWith("2026-10-03");
    }

    @Test
    void anArrestASeizureOrAHandOverPutOnRecordAfterTheSignatureButDatedBeforeItStaysOutOfTheCopy() throws Exception {   // breaker 5 Dec 2026, open risk 1
        UUID kept = db.sql("""
                insert into evidence_item (fir_id, label, description, kind, seized_at, seizure_memo, sha256)
                values (?,'1/E-01','Fictional phone','electronic','2026-10-02T10:00:00Z','Fictional memo',?) returning id""")
                .params(fir, "a".repeat(64)).query(UUID.class).single();
        db.sql("insert into custody_event (item_id, at, handed_by, received_by, location, purpose, seal_intact) values (?, '2026-10-03T10:00:00Z', 'Fictional A', 'Fictional B', 'Fictional shelf', 'Fictional', true)")
                .param(kept).update();
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        var before = read("/copies/" + accused, io);

        // put on record after the signature, each dated days before it
        UUID late = db.sql("""
                insert into evidence_item (fir_id, label, description, kind, seized_at, seizure_memo, sha256)
                values (?,'1/E-02','Fictional backdated tablet','electronic','2026-10-02T11:00:00Z','Fictional memo',?) returning id""")
                .params(fir, "b".repeat(64)).query(UUID.class).single();
        db.sql("insert into custody_event (item_id, at, handed_by, received_by, location, purpose, seal_intact) values (?, '2026-10-04T10:00:00Z', 'Fictional B', 'Fictional C', 'Fictional backdated lab', 'Fictional', true)")
                .param(kept).update();
        db.sql("insert into custody_event (item_id, at, handed_by, received_by, location, purpose, seal_intact) values (?, '2026-10-04T10:00:00Z', 'Fictional B', 'Fictional C', 'Fictional backdated room', 'Fictional', true)")
                .param(late).update();
        db.sql("""
                insert into arrest (person_id, arrested_at, place, grounds, informed_name, arresting_officer, max_punishment, first_remand_on, remand_recorded_by, remand_recorded_at)
                values (?, '2026-10-02T10:00:00Z', 'Fictional backdated place', array['Fictional ground'], 'Fictional relative', ?, 'less_than_10_years', '2026-10-03', ?, clock_timestamp())""")
                .params(accused, ioId, ioId).update();

        var copy = read("/copies/" + accused, io);
        assertThat(copy.get("enclosures")).isEqualTo(before.get("enclosures"));
        assertThat(copy.get("report").get("property")).isEqualTo(before.get("report").get("property"));
        assertThat(copy.get("report").get("custody")).isEqualTo(before.get("report").get("custody"));
        assertThat(copy.get("report").get("people")).isEqualTo(before.get("report").get("people"));
        assertThat(copy.toString()).doesNotContain("backdated").doesNotContain("1/E-02");
        // the court's paper shows the case as it stands
        var now = read("/print", io);
        assertThat(texts(now.get("property"), "label")).containsExactly("1/E-01", "1/E-02");
        assertThat(texts(now.get("custody"), "location")).contains("Fictional backdated lab", "Fictional backdated room");
        assertThat(texts(now.get("enclosures"), "kind")).contains("arrest_memo");
    }

    @Test
    void aDraftNoticeSentAfterTheSignatureButDatedBeforeItStaysOutOfTheCopy() throws Exception {   // weekly review 12 Dec 2026
        UUID draft = db.sql("""
                insert into notice (fir_id, kind, addressee, items_requested, body, status)
                values (?,'BNSS_94','Fictional Late Bank', array['Fictional statement'], 'Fictional demand.', 'draft') returning id""").param(fir).query(UUID.class).single();
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        var before = read("/copies/" + accused, io);
        call(post("/api/firs/" + fir + "/notices/" + draft + "/send"), io, "{\"issuedAt\":\"2026-10-05T10:00:00Z\"}").andExpect(status().isNoContent());
        var copy = read("/copies/" + accused, io);
        assertThat(copy.get("enclosures")).isEqualTo(before.get("enclosures"));
        assertThat(copy.toString()).doesNotContain("Late Bank");
        assertThat(read("/print", io).toString()).contains("Fictional Late Bank");   // the court's paper shows the case as it stands
    }

    @Test
    void aNoticeSentBeforeTheSignatureIsInTheCopy() throws Exception {   // the other side of the rule above
        UUID draft = db.sql("""
                insert into notice (fir_id, kind, addressee, items_requested, body, status)
                values (?,'BNSS_94','Fictional Early Bank', array['Fictional statement'], 'Fictional demand.', 'draft') returning id""").param(fir).query(UUID.class).single();
        call(post("/api/firs/" + fir + "/notices/" + draft + "/send"), io, "{\"issuedAt\":\"2026-10-05T10:00:00Z\"}").andExpect(status().isNoContent());
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        assertThat(read("/copies/" + accused, io).toString()).contains("Fictional Early Bank");
    }

    @Test
    void theCopyNamesTheInvestigatingOfficerAtTheSignatureNotOneAssignedLater() throws Exception {   // weekly review 12 Dec 2026
        db.sql("update app_user set full_name = 'Fictional First IO' where id = ?").param(ioId).update();
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        UUID later = user(station, "io");
        db.sql("update app_user set full_name = 'Fictional Later IO' where id = ?").param(later).update();
        // the case's only assignment row comes after the signing (an FIR loaded with its IO has none before)
        db.sql("insert into fir_io_assignment (fir_id, from_io, to_io, assigned_by, reason, at) values (?,?,?,?,'Fictional transfer of the officer', clock_timestamp())")
                .params(fir, ioId, later, shoId).update();
        db.sql("update fir set io_id = ? where id = ?").params(later, fir).update();
        assertThat(read("/copies/" + accused, sho).get("report").get("head").get("io_name").asText()).isEqualTo("Fictional First IO");
        assertThat(read("/print", sho).get("head").get("io_name").asText()).isEqualTo("Fictional Later IO");
        // with an assignment before the signing too, the newest by then names the officer
        db.sql("insert into fir_io_assignment (fir_id, to_io, assigned_by, at) values (?,?,?, '2026-10-01T10:00:00Z')").params(fir, ioId, shoId).update();
        assertThat(read("/copies/" + accused, sho).get("report").get("head").get("io_name").asText()).isEqualTo("Fictional First IO");
    }

    @Test
    void aCaseWithNoOfficerAtTheSignatureNamesNoneInTheCopyThoughOneWasAssignedLater() throws Exception {   // breaker 12 Dec 2026
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        UUID later = user(station, "io");
        db.sql("update app_user set full_name = 'Fictional Later IO' where id = ?").param(later).update();
        // the first assignment after the signing came from no officer: there was none at the signing
        db.sql("insert into fir_io_assignment (fir_id, from_io, to_io, assigned_by, reason, at) values (?,null,?,?,'Fictional first assignment', clock_timestamp())")
                .params(fir, later, shoId).update();
        db.sql("update fir set io_id = ? where id = ?").params(later, fir).update();
        assertThat(read("/copies/" + accused, sho).get("report").get("head").get("io_name").isNull()).isTrue();
        assertThat(read("/print", sho).get("head").get("io_name").asText()).isEqualTo("Fictional Later IO");
    }

    @Test
    void aNoticeLoadedFromTheOldRegisterAfterTheSignatureButIssuedBeforeItStaysOutOfTheCopy() throws Exception {   // reviewer 7 Dec 2026
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        var before = read("/copies/" + accused, io);
        // a load of old notices approved after the signing: the notice is dated days before it, but was put on record at the approval
        UUID batch = db.sql("""
                insert into import_batch (station_id, entity, profile, filename, file_sha256, complaint_language, rows_total, created_by, status, approved_by, approved_at)
                values (?, 'notice', 'Fictional profile', 'fictional-notices.csv', ?, 'en', 1, ?, 'imported', ?, clock_timestamp()) returning id""")
                .params(station, "c".repeat(64), shoId, shoId).query(UUID.class).single();
        db.sql("""
                insert into notice (fir_id, kind, addressee, items_requested, body, status, issued_at, import_batch_id)
                values (?,'BNSS_94','Fictional Loaded Bank', array['Fictional statement'], 'Fictional demand.', 'sent', '2026-10-05T10:00:00Z', ?)""")
                .params(fir, batch).update();

        var copy = read("/copies/" + accused, io);
        assertThat(copy.get("enclosures")).isEqualTo(before.get("enclosures"));
        assertThat(copy.toString()).doesNotContain("Loaded Bank");
        // the court's paper shows the case as it stands
        assertThat(read("/print", io).toString()).contains("Fictional Loaded Bank");
    }

    @Test
    void aChargesheetCorrectedAfterTheSignatureLeavesTheCopysPeopleAndCourtAsTheyStood() throws Exception {   // builder 7 Dec 2026
        UUID second = person(fir, "accused", "A2", "Fictional Accused Two", false);
        UUID first = db.sql("insert into chargesheet (fir_id, filed_on, court, report_no, recorded_by) values (?, '2026-10-10', 'Fictional First Court', 'CS-1', ?) returning id")
                .params(fir, ioId).query(UUID.class).single();
        db.sql("insert into chargesheet_accused (chargesheet_id, person_id) values (?,?)").params(first, accused).update();
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");

        // a correction filed afterwards names both accused and another court
        UUID later = db.sql("""
                insert into chargesheet (fir_id, filed_on, court, report_no, recorded_by, supersedes, correction_reason, recorded_at)
                values (?, '2026-10-20', 'Fictional Later Court', 'CS-1A', ?, ?, 'Fictional reason for the correction.', clock_timestamp()) returning id""")
                .params(fir, ioId, first).query(UUID.class).single();
        db.sql("insert into chargesheet_accused (chargesheet_id, person_id) values (?,?)").params(later, accused).update();
        db.sql("insert into chargesheet_accused (chargesheet_id, person_id) values (?,?)").params(later, second).update();

        var copy = read("/copies/" + accused, io).get("report");
        assertThat(sentUp(copy, "A1")).isTrue();
        assertThat(sentUp(copy, "A2")).isFalse();
        assertThat(copy.get("head").get("court").asText()).isEqualTo("Fictional First Court");
        // the court's own paper shows the case as it stands
        var now = read("/print", io);
        assertThat(sentUp(now, "A2")).isTrue();
        assertThat(now.get("head").get("court").asText()).isEqualTo("Fictional Later Court");
    }

    @Test
    void aChainOfCorrectionsIsReadAtTheSignatureNewestBeforeItWinsAndALaterOneStaysOut() throws Exception {   // breaker 8 Dec 2026: c1, c2 before the signing, c3 after
        UUID second = person(fir, "accused", "A2", "Fictional Accused Two", false);
        UUID c1 = db.sql("insert into chargesheet (fir_id, filed_on, court, report_no, recorded_by) values (?, '2026-10-10', 'Court One', 'CS-1', ?) returning id")
                .params(fir, ioId).query(UUID.class).single();
        db.sql("insert into chargesheet_accused (chargesheet_id, person_id) values (?,?)").params(c1, accused).update();
        UUID c2 = db.sql("""
                insert into chargesheet (fir_id, filed_on, court, report_no, recorded_by, supersedes, correction_reason, recorded_at)
                values (?, '2026-10-12', 'Court Two', 'CS-1A', ?, ?, 'Fictional reason for the correction.', clock_timestamp()) returning id""").params(fir, ioId, c1).query(UUID.class).single();
        db.sql("insert into chargesheet_accused (chargesheet_id, person_id) values (?,?)").params(c2, accused).update();
        db.sql("insert into chargesheet_accused (chargesheet_id, person_id) values (?,?)").params(c2, second).update();
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        UUID c3 = db.sql("""
                insert into chargesheet (fir_id, filed_on, court, report_no, recorded_by, supersedes, correction_reason, recorded_at)
                values (?, '2026-10-20', 'Court Three', 'CS-1B', ?, ?, 'Fictional second reason.', clock_timestamp()) returning id""").params(fir, ioId, c2).query(UUID.class).single();
        db.sql("insert into chargesheet_accused (chargesheet_id, person_id) values (?,?)").params(c3, accused).update();
        var copy = read("/copies/" + accused, io).get("report");
        assertThat(sentUp(copy, "A1")).isTrue();
        assertThat(sentUp(copy, "A2")).isTrue();     // c2 names both; c1 alone would not
        assertThat(copy.get("head").get("court").asText()).isEqualTo("Court Two");
        var now = read("/print", io);
        assertThat(sentUp(now, "A2")).isFalse();     // c3, the one in force now, names A1 only
        assertThat(now.get("head").get("court").asText()).isEqualTo("Court Three");
    }

    @Test
    void aFirstChargesheetFiledAfterTheSignatureIsStillReadAsBefore() throws Exception {   // builder 7 Dec 2026: the usual order, report signed then filed
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        UUID cs = db.sql("insert into chargesheet (fir_id, filed_on, court, report_no, recorded_by) values (?, '2026-10-10', 'Fictional First Court', 'CS-1', ?) returning id")
                .params(fir, ioId).query(UUID.class).single();
        db.sql("insert into chargesheet_accused (chargesheet_id, person_id) values (?,?)").params(cs, accused).update();
        var copy = read("/copies/" + accused, io).get("report");
        assertThat(sentUp(copy, "A1")).isTrue();
        assertThat(copy.get("head").get("court").asText()).isEqualTo("Fictional First Court");
    }

    @Test
    void aSupplementaryChargesheetRecordedAfterTheSignatureStaysOutOfTheCopy() throws Exception {   // reviewer 8 Dec 2026: a supplementary one is a new chargesheet, not a correction
        UUID second = person(fir, "accused", "A2", "Fictional Accused Two", false);
        original("Court One", "CS-1", accused);
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        original("Court Two", "CS-2", second);
        var copy = read("/copies/" + accused, io).get("report");
        assertThat(sentUp(copy, "A2")).isFalse();
        assertThat(copy.get("head").get("court").asText()).isEqualTo("Court One");
        assertThat(sentUp(read("/print", io), "A2")).isTrue();
    }

    @Test
    void whenTheReportIsSignedBeforeFilingOnlyTheFirstFilingIsReadNotALaterSupplementaryOne() throws Exception {   // reviewer 8 Dec 2026
        UUID second = person(fir, "accused", "A2", "Fictional Accused Two", false);
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        original("Court One", "CS-1", accused);
        original("Court Two", "CS-2", second);
        var copy = read("/copies/" + accused, io).get("report");
        assertThat(sentUp(copy, "A1")).isTrue();
        assertThat(sentUp(copy, "A2")).isFalse();
        assertThat(copy.get("head").get("court").asText()).isEqualTo("Court One");
    }

    private void original(String court, String reportNo, UUID named) {
        UUID cs = db.sql("insert into chargesheet (fir_id, filed_on, court, report_no, recorded_by, recorded_at) values (?, '2026-10-10', ?, ?, ?, clock_timestamp()) returning id")
                .params(fir, court, reportNo, ioId).query(UUID.class).single();
        db.sql("insert into chargesheet_accused (chargesheet_id, person_id) values (?,?)").params(cs, named).update();
    }

    private static boolean sentUp(JsonNode paper, String label) {
        for (JsonNode p : paper.get("people")) if (label.equals(p.path("label").asText())) return p.get("sent_up").asBoolean();
        throw new AssertionError("no person " + label);
    }

    @Test
    void aNoticeLoadedBeforeTheSignatureIsInTheCopy() throws Exception {   // reviewer 7 Dec 2026: the other side of the rule above
        UUID batch = db.sql("""
                insert into import_batch (station_id, entity, profile, filename, file_sha256, complaint_language, rows_total, created_by, status, approved_by, approved_at)
                values (?, 'notice', 'Fictional profile', 'fictional-notices.csv', ?, 'en', 1, ?, 'imported', ?, clock_timestamp()) returning id""")
                .params(station, "d".repeat(64), shoId, shoId).query(UUID.class).single();
        db.sql("""
                insert into notice (fir_id, kind, addressee, items_requested, body, status, issued_at, import_batch_id)
                values (?,'BNSS_94','Fictional Earlier Loaded Bank', array['Fictional statement'], 'Fictional demand.', 'sent', '2026-10-05T10:00:00Z', ?)""")
                .params(fir, batch).update();
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        assertThat(read("/copies/" + accused, io).toString()).contains("Fictional Earlier Loaded Bank");
    }

    static List<String> arrests(JsonNode people) {
        return StreamSupport.stream(people.spliterator(), false).filter(p -> p.get("role").asText().equals("accused"))
                .map(p -> p.get("label").asText() + "|" + p.get("arrested_at").asText().substring(0, 13) + "|" + p.get("first_remand_on").asText() + "|" + p.get("released_on").asText())
                .toList();
    }

    @Test
    void anArrestStandsInTheCopyAsItWasOnRecordAtTheSignature() throws Exception {   // weekly review 5 Dec 2026, open risk: a correction after the signing showed
        UUID arrest = db.sql("""
                insert into arrest (person_id, arrested_at, place, grounds, informed_name, arresting_officer, max_punishment, first_remand_on, remand_recorded_by, remand_recorded_at)
                values (?, '2026-10-02T10:00:00Z', 'Fictional place', array['Fictional ground'], 'Fictional relative', ?, 'less_than_10_years', '2026-10-03', ?, '2026-10-03T10:00:00Z') returning id""")
                .params(accused, ioId, ioId).query(UUID.class).single();
        UUID other = person(fir, "accused", "A2", "Fictional Accused Two", false);
        UUID second = db.sql("""
                insert into arrest (person_id, arrested_at, place, grounds, informed_name, arresting_officer, max_punishment)
                values (?, '2026-10-02T12:00:00Z', 'Fictional place', array['Fictional ground'], 'Fictional relative', ?, 'less_than_10_years') returning id""")
                .params(other, ioId).query(UUID.class).single();
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        var before = read("/copies/" + accused, io);

        // after the signature: the time corrected, the remand corrected with a release, and the second accused remanded and released
        db.sql("insert into arrest_time_correction (arrest_id, arrested_at, reason, recorded_by) values (?, '2026-10-02T08:00:00Z', 'Fictional later reason.', ?)")
                .params(arrest, ioId).update();
        db.sql("insert into arrest_correction (arrest_id, first_remand_on, max_punishment, released_on, release_basis, reason, recorded_by) values (?, '2026-10-02', 'life', '2026-10-05', 'bail', 'Fictional later reason.', ?)")
                .params(arrest, ioId).update();
        db.sql("update arrest set first_remand_on = '2026-10-03', remand_recorded_by = ?, remand_recorded_at = clock_timestamp() where id = ?").params(ioId, second).update();
        db.sql("update arrest set released_on = '2026-10-04', release_basis = 'bail', release_recorded_by = ?, release_recorded_at = clock_timestamp() where id = ?").params(ioId, second).update();

        var copy = read("/copies/" + accused, io);
        assertThat(copy.get("report").get("people")).isEqualTo(before.get("report").get("people"));
        assertThat(copy.get("enclosures")).isEqualTo(before.get("enclosures"));
        assertThat(arrests(copy.get("report").get("people"))).containsExactly("A1|2026-10-02T10|2026-10-03|null", "A2|2026-10-02T12|null|null");
        // the court's paper: as it stands
        assertThat(arrests(read("/print", io).get("people"))).containsExactly("A1|2026-10-02T08|2026-10-02|2026-10-05", "A2|2026-10-02T12|2026-10-03|2026-10-04");
    }

    ResultActions give(String who, UUID person, String to, Object on) throws Exception {
        return call(post(url("/given")), who, Map.of("personId", person, "to", to, "on", String.valueOf(on)));
    }

    ResultActions give(String to, boolean translations) throws Exception {
        return call(post(url("/given")), io, Map.of("personId", accused, "to", to, "on", today().toString(), "translations", translations));
    }

    String given(UUID person, String to, Object on) throws Exception {
        return json.readTree(give(io, person, to, on).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText();
    }

    ResultActions ungive(String who, String id, String reason) throws Exception {
        return call(post(url("/given/" + id + "/withdraw")), who, Map.of("reason", reason));
    }

    LocalDate today() {
        return LocalDate.now(ZoneId.of("Asia/Kolkata"));
    }

    @Test
    void aCopyGivenIsRecordedFromTheSignedReportListedAndTakenBack() throws Exception {
        assertThat(read("/exclusions", io).get("given")).isEmpty();
        assertThat(read("/exclusions", io).get("signedOn").isNull()).isTrue();
        give(io, accused, "court", today()).andExpect(status().isConflict())
                .andExpect(status().reason("A copy is recorded once the final report is signed."));
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        assertThat(read("/exclusions", io).get("signedOn").asText()).isEqualTo(today().toString());
        String id = given(accused, "court", today());
        given(accused, "accused", today());
        give(io, accused, "court", today()).andExpect(status().isConflict()).andExpect(status().reason("This copy is already recorded."));
        var g = read("/exclusions", sho).get("given").get(0);
        assertThat(g.get("id").asText()).isEqualTo(id);
        assertThat(g.get("person_id").asText()).isEqualTo(accused.toString());
        assertThat(g.get("label").asText()).isEqualTo("A1");
        assertThat(g.get("given_to").asText()).isEqualTo("court");
        assertThat(g.get("given_on").asText()).isEqualTo(today().toString());
        assertThat(g.get("recorded_by_name").asText()).isEqualTo("Fictional io");
        assertThat(g.get("withdrawn_at").isNull()).isTrue();
        assertThat(g.get("parts_asked_after").asInt()).isZero();
        assertThat(g.toString()).doesNotContain("Fictional Accused One");   // the label only
        ungive(io, id, "wrong_day").andExpect(status().isCreated());
        ungive(io, id, "not_given").andExpect(status().isConflict()).andExpect(status().reason("This record was already taken back."));
        var back = read("/exclusions", io).get("given").get(0);
        assertThat(back.get("withdrawn_reason").asText()).isEqualTo("wrong_day");
        assertThat(back.get("withdrawn_by_name").asText()).isEqualTo("Fictional io");
        given(accused, "court", today());
    }

    @Test
    void aRecordOfACopyIsCheckedAtTheDoor() throws Exception {
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        give(io, accused, "court", today().plusDays(1)).andExpect(status().isBadRequest())
                .andExpect(status().reason("Give a day from the signing of the report up to today."));
        give(io, accused, "court", today().minusDays(1)).andExpect(status().isBadRequest());
        give(io, accused, "newspaper", today()).andExpect(status().isBadRequest());
        give(io, accused, "court", "yesterday").andExpect(status().isBadRequest());
        call(post(url("/given")), io, Map.of("personId", accused, "to", "court")).andExpect(status().isBadRequest());
        UUID other = fir(2, "2026-10-01T10:00:00Z", "Fictional other information");
        UUID theirs = person(other, "accused", "A1", "Fictional Accused Elsewhere", false);
        for (UUID who : new UUID[] {witness, theirs, UUID.randomUUID()})
            give(io, who, "court", today()).andExpect(status().isNotFound());
        String id = given(accused, "court", today());
        ungive(io, id, "Fictional free words").andExpect(status().isBadRequest());
        ungive(io, UUID.randomUUID().toString(), "wrong_day").andExpect(status().isNotFound());
        // a record of this case is not reached through another case of the same officer
        call(post("/api/firs/" + other + "/final-report/given/" + id + "/withdraw"), io, Map.of("reason", "wrong_day")).andExpect(status().isNotFound());
        assertThat(db.sql("select count(*) from accused_copy_given").query(Long.class).single()).isEqualTo(1);
        assertThat(db.sql("select count(*) from accused_copy_given_withdrawal").query(Long.class).single()).isZero();
    }

    @Test
    void onlyTheCaseTeamRecordsACopy() throws Exception {
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        String id = given(accused, "court", today());
        for (String who : new String[] {outsider, desk, otherIo}) {
            give(who, accused, "accused", today()).andExpect(status().isForbidden());
            ungive(who, id, "wrong_day").andExpect(status().isForbidden());
            call(get(url("/exclusions")), who, null).andExpect(status().isNotFound());
        }
        mvc.perform(post(url("/given"))).andExpect(status().isUnauthorized());
        mvc.perform(post(url("/given/" + id + "/withdraw"))).andExpect(status().isUnauthorized());
        assertThat(db.sql("select count(*) from accused_copy_given").query(Long.class).single()).isEqualTo(1);
        assertThat(db.sql("select count(*) from accused_copy_given_withdrawal").query(Long.class).single()).isZero();
    }

    @Test
    void aRecordSaysWhenWordsWereAskedToBeLeftOutAfterIt() throws Exception {
        UUID s = statement(fir, witness, SAID);
        asked(s, "I then went home.");
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        given(accused, "court", today());
        assertThat(read("/exclusions", io).get("given").get(0).get("parts_asked_after").asInt()).isZero();
        String later = asked(s, PART);
        assertThat(read("/exclusions", io).get("given").get(0).get("parts_asked_after").asInt()).isEqualTo(1);
        takeBack(io, later, WHY).andExpect(status().isCreated());
        assertThat(read("/exclusions", io).get("given").get(0).get("parts_asked_after").asInt()).isZero();
        // written down late: the request is older than the entry, but newer than the day the copy was given
        db.sql("""
                insert into statement_exclusion (fir_id, statement_id, passage, ground, reason, recorded_by, recorded_at)
                values (?,?,?,'not_relevant',?,?, clock_timestamp() + interval '2 days')""").params(fir, s, PART, WHY, ioId).update();
        db.sql("""
                insert into accused_copy_given (fir_id, person_id, given_to, given_on, recorded_by, recorded_at)
                values (?,?,'accused',?,?, clock_timestamp() + interval '3 days')""").params(fir, accused, today(), ioId).update();
        var entered = StreamSupport.stream(read("/exclusions", io).get("given").spliterator(), false)
                .filter(g -> g.get("given_to").asText().equals("accused")).findFirst().orElseThrow();
        assertThat(entered.get("parts_asked_after").asInt()).isEqualTo(1);
    }

    @Test
    void wordsAskedOnTheDayOfACopyAreWarnedAboutAlsoWhenTheEntryIsMadeLater() throws Exception {
        UUID s = statement(fir, witness, SAID);
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        // the copy may have gone out in the morning, the words asked for at noon, the copy written down in the evening
        asked(s, PART);
        given(accused, "court", today());
        assertThat(read("/exclusions", io).get("given").get(0).get("parts_asked_after").asInt()).isEqualTo(1);
    }

    @Test
    void aSaveWhileAnotherIsStillBeingKeptWaitsAndIsToldItIsAlreadyAsked() throws Exception {
        UUID s = statement(fir, witness, SAID);
        var pool = java.util.concurrent.Executors.newSingleThreadExecutor();
        try (var other = dataSource.getConnection()) {
            other.setAutoCommit(false);
            try (var add = other.prepareStatement(
                    "insert into statement_exclusion (fir_id, statement_id, passage, ground, reason, recorded_by) values (?,?,?,'not_relevant',?,?)")) {
                add.setObject(1, fir);
                add.setObject(2, s);
                add.setString(3, PART);
                add.setString(4, WHY);
                add.setObject(5, ioId);
                add.executeUpdate();
            }
            var second = pool.submit(() -> ask(io, s, PART).andReturn().getResponse());
            Thread.sleep(1500);   // the second save has looked, found nothing, and waits at the database
            other.commit();
            var answer = second.get(20, java.util.concurrent.TimeUnit.SECONDS);
            assertThat(answer.getStatus()).isEqualTo(409);
            assertThat(answer.getErrorMessage()).isEqualTo("These words of the statement are already asked to be left out.");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void twoSavesAtOnceKeepOneRequest() throws Exception {
        UUID s = statement(fir, witness, SAID);
        var pool = java.util.concurrent.Executors.newFixedThreadPool(8);
        try {
            var start = new java.util.concurrent.CountDownLatch(1);
            var saves = java.util.stream.IntStream.range(0, 8).mapToObj(i -> pool.submit(() -> {
                start.await();
                return ask(io, s, PART).andReturn().getResponse().getStatus();
            })).toList();
            start.countDown();
            var answers = new java.util.ArrayList<Integer>();
            for (var save : saves) answers.add(save.get());
            assertThat(answers).containsOnlyOnce(201).containsOnly(201, 409);
        } finally {
            pool.shutdown();
        }
        assertThat(db.sql("select count(*) from statement_exclusion").query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void theCourtsPaperOfAnFirBeforeJuly2024SaysCrpc() throws Exception {
        assertThat(read("/print", io).get("head").get("law").asText()).isEqualTo("bnss");
        assertThat(read("", io).get("law").asText()).isEqualTo("bnss");   // the Final report screen's own list of papers
        db.sql("update fir set registered_at = '2024-06-30T18:29:00Z', information_received_at = '2024-06-30T17:00:00Z' where id = ?").param(fir).update();
        assertThat(read("/print", io).get("head").get("law").asText()).isEqualTo("crpc");
        assertThat(read("", io).get("law").asText()).isEqualTo("crpc");
    }

    @Test
    void aTransferredInvestigatingOfficerNoLongerReadsOrWritesTheParts() throws Exception {
        UUID s = statement(fir, witness, SAID);
        String id = asked(s, PART);
        db.sql("update app_user set station_id = (select id from police_station where name = 'Fictional South PS') where id = ?").param(ioId).update();
        for (String tail : new String[] {"/exclusions", "/copies/" + accused}) call(get(url(tail)), io, null).andExpect(status().isNotFound());
        ask(io, s, "I then went home.").andExpect(status().isForbidden());
        takeBack(io, id, WHY).andExpect(status().isForbidden());
    }

    // The checked English translation beside a statement (V52) and the words marked in it (V80)

    static final String ENGLISH = "I saw the invented caller's vehicle. A neighbour called Mrs Quill noticed nothing that night. I went back.";
    static final String ENGLISH_PART = "A neighbour called Mrs Quill noticed nothing that night.";
    static final String MARATHI = "काल्पनिक वाहन मी पाहिले. काल्पनिक शेजारी बाईंनी काहीच पाहिले नाही. मी घरी गेलो.";
    static final String MARATHI_PART = "काल्पनिक शेजारी बाईंनी काहीच पाहिले नाही.";

    UUID marathi(UUID person, String words, String english) {
        UUID s = db.sql("insert into witness_statement (fir_id, person_id, recorded_by, language, medium, original_text) values (?,?,?,'mr','written',?) returning id")
                .params(fir, person, ioId, words).query(UUID.class).single();
        if (english != null) translated(s, english);
        return s;
    }

    void translated(UUID statement, String english) {
        db.sql("insert into statement_translation (statement_id, translated_text, ai_text, ai_request_id, checked_by) values (?,?,'Fictional AI draft',?,?)")
                .params(statement, english, UUID.randomUUID(), ioId).update();
    }

    ResultActions mark(String who, String exclusion, String passage) throws Exception {
        return call(post(url("/exclusions/" + exclusion + "/translation")), who, Map.of("passage", passage));
    }

    JsonNode copy(boolean translations) throws Exception {
        return read("/copies/" + accused + (translations ? "?translations=true" : ""), io);
    }

    static JsonNode of(JsonNode copy, String label) {
        return StreamSupport.stream(copy.get("statements").spliterator(), false).filter(n -> n.get("label").asText().equals(label)).findFirst().orElseThrow();
    }

    static List<String> why(JsonNode copy) {
        return StreamSupport.stream(copy.get("translationsLeftOut").spliterator(), false).map(n -> n.get("label").asText() + " " + n.get("why").asText()).toList();
    }

    @Test
    void wordsMarkedInTheTranslationAreTakenOutOfEveryTextAlsoWhereTheTranslationCameAfterTheSignature() throws Exception {
        UUID s = marathi(witness, MARATHI, null);
        sign("The witness says: a neighbour called  Mrs QUILL noticed nothing that night. A vehicle was seen.", "Fictional evidence for the charges.");
        String x = asked(s, MARATHI_PART);
        translated(s, ENGLISH);
        var list = read("/exclusions", io);
        assertThat(list.get("translated").asBoolean()).isTrue();
        assertThat(list.get("exclusions").get(0).get("translation").asText()).isEqualTo(ENGLISH);
        assertThat(list.get("translationWords")).isEmpty();
        // nothing marked: the English words are unknown, so the report still holds them, no translation is added and the officer is told
        var before = copy(true);
        assertThat(before.get("report").get("head").get("facts_text").asText()).contains("QUILL");
        assertThat(of(before, "W1").get("translation").isNull()).isTrue();
        assertThat(before.get("translationUnmarked").toString()).isEqualTo("[\"W1\"]");
        assertThat(why(before)).containsExactly("W1 after_signing");
        assertThat(copy(false).get("translationUnmarked").toString()).isEqualTo("[\"W1\"]");
        assertThat(copy(false).get("translationsLeftOut")).isEmpty();

        mark(io, x, "  " + ENGLISH_PART + "  ").andExpect(status().isCreated());
        var words = read("/exclusions", sho).get("translationWords");
        assertThat(words).hasSize(1);
        assertThat(words.get(0).get("exclusion_id").asText()).isEqualTo(x);
        assertThat(words.get(0).get("passage").asText()).isEqualTo(ENGLISH_PART);
        assertThat(words.get(0).get("recorded_by_name").asText()).isEqualTo("Fictional io");

        var without = copy(false);
        assertThat(without.get("report").get("head").get("facts_text").asText()).isEqualTo("The witness says: [withheld] A vehicle was seen.");
        assertThat(without.get("alsoWithheldIn").toString()).isEqualTo("[\"report\"]");
        assertThat(of(without, "W1").get("translation").isNull()).isTrue();
        assertThat(of(without, "W1").get("translation_checked_by_name").isNull()).isTrue();
        assertThat(without.toString()).doesNotContain("Quill").doesNotContain("invented caller").doesNotContain("Fictional AI draft")
                .doesNotContain("translation_in_time");
        // a translation checked after the signing is not part of that report
        assertThat(why(copy(true))).containsExactly("W1 after_signing");
        assertThat(copy(true).toString()).doesNotContain("invented caller");
    }

    @Test
    void aTranslationCheckedByTheSigningGoesIntoTheCopyWithoutTheMarkedWords() throws Exception {
        UUID s = marathi(witness, MARATHI, ENGLISH);
        UUID second = person(fir, "witness", "W2", "Fictional Witness Two", false);
        marathi(second, "दुसरे काल्पनिक विधान येथे आहे.", "Another invented account. " + ENGLISH_PART + " Nothing more.");
        statement(fir, person(fir, "witness", "W3", "Fictional Witness Three", false), "A fictional statement about another matter only.");
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        String x = asked(s, MARATHI_PART);
        mark(io, x, ENGLISH_PART).andExpect(status().isCreated());
        var c = copy(true);
        assertThat(of(c, "W1").get("text").asText()).isEqualTo("काल्पनिक वाहन मी पाहिले. [withheld] मी घरी गेलो.");
        assertThat(of(c, "W1").get("translation").asText()).isEqualTo("I saw the invented caller's vehicle. [withheld] I went back.");
        assertThat(of(c, "W1").get("translation_checked_by_name").asText()).isEqualTo("Fictional io");
        assertThat(of(c, "W1").get("translation_checked_at").asText()).isNotBlank();
        // the same English words in another witness's translation go too, and the officer is told
        assertThat(of(c, "W2").get("translation").asText()).isEqualTo("Another invented account. [withheld] Nothing more.");
        assertThat(c.get("alsoWithheldIn").toString()).isEqualTo("[\"W2\"]");
        assertThat(of(c, "W3").get("translation").isNull()).isTrue();
        assertThat(c.get("translationUnmarked")).isEmpty();
        assertThat(c.get("translationsLeftOut")).isEmpty();
        assertThat(c.toString()).doesNotContain("Quill");
        // taking the request back brings the words back, marked or not
        takeBack(io, x, "Fictional reason to take it back").andExpect(status().isCreated());
        assertThat(of(copy(true), "W1").get("translation").asText()).isEqualTo(ENGLISH);
    }

    @Test
    void noTranslationIsAddedWhileTheEnglishWordsOfAnyRequestAreUnknownOrWhereAnothersWordsStand() throws Exception {
        UUID s = marathi(witness, MARATHI, ENGLISH);
        UUID second = person(fir, "witness", "W2", "Fictional Witness Two", false);
        UUID other = marathi(second, "त्यांनी सांगितले: " + MARATHI_PART, "He said a neighbour saw nothing at all.");
        UUID third = person(fir, "witness", "W3", "Fictional Witness Three", false);
        UUID plain = marathi(third, "तिसरे काल्पनिक विधान येथे आहे.", "A third invented account of another matter.");
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        String x = asked(s, MARATHI_PART);
        assertThat(why(copy(true))).containsExactly("W1 not_marked", "W2 repeats", "W3 other_not_marked");
        assertThat(copy(true).toString()).doesNotContain("invented account").doesNotContain("saw nothing at all");
        mark(io, x, ENGLISH_PART).andExpect(status().isCreated());
        var c = copy(true);
        // W2's own words are Marathi words left out of W1: its English is not marked, so it stays out
        assertThat(why(c)).containsExactly("W2 repeats");
        assertThat(c.toString()).doesNotContain("saw nothing at all");
        assertThat(of(c, "W3").get("translation").asText()).isEqualTo("A third invented account of another matter.");
        // asked on that statement too and marked there, it goes in
        String also = asked(other, MARATHI_PART);
        assertThat(why(copy(true))).containsExactly("W1 other_not_marked", "W2 not_marked", "W3 other_not_marked");
        mark(io, also, "a neighbour saw nothing at all").andExpect(status().isCreated());
        var all = copy(true);
        assertThat(all.get("translationsLeftOut")).isEmpty();
        assertThat(of(all, "W2").get("translation").asText()).isEqualTo("He said [withheld].");
        assertThat(plain).isNotNull();
    }

    @Test
    void aMarkingIsCheckedAtTheDoorAndOnlyTheCaseTeamWritesIt() throws Exception {
        UUID s = marathi(witness, MARATHI, ENGLISH);
        UUID untranslated = marathi(person(fir, "witness", "W2", "Fictional Witness Two", false), "दुसरे काल्पनिक विधान येथे आहे.", null);
        String x = asked(s, MARATHI_PART);
        mark(io, asked(untranslated, "दुसरे काल्पनिक विधान"), ENGLISH_PART).andExpect(status().isConflict())
                .andExpect(status().reason("This statement has no checked translation."));
        mark(io, x, "went     back").andExpect(status().isBadRequest()).andExpect(status().reason("Copy at least 10 characters of the translation."));
        mark(io, x, "I went back.\u200b\u200b").andExpect(status().isBadRequest());
        mark(io, x, "Words the translation does not hold.").andExpect(status().isBadRequest())
                .andExpect(status().reason("The words must be copied exactly from the checked translation."));
        mark(io, x, "   ").andExpect(status().isBadRequest());
        call(post(url("/exclusions/" + x + "/translation")), io, Map.of()).andExpect(status().isBadRequest());
        mark(io, UUID.randomUUID().toString(), ENGLISH_PART).andExpect(status().isNotFound());
        UUID elsewhere = fir(2, "2026-10-01T10:00:00Z", "Fictional other information");
        call(post("/api/firs/" + elsewhere + "/final-report/exclusions/" + x + "/translation"), io, Map.of("passage", ENGLISH_PART))
                .andExpect(status().isNotFound());
        for (String who : new String[] {outsider, desk, otherIo}) mark(who, x, ENGLISH_PART).andExpect(status().isForbidden());
        mvc.perform(post(url("/exclusions/" + x + "/translation"))).andExpect(status().isUnauthorized());
        assertThat(db.sql("select count(*) from translation_exclusion").query(Long.class).single()).isZero();
        mark(sho, x, ENGLISH_PART).andExpect(status().isCreated());
        mark(io, x, ENGLISH_PART).andExpect(status().isConflict()).andExpect(status().reason("These words of the translation are already marked."));
        takeBack(io, x, "Fictional reason to take it back").andExpect(status().isCreated());
        mark(io, x, "I saw the invented caller's vehicle.").andExpect(status().isConflict()).andExpect(status().reason("This request was already taken back."));
    }

    @Test
    void aProtectedCaseOrAMaskedPersonGetsNoTranslationEvenOneCheckedBefore() throws Exception {
        UUID s = marathi(witness, MARATHI, ENGLISH);
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        mark(io, asked(s, MARATHI_PART), ENGLISH_PART).andExpect(status().isCreated());
        db.sql("update person set identity_masked = true where id = ?").param(witness).update();
        var c = copy(true);
        assertThat(c.get("withheld").asBoolean()).isTrue();
        assertThat(of(c, "W1").get("translation").isNull()).isTrue();
        assertThat(of(c, "W1").get("translation_checked_by_name").isNull()).isTrue();
        assertThat(c.get("translationUnmarked")).isEmpty();
        assertThat(c.get("translationsLeftOut")).isEmpty();
        assertThat(c.toString()).doesNotContain("Quill").doesNotContain("invented").doesNotContain("translation_in_time");
        // seeing the marked words on such a case is a read of the statements, and is logged
        read("/exclusions", io);
        assertThat(db.sql("select count(*) from protected_read where what = 'statements'").query(Long.class).single()).isPositive();
    }

    @Test
    void aCopyRecordedBeforeWordsWereMarkedIsWarnedAbout() throws Exception {
        UUID s = marathi(witness, MARATHI, ENGLISH);
        String x = asked(s, MARATHI_PART);
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        give("court", false).andExpect(status().isCreated());
        assertThat(read("/exclusions", io).get("given").get(0).get("parts_asked_after").asInt()).isZero();
        mark(io, x, ENGLISH_PART).andExpect(status().isCreated());
        mark(io, x, "I saw the invented caller's vehicle.").andExpect(status().isCreated());
        // one request, however many markings
        assertThat(read("/exclusions", io).get("given").get(0).get("parts_asked_after").asInt()).isEqualTo(1);
        takeBack(io, x, "Fictional reason to take it back").andExpect(status().isCreated());
        assertThat(read("/exclusions", io).get("given").get(0).get("parts_asked_after").asInt()).isZero();
    }

    @Test
    void aLongPartIsTakenOutAndTheCopyIsStillPrepared() throws Exception {
        // a whole long statement may be asked for: 3,900 words, within the 20,000 characters taken
        String longSaid = "काळ ".repeat(3900) + "संपले.", longEnglish = "dark ".repeat(3900) + "end.";
        UUID s = marathi(witness, longSaid, longEnglish);
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        mark(io, asked(s, longSaid), longEnglish).andExpect(status().isCreated());
        var c = copy(true);
        assertThat(of(c, "W1").get("text").asText()).isEqualTo("[withheld]");
        assertThat(of(c, "W1").get("translation").asText()).isEqualTo("[withheld]");
    }

    @Test
    void noTranslationIsAddedWhileAStatementWithNoCheckedTranslationHasWordsAskedToBeLeftOut() throws Exception {
        UUID untranslated = marathi(witness, MARATHI, null);
        UUID second = person(fir, "witness", "W2", "Fictional Witness Two", false);
        marathi(second, "दुसरे काल्पनिक विधान येथे आहे.", "Another invented account. " + ENGLISH_PART);
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        String x = asked(untranslated, MARATHI_PART);
        // the English words of the request are not known, so no translation can be searched for them
        var c = copy(true);
        assertThat(why(c)).containsExactly("W2 other_not_marked");
        assertThat(of(c, "W2").get("translation").isNull()).isTrue();
        assertThat(c.toString()).doesNotContain("Quill");
        assertThat(c.get("translationUnmarked").toString()).isEqualTo("[\"W1\"]");
        assertThat(copy(false).get("translationUnmarked").toString()).isEqualTo("[\"W1\"]");
        // translated and marked (also after the signature), the other translation goes in without those words
        translated(untranslated, ENGLISH);
        mark(io, x, ENGLISH_PART).andExpect(status().isCreated());
        var after = copy(true);
        assertThat(why(after)).containsExactly("W1 after_signing");
        assertThat(of(after, "W2").get("translation").asText()).isEqualTo("Another invented account. [withheld]");
    }

    @Test
    void everyKindOfSpaceAndLineEndReadsAsOneAndTheMarkEndsOnTheLastWord() {
        var parts = List.of(AccusedCopyController.anySpacing("red van near the gate"));
        // tab, line tabulation, form feed, carriage return, next line (U+0085), line separator, wide and no-break spaces, in runs
        assertThat(AccusedCopyController.cut("a red\t\u000B van\f\rnear\u0085\u2028the \u00a0\u3000gate  b", parts)).isEqualTo("a [withheld]  b");
        assertThat(AccusedCopyController.cut(" \t red van near the gate\n", parts)).isEqualTo(" \t [withheld]\n");
        // a control character that is no space keeps the words apart, as it did before
        assertThat(AccusedCopyController.cut("red\u0001van near the gate", parts)).isEqualTo("red\u0001van near the gate");
    }

    @Test
    void aWitnessWithNoLabelDoesNotBreakTheCopies() throws Exception {
        UUID unnamed = person(fir, "witness", null, "Fictional Witness Unlabelled", false);
        UUID s = marathi(unnamed, MARATHI, ENGLISH);
        UUID said = statement(fir, witness, SAID);
        UUID other = person(fir, "witness", null, "Fictional Witness Second Unlabelled", false);
        statement(fir, other, SAID);
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        asked(s, MARATHI_PART);
        asked(said, PART);   // its words are repeated in the other unlabelled witness's statement
        var c = copy(true);
        assertThat(c.get("translationUnmarked").toString()).isEqualTo("[\"—\"]");
        assertThat(c.get("alsoWithheldIn").toString()).contains("—");
        assertThat(c.toString()).doesNotContain("Quill").doesNotContain(MARATHI_PART);
    }

    @Test
    void aRecordOfACopySaysWhetherTheTranslationsWereInIt() throws Exception {
        marathi(witness, MARATHI, ENGLISH);
        assertThat(read("/exclusions", io).get("translationsAsked").asBoolean()).isFalse();   // not signed yet
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        assertThat(read("/exclusions", io).get("translationsAsked").asBoolean()).isTrue();
        give(io, accused, "court", today()).andExpect(status().isBadRequest())
                .andExpect(status().reason("Say whether the checked translations were in this copy."));
        assertThat(db.sql("select count(*) from accused_copy_given").query(Long.class).single()).isZero();
        give("court", true).andExpect(status().isCreated());
        give("accused", false).andExpect(status().isCreated());
        var rows = read("/exclusions", sho).get("given");
        var said = StreamSupport.stream(rows.spliterator(), false)
                .collect(java.util.stream.Collectors.toMap(g -> g.get("given_to").asText(), g -> g.get("with_translations").asBoolean()));
        assertThat(said).isEqualTo(Map.of("court", true, "accused", false));
        // a wrong answer: the record is taken back with its own reason and made again
        String court = StreamSupport.stream(rows.spliterator(), false).filter(g -> g.get("given_to").asText().equals("court"))
                .findFirst().orElseThrow().get("id").asText();
        ungive(io, court, "wrong_translation").andExpect(status().isCreated());
        give("court", false).andExpect(status().isCreated());
    }

    @Test
    void whereNoTranslationCanBeInACopyNoAnswerIsAskedAndYesIsRefused() throws Exception {
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        assertThat(read("/exclusions", io).get("translationsAsked").asBoolean()).isFalse();
        give("court", true).andExpect(status().isConflict())
                .andExpect(status().reason("No checked translation can be in a copy of this case."));
        String unasked = given(accused, "court", today());
        assertThat(read("/exclusions", io).get("given").get(0).get("with_translations").isNull()).isTrue();
        // no answer was given, so none can have been wrong
        ungive(io, unasked, "wrong_translation").andExpect(status().isConflict())
                .andExpect(status().reason("This record has no answer about translations to correct."));
        give("accused", false).andExpect(status().isCreated());
    }

    @Test
    void onAProtectedCaseNoCopyIsRecordedAsHoldingATranslation() throws Exception {
        marathi(witness, MARATHI, ENGLISH);
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        db.sql("update fir set sexual_offence = true where id = ?").param(fir).update();
        assertThat(read("/exclusions", io).get("translationsAsked").asBoolean()).isFalse();
        give("court", true).andExpect(status().isConflict());
        given(accused, "court", today());
    }

    @Test
    void oneMomentOfSigningRulesTheCopyAndItsRecordAlike() throws Exception {
        UUID s = marathi(witness, MARATHI, null);
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        // checked a microsecond after the signing, before the signing's own history line was written
        db.sql("""
                insert into statement_translation (statement_id, translated_text, ai_text, ai_request_id, checked_by, checked_at)
                select ?, ?, 'Fictional AI draft', ?, ?, updated_at + interval '1 microsecond' from final_report_draft where fir_id = ?""")
                .params(s, ENGLISH, UUID.randomUUID(), ioId, fir).update();
        var c = copy(true);
        assertThat(of(c, "W1").get("translation").isNull()).isTrue();
        assertThat(why(c)).containsExactly("W1 after_signing");
        assertThat(read("/exclusions", io).get("translationsAsked").asBoolean()).isFalse();
    }

    @Test
    void onlyTrueOrFalseAnswersWhetherTheTranslationsWereInACopy() throws Exception {
        marathi(witness, MARATHI, ENGLISH);
        sign("Fictional facts in brief of the case.", "Fictional evidence for the charges.");
        String start = "{\"personId\":\"" + accused + "\",\"to\":\"court\",\"on\":\"" + today() + "\"";
        for (String answer : List.of("", ",\"translations\":null", ",\"translations\":\"\"", ",\"translations\":\"yes\"", ",\"translations\":[true]",
                ",\"translations\":{}"))
            call(post(url("/given")), io, start + answer + "}").andExpect(status().isBadRequest());
        assertThat(db.sql("select count(*) from accused_copy_given").query(Long.class).single()).isZero();
        // one standing record of the same copy: a second answer does not stand beside the first
        give("court", true).andExpect(status().isCreated());
        give("court", false).andExpect(status().isConflict());
        // another case's accused through this case's address, and this accused through another case's
        UUID other = fir(2, "2026-10-02T10:00:00Z", "Fictional other information");
        call(post("/api/firs/" + other + "/final-report/given"), io,
                Map.of("personId", accused, "to", "accused", "on", today().toString(), "translations", false)).andExpect(status().isNotFound());
    }
}
