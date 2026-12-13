package in.caseassistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

/** All names and numbers here are fictional. */
@SpringBootTest
@AutoConfigureMockMvc
class FirApiTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcClient db;
    @Autowired ObjectMapper json;
    @Autowired org.springframework.security.oauth2.jwt.JwtEncoder tokens;
    UUID station;
    String clerk;

    @BeforeEach
    void setUp() {
        db.sql("truncate fir, police_station, state_pack, app_user cascade").update();
        db.sql("insert into state_pack (code, name, version, languages) values ('IN','National','1',array['en'])").update();
        station = db.sql("insert into police_station (state_code, district_id, name, cctns_code) "
                + "values ('IN',district_id_of('IN','Testpur'),'Testpur City Station','TP001') returning id").query(UUID.class).single();
        clerk = TestAuth.bearer(tokens, db.sql("insert into app_user (station_id, full_name, rank, role) values (?,'HC Fictional Clerk','HC','front_desk') returning id")
                .param(station).query(UUID.class).single());
    }

    Map<String, Object> body(int no) {
        return Map.of("stationId", station, "firYear", 2026, "firNo", no, "gdEntryNo", "GD-14",
                "registeredAt", "2026-10-01T10:00:00Z", "informationReceivedAt", "2026-10-01T09:30:00Z",
                "contentsOriginal", "Online payment fraud of Rs 40,000 by a caller.", "contentsLanguage", "en",
                "actionTaken", "investigate",
                "sections", new Object[] {Map.of("act", "BNS", "section", "318(4)")});
    }

    @Test
    void createThenReadBack() throws Exception {
        var res = mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body(1))))
                .andExpect(status().isCreated()).andReturn();
        String id = json.readTree(res.getResponse().getContentAsString()).get("id").asText();
        mvc.perform(get("/api/firs/" + id).header("Authorization", clerk)).andExpect(status().isOk())
                .andExpect(jsonPath("$.sections[0].section").value("318(4)"));
        mvc.perform(get("/api/firs").header("Authorization", clerk)).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void listIsPagedNewestFirstAndRefusesBadBounds() throws Exception {
        for (int i = 1; i <= 3; i++) {
            var b = new java.util.HashMap<>(body(i));
            b.put("registeredAt", "2026-10-0" + i + "T10:00:00Z");
            mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsString(b))).andExpect(status().isCreated());
        }
        mvc.perform(get("/api/firs?limit=2").header("Authorization", clerk)).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].fir_no").value(3));
        mvc.perform(get("/api/firs?limit=2&offset=2").header("Authorization", clerk))
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].fir_no").value(1));
        for (String bad : new String[] {"limit=0", "limit=201", "offset=-1"})
            mvc.perform(get("/api/firs?" + bad).header("Authorization", clerk)).andExpect(status().isBadRequest());
    }

    @Test
    void databaseRulesBecomeFriendlyErrors() throws Exception {
        var zeroWithoutPlace = new java.util.HashMap<>(body(2));
        zeroWithoutPlace.put("zeroFir", true);
        mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(zeroWithoutPlace)))
                .andExpect(status().isBadRequest());
        var blank = new java.util.HashMap<>(body(3));
        blank.put("contentsOriginal", " ");
        mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(blank)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownFirIs404() throws Exception {
        mvc.perform(get("/api/firs/" + UUID.randomUUID()).header("Authorization", clerk)).andExpect(status().isNotFound());
        assertThat(db.sql("select count(*) from fir").query(Long.class).single()).isZero();
    }

    @Test
    void onlyStaffOfTheStationRegisterItsFirs() throws Exception {
        UUID other = db.sql("insert into police_station (state_code, district_id, name) values ('IN',district_id_of('IN','Otherpur'),'Otherpur Station') returning id")
                .query(UUID.class).single();
        String outsider = TestAuth.bearer(tokens, db.sql("insert into app_user (station_id, full_name, rank, role) values (?,'SI Fictional Outsider','SI','io') returning id")
                .param(other).query(UUID.class).single());
        String prosecutor = TestAuth.bearer(tokens, db.sql("insert into app_user (station_id, full_name, rank, role) values (?,'APP Fictional','APP','prosecutor') returning id")
                .param(station).query(UUID.class).single());
        for (String who : new String[] {outsider, prosecutor}) {
            mvc.perform(post("/api/firs").header("Authorization", who).contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsString(body(4)))).andExpect(status().isForbidden());
        }
        mvc.perform(post("/api/firs").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body(4))))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/firs")).andExpect(status().isUnauthorized());
        assertThat(db.sql("select count(*) from fir").query(Long.class).single()).isZero();
    }

    UUID user(String name, String role, UUID at) {
        return db.sql("insert into app_user (station_id, full_name, rank, role) values (?,?,'SI',?) returning id")
                .params(at, name, role).query(UUID.class).single();
    }

    org.springframework.test.web.servlet.ResultActions assign(String bearer, String fir, String body) throws Exception {
        return mvc.perform(post("/api/firs/" + fir + "/io").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void theShoAssignsAndChangesTheIoWithAReasonAndEveryAssignmentIsKept() throws Exception {
        UUID io1 = user("SI Fictional One", "io", station), io2 = user("SI Fictional Two", "io", station);
        UUID otherStation = db.sql("insert into police_station (state_code, district_id, name) values ('IN',district_id_of('IN','Testpur'),'Other PS') returning id")
                .query(UUID.class).single();
        UUID elsewhere = user("SI Elsewhere", "io", otherStation);
        String sho = TestAuth.bearer(tokens, user("PI Fictional SHO", "sho", station));
        String fir = json.readTree(mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body(5)))).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText();
        String to = "{\"ioId\":\"%s\"%s}";
        assign(clerk, fir, to.formatted(io1, "")).andExpect(status().isForbidden());
        assign(sho, fir, to.formatted(elsewhere, "")).andExpect(status().isBadRequest());   // not of this station
        assign(sho, fir, to.formatted(io1, "")).andExpect(status().isNoContent());           // first IO: no reason needed
        mvc.perform(get("/api/firs/" + fir).header("Authorization", clerk)).andExpect(jsonPath("$.io_name").value("SI Fictional One"));
        assign(TestAuth.bearer(tokens, io1), fir, to.formatted(io2, ",\"reason\":\"Fictional leave of IO\"")).andExpect(status().isForbidden());
        assign(sho, fir, to.formatted(io1, ",\"reason\":\"Fictional leave of IO\"")).andExpect(status().isConflict());
        assign(sho, fir, to.formatted(io2, "")).andExpect(status().isBadRequest()).andExpect(status().reason(org.hamcrest.Matchers.startsWith("Give the reason")));
        // a blank reason counts as none; nine letters after trimming are too few
        assign(sho, fir, to.formatted(io2, ",\"reason\":\"     \"")).andExpect(status().isBadRequest()).andExpect(status().reason(org.hamcrest.Matchers.startsWith("Give the reason")));
        assign(sho, fir, to.formatted(io2, ",\"reason\":\"  Fictional  \"")).andExpect(status().isBadRequest()).andExpect(status().reason(org.hamcrest.Matchers.startsWith("Give the reason")));
        assign(sho, fir, to.formatted(io2, ",\"reason\":\"Fictional leave of IO\"")).andExpect(status().isNoContent());
        // the old IO is off the case team at once; the new one is on it
        mvc.perform(get("/api/firs/" + fir + "/io-candidates").header("Authorization", TestAuth.bearer(tokens, io1))).andExpect(status().isNotFound());
        mvc.perform(get("/api/firs/" + fir + "/io-candidates").header("Authorization", TestAuth.bearer(tokens, io2)))
                .andExpect(jsonPath("$[*].full_name").value(org.hamcrest.Matchers.contains("PI Fictional SHO", "SI Fictional One", "SI Fictional Two")));
        mvc.perform(get("/api/firs/" + fir + "/io-history").header("Authorization", clerk)).andExpect(status().isNotFound());
        mvc.perform(get("/api/firs/" + fir + "/io-history").header("Authorization", TestAuth.bearer(tokens, io2)))
                .andExpect(jsonPath("$[0].from_name").value("SI Fictional One"))
                .andExpect(jsonPath("$[0].to_name").value("SI Fictional Two"))
                .andExpect(jsonPath("$[0].reason").value("Fictional leave of IO"))
                .andExpect(jsonPath("$[1].assigned_by_name").value("PI Fictional SHO"));
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> db.sql("update fir_io_assignment set reason = 'changed later'").update())
                .hasMessageContaining("kept as written");
    }

    @Test
    void anFirCanNameOnlyAnIoOfItsOwnStation() throws Exception {
        UUID otherStation = db.sql("insert into police_station (state_code, district_id, name) values ('IN',district_id_of('IN','Testpur'),'Other PS') returning id")
                .query(UUID.class).single();
        var b = new java.util.HashMap<>(body(6));
        b.put("ioId", user("SI Elsewhere", "io", otherStation));
        mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(b)))
                .andExpect(status().isBadRequest());
        b.put("ioId", user("SI Here", "io", station));
        mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(b)))
                .andExpect(status().isCreated());
        assertThat(db.sql("select count(*) from fir_io_assignment").query(Long.class).single()).isEqualTo(1);
    }

    /** Without a complaint the FIR itself must carry the information, its language and when it was received (session 101: each part was untested). */
    @Test
    void anFirWithoutAComplaintNeedsTheInformationItsLanguageAndTheTimeReceived() throws Exception {
        int no = 40;
        for (var gap : new Object[][] {{"informationReceivedAt", null}, {"contentsOriginal", null}, {"contentsOriginal", "   "}, {"contentsOriginal", "\u00a0\u3000\u200b"},
                                        {"contentsLanguage", null}, {"contentsLanguage", " "}}) {
            var b = new java.util.HashMap<String, Object>(body(++no));
            b.put((String) gap[0], gap[1]);
            mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(b)))
                    .andExpect(status().isBadRequest())
                    .andExpect(status().reason("The information, its language and the time it was received are needed."));
        }
        assertThat(db.sql("select count(*) from fir").query(Long.class).single()).isZero();
    }

    /** The offence time is optional; when given it is kept and decides BNS or IPC (session 115, question 2 of session 80). */
    @Test
    void theOffenceTimeIsKeptAndDecidesTheLaw() throws Exception {
        var b = new java.util.HashMap<String, Object>(body(60));
        b.put("occurrenceFrom", "2024-06-20T08:00:00Z");
        b.put("occurrenceTo", "2024-06-21T08:00:00Z");
        b.put("sections", new Object[] {Map.of("act", "IPC", "section", "420")});
        var res = mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(b)))
                .andExpect(status().isCreated()).andReturn();
        String id = json.readTree(res.getResponse().getContentAsString()).get("id").asText();
        mvc.perform(get("/api/firs/" + id).header("Authorization", clerk)).andExpect(status().isOk())
                .andExpect(jsonPath("$.occurrence_from").exists()).andExpect(jsonPath("$.occurrence_to").exists());
        // reported in October 2026 but done in June 2024: the old law, whatever the date of the report
        assertThat(db.sql("select fir_offence_law(?::uuid)").param(id).query(String.class).single()).isEqualTo("old");
        // a start without an end is allowed; none at all stays as before
        var from = new java.util.HashMap<String, Object>(body(61)); from.put("occurrenceFrom", "2026-09-30T08:00:00Z");
        mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(from)))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body(62))))
                .andExpect(status().isCreated());
    }

    @Test
    void theOffenceCannotEndBeforeItBeganOrFollowTheInformation() throws Exception {
        var reversed = new java.util.HashMap<String, Object>(body(70));
        reversed.put("occurrenceFrom", "2026-09-30T08:00:00Z"); reversed.put("occurrenceTo", "2026-09-29T08:00:00Z");
        mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(reversed)))
                .andExpect(status().isBadRequest()).andExpect(status().reason("The offence cannot end before it began."));
        for (String key : new String[] {"occurrenceFrom", "occurrenceTo"}) {
            var late = new java.util.HashMap<String, Object>(body(71));
            late.put(key, "2026-10-01T09:45:00Z");   // after the 09:30 information
            mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(late)))
                    .andExpect(status().isBadRequest()).andExpect(status().reason("The offence cannot be after the time the information was received."));
        }
        assertThat(db.sql("select count(*) from fir").query(Long.class).single()).isZero();
    }

    /**
     * Breaker, session 181: a section given at registration is a number, as the form and a section added later already require
     * (SectionController), so typed words or a name never sit in a section that goes to the AI briefings, the papers and the lists.
     */
    @Test
    void aSectionGivenAtRegistrationIsANumberNotTypedWords() throws Exception {
        for (String typed : new String[] {"302 victim Fictional Asha", "Fictional Asha", "318(4) ".repeat(10).trim(), "1" + "2".repeat(30)}) {
            var words = new java.util.HashMap<String, Object>(body(84));
            words.put("sections", new Object[] {Map.of("act", "BNS", "section", typed)});
            mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(words)))
                    .andExpect(status().isUnprocessableEntity()).andExpect(status().reason("Write the section as a number, like 103(1) or 21(b)."));
        }
        assertThat(db.sql("select count(*) from fir").query(Long.class).single()).isZero();
        var spaced = new java.util.HashMap<String, Object>(body(85));
        spaced.put("sections", new Object[] {Map.of("act", "BNS", "section", " 318(4) ")});
        mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(spaced)))
                .andExpect(status().isCreated());
        assertThat(db.sql("select section from fir_section").query(String.class).list()).containsExactly("318(4)");
    }

    /** Reviewer, session 182: a section without its number, or under a law no state has, is refused, not a server error. */
    @Test
    void aSectionWithoutItsNumberOrUnderAnUnknownLawIsRefusedNotAServerError() throws Exception {
        var missing = new java.util.HashMap<String, Object>(body(86));
        missing.put("sections", new Object[] {Map.of("act", "BNS")});
        mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(missing)))
                .andExpect(status().isBadRequest());
        var unknown = new java.util.HashMap<String, Object>(body(87));
        unknown.put("sections", new Object[] {Map.of("act", "Fictional Asha Act", "section", "3")});
        mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(unknown)))
                .andExpect(status().isBadRequest());   // the database's own rule (V57): only a national act or a law of the station's state
        assertThat(db.sql("select count(*) from fir").query(Long.class).single()).isZero();
    }

    /** Weekly review 21 Nov: the sections given at registration follow the offence date too, so an FIR never holds both laws. */
    @Test
    void theSectionsGivenAtRegistrationFollowTheOffenceDate() throws Exception {
        var oldWithBns = new java.util.HashMap<String, Object>(body(80));
        oldWithBns.put("occurrenceFrom", "2024-06-30T18:29:00Z");   // 23:59 IST on 30 June 2024: the IPC
        mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(oldWithBns)))
                .andExpect(status().isBadRequest()).andExpect(status().reason("The offence is before 1 July 2024, so the IPC applies, not the BNS (BNS 358)."));
        var newWithIpc = new java.util.HashMap<String, Object>(body(81));
        newWithIpc.put("occurrenceFrom", "2024-06-30T18:30:00Z");   // 00:00 IST on 1 July 2024: the BNS
        newWithIpc.put("sections", new Object[] {Map.of("act", "IPC", "section", "420")});
        mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(newWithIpc)))
                .andExpect(status().isBadRequest()).andExpect(status().reason("The offence is from 1 July 2024, so the BNS applies, not the IPC (BNS 358)."));
        assertThat(db.sql("select count(*) from fir").query(Long.class).single()).isZero();
        // a span over the day takes either law, and a section of another act is not checked
        var span = new java.util.HashMap<String, Object>(body(82));
        span.put("occurrenceFrom", "2024-06-25T08:00:00Z"); span.put("occurrenceTo", "2024-07-05T08:00:00Z");
        span.put("sections", new Object[] {Map.of("act", "IPC", "section", "420"), Map.of("act", "IT Act", "section", "66D")});
        mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(span)))
                .andExpect(status().isCreated());
        var newWithBns = new java.util.HashMap<String, Object>(body(83));
        newWithBns.put("occurrenceFrom", "2024-06-30T18:30:00Z");
        mvc.perform(post("/api/firs").header("Authorization", clerk).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(newWithBns)))
                .andExpect(status().isCreated());
    }
}
