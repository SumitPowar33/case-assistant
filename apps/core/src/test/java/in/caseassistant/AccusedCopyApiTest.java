package in.caseassistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
}
