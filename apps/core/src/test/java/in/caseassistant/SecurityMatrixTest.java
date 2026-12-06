package in.caseassistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Walks every route the application serves, so a new endpoint cannot ship without a sign-in rule: nothing answers
 * without a token except the login, and a signed-in outsider cannot read any case under /api/firs/{id}. Fictional data.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityMatrixTest {
    static final Set<String> PUBLIC = Set.of("POST /api/login");
    static final Set<String> ADMIN_ONLY = Set.of("GET /api/users", "GET /api/admin-actions", "GET /api/sign-ins", "GET /api/roles",
            "GET /api/ai-chain-head");

    @Autowired MockMvc mvc;
    @Autowired JdbcClient db;
    @Autowired JwtEncoder tokens;
    @Autowired RequestMappingHandlerMapping routes;
    String outsider;
    UUID fir;

    record Route(String method, String path) {
        String key() {
            return method + " " + path;
        }
    }

    List<Route> all() {
        var out = new ArrayList<Route>();
        routes.getHandlerMethods().forEach((info, handler) -> {
            if (info.getPathPatternsCondition() == null) return;
            for (var pattern : info.getPathPatternsCondition().getPatternValues())
                for (var m : info.getMethodsCondition().getMethods())
                    if (pattern.startsWith("/api")) out.add(new Route(m.name(), pattern));
        });
        return out;
    }

    String fill(String path) {
        return path.replaceAll("\\{firId}|\\{id}", fir.toString()).replaceAll("\\{[^}]+}", UUID.randomUUID().toString());
    }

    @BeforeEach
    void setUp() {
        db.sql("truncate fir, police_station, state_pack, app_user cascade").update();
        db.sql("insert into state_pack (code, name, version, languages) values ('IN','National','1',array['en'])").update();
        UUID station = db.sql("insert into police_station (state_code, district_id, name) values ('IN',district_id_of('IN','North'),'Fictional North PS') returning id").query(UUID.class).single();
        UUID other = db.sql("insert into police_station (state_code, district_id, name) values ('IN',district_id_of('IN','South'),'Fictional South PS') returning id").query(UUID.class).single();
        fir = db.sql("""
                insert into fir (station_id, fir_year, fir_no, gd_entry_no, registered_at, information_received_at,
                  contents_original, contents_language, action_taken)
                values (?,2026,9,'GD-5','2026-10-01T10:00Z','2026-10-01T09:00Z','Fictional complaint','en','investigate')
                returning id""").param(station).query(UUID.class).single();
        outsider = TestAuth.bearer(tokens, db.sql("insert into app_user (station_id, full_name, rank, role) values (?,'SI Fictional Far','SI','io') returning id")
                .param(other).query(UUID.class).single());
    }

    @Test
    void theApplicationHasRoutesAndEveryPublicOneIsOnTheList() {
        var keys = all().stream().map(Route::key).toList();
        assertThat(keys.size()).isGreaterThan(40);
        assertThat(keys).containsAll(PUBLIC);
    }

    @Test
    void nothingAnswersWithoutATokenExceptThePublicRoutes() throws Exception {
        for (Route r : all()) {
            if (PUBLIC.contains(r.key())) continue;
            int status = mvc.perform(request(HttpMethod.valueOf(r.method()), fill(r.path()))).andReturn().getResponse().getStatus();
            assertThat(status).as(r.key()).isEqualTo(401);
        }
    }

    @Test
    void aSignedInOutsiderCannotReadAnyCaseRecord() throws Exception {
        int checked = 0;
        for (Route r : all()) {
            if (!r.method().equals("GET") || !r.path().startsWith("/api/firs/{")) continue;
            int status = mvc.perform(request(HttpMethod.GET, fill(r.path())).header("Authorization", outsider)).andReturn().getResponse().getStatus();
            assertThat(status).as(r.key()).isEqualTo(404);
            checked++;
        }
        assertThat(checked).isGreaterThan(15);
    }

    @Test
    void noListOutsideTheCaseRoutesShowsAnOutsiderTheCase() throws Exception {
        // weekly test audit 7 Nov: the lists added this week (property, court, lab requests, supervisor, audit, pack changes)
        // each had their own tests; this walks every GET route without a path variable, so a new list is checked too
        UUID io = db.sql("insert into app_user (station_id, full_name, rank, role) select station_id, 'SI Fictional Near', 'SI', 'io' from fir where id = ? returning id")
                .param(fir).query(UUID.class).single();
        UUID item = db.sql("insert into evidence_item (fir_id, label, description, kind, seized_at, seizure_memo) values (?, 'E-09', 'Fictional seized item', 'physical', '2026-10-02T10:00Z', 'SM-9') returning id")
                .param(fir).query(UUID.class).single();
        db.sql("insert into court_event (fir_id, kind, on_date, recorded_by) values (?, 'cognizance', '2026-10-20', ?)").params(fir, io).update();
        db.sql("insert into expert_request (fir_id, kind, subject, sent_to, sent_on, evidence_item_id, recorded_by) values (?, 'forensic', 'Fictional test', 'Fictional Lab', '2026-10-03', ?, ?)")
                .params(fir, item, io).update();
        // weekly review 5 Dec 2026: rows for the week's lists (custody clock, money holds, notice replies, property out, court
        // calendar), so the walk below is not empty there; the case's own IO sees each of them, the outsider none
        db.sql("update fir set io_id = ? where id = ?").params(io, fir).update();
        UUID accused = db.sql("insert into person (fir_id, role, label, full_name) values (?, 'accused', 'A1', 'Fictional Held Accused') returning id").param(fir).query(UUID.class).single();
        db.sql("""
                insert into arrest (person_id, arrested_at, place, grounds, informed_name, arresting_officer, max_punishment)
                values (?, now() - interval '3 hours', 'Fictional place', array['Fictional ground'], 'Fictional relative', ?, 'less_than_10_years')""").params(accused, io).update();
        String notice = "insert into notice (fir_id, kind, addressee, items_requested, body, status, signed_by, issued_at, reply_due_on) values (?, ?, ?, array['Fictional item'], 'Fictional text.', 'sent', ?, now() - interval '20 days', ist_date(now()) - 5)";
        db.sql(notice).params(fir, "BNSS_94", "Fictional Late Bank", io).update();
        db.sql(notice).params(fir, "BNSS_106", "Fictional Freeze Bank", io).update();
        db.sql("insert into custody_event (item_id, at, handed_by, received_by, location, purpose, seal_intact, place) values (?, now() - interval '1 day', 'Fictional A', 'Fictional B', 'Fictional Lab shelf', 'Fictional test', true, 'lab')")
                .param(item).update();
        db.sql("insert into court_event (fir_id, kind, on_date, recorded_by) values (?, 'charge_framing', ist_date(now()) + 3, ?)").params(fir, io).update();
        String near = TestAuth.bearer(tokens, io);
        for (String list : List.of("/api/custody", "/api/money-holds", "/api/notice-replies", "/api/property/out", "/api/court-calendar"))
            assertThat(mvc.perform(get(list).header("Authorization", near)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                    .as(list).contains(fir.toString());
        int checked = 0;
        for (Route r : all()) {
            if (!r.method().equals("GET") || r.path().contains("{")) continue;
            var res = mvc.perform(get(r.path()).header("Authorization", outsider)).andReturn().getResponse();
            if (res.getStatus() == 200) checked++;
            assertThat(res.getContentAsString()).as(r.key()).doesNotContain(fir.toString()).doesNotContain(item.toString()).doesNotContain("Fictional seized item")
                    .doesNotContain("Fictional Held Accused").doesNotContain("Fictional Late Bank").doesNotContain("Fictional Freeze Bank")
                    .doesNotContain("Fictional Lab shelf").doesNotContain("\"fir_no\":9,");
        }
        assertThat(checked).isGreaterThan(8);
    }

    @Test
    void aStationsListsAndWritesAreRefusedToAnOfficerOfAnotherStation() throws Exception {
        // weekly test audit 28 Nov: the lists that need a stationId answered 400 above and so were never tried with one, and
        // the write routes of the 112 events and the duty roster were not walked. Here each is tried with the FIR's station
        // and with real ids of that station, as an IO of another station.
        UUID station = db.sql("select station_id from fir where id = ?").param(fir).query(UUID.class).single();
        UUID desk = db.sql("insert into app_user (station_id, full_name, rank, role) values (?, 'HC Fictional Desk', 'HC', 'front_desk') returning id").param(station).query(UUID.class).single();
        UUID event = db.sql("""
                insert into call112_event (station_id, received_at, place, kind, caller_name, details, entered_by)
                values (?, now() - interval '10 minutes', 'Fictional Chowk', 'woman_in_distress', 'Fictional Caller', 'Fictional words of the call', ?) returning id""")
                .params(station, desk).query(UUID.class).single();
        UUID duty = db.sql("insert into duty_assignment (station_id, officer_id, on_date, kind, shift, post, recorded_by) values (?,?,ist_date(now()) + 2,'duty','night','beat',?) returning id")
                .params(station, desk, desk).query(UUID.class).single();
        int lists = 0, writes = 0;
        for (Route r : all()) {
            if (!r.method().equals("GET") || r.path().contains("{")) continue;
            if (mvc.perform(get(r.path()).header("Authorization", outsider)).andReturn().getResponse().getStatus() != 400) continue;
            var res = mvc.perform(get(r.path() + "?stationId=" + station + "&id=" + desk + "&firId=" + fir).header("Authorization", outsider)).andReturn().getResponse();
            assertThat(res.getStatus()).as(r.key()).isBetween(400, 499);
            assertThat(res.getContentAsString()).as(r.key()).doesNotContain("Fictional Caller").doesNotContain(fir.toString()).doesNotContain(duty.toString());
            lists++;
        }
        String counts = "select (select count(*) from call112_ack) + (select count(*) from call112_opened) + (select count(*) from call112_sent)"
                + " + (select count(*) from duty_assignment) + (select count(*) from duty_assignment_cancel) + (select count(*) from duty_swap) + (select count(*) from complaint)";
        long before = db.sql(counts).query(Long.class).single();
        for (Route r : all()) {
            if (r.method().equals("GET") || !(r.path().startsWith("/api/calls-112") || r.path().startsWith("/api/duty-roster"))) continue;
            String path = r.path().replace("/api/calls-112/{id}", "/api/calls-112/" + event).replace("/api/duty-roster/{id}", "/api/duty-roster/" + duty)
                    .replaceAll("\\{[^}]+}", UUID.randomUUID().toString());
            String body = "{\"stationId\":\"" + station + "\",\"officerId\":\"" + desk + "\",\"as\":\"complaint\",\"complaintKind\":\"other\",\"textLanguage\":\"en\","
                    + "\"reason\":\"Fictional reason of ten\",\"giveId\":\"" + duty + "\",\"takeId\":\"" + duty + "\",\"approve\":true}";
            int status = mvc.perform(request(HttpMethod.valueOf(r.method()), path).header("Authorization", outsider).contentType("application/json").content(body))
                    .andReturn().getResponse().getStatus();
            assertThat(status).as(r.key()).isBetween(400, 499);
            writes++;
        }
        assertThat(lists).isGreaterThanOrEqualTo(5);
        assertThat(writes).isGreaterThanOrEqualTo(7);
        assertThat(db.sql(counts).query(Long.class).single()).isEqualTo(before);
    }

    @Test
    void anEncodedLetterOrAHeadRequestDoesNotGetAnOutsiderPastTheCaseTeamCheck() throws Exception {
        // regression (weekly review 31 Oct): the check read the raw URI, so /api/fir%73/{id}/... skipped it; HEAD was not checked
        int checked = 0;
        for (Route r : all()) {
            if (!r.method().equals("GET") || !r.path().startsWith("/api/firs/{")) continue;
            String path = fill(r.path());
            for (String p : new String[] {path.replaceFirst("/api/firs/", "/api/fir%73/"), path.replaceFirst("/api/firs/", "/api/%66irs/")}) {
                int status = mvc.perform(request(HttpMethod.GET, java.net.URI.create(p)).header("Authorization", outsider)).andReturn().getResponse().getStatus();
                assertThat(status).as(p).isIn(400, 404);
            }
            int head = mvc.perform(request(HttpMethod.HEAD, path).header("Authorization", outsider)).andReturn().getResponse().getStatus();
            assertThat(head).as("HEAD " + r.key()).isEqualTo(404);
            checked++;
        }
        assertThat(checked).isGreaterThan(15);
    }

    @Test
    void noWriteToACaseOrAComplaintSucceedsForASignedInOutsider() throws Exception {
        // every write route under /api/firs/{id} and /api/complaints/{id}, with an empty body: never a success, nothing written
        UUID complaint = db.sql("""
                insert into complaint (station_id, received_at, mode, informant_name, kind, text_original, text_language, recorded_by)
                select f.station_id, now(), 'written', 'Fictional Informant', 'other', 'Fictional words', 'en', u.id
                from fir f, app_user u where f.id = ? limit 1 returning id""").param(fir).query(UUID.class).single();
        String counts = "select (select count(*) from person) + (select count(*) from arrest) + (select count(*) from notice) + (select count(*) from evidence_item)"
                + " + (select count(*) from complaint_step) + (select count(*) from victim_update) + (select count(*) from fir_io_assignment)"
                + " + (select count(*) from case_playbook) + (select count(*) from chargesheet) + (select count(*) from closure_report)";
        long before = db.sql(counts).query(Long.class).single();
        int checked = 0;
        for (Route r : all()) {
            if (r.method().equals("GET") || !(r.path().startsWith("/api/firs/{") || r.path().startsWith("/api/complaints/{"))) continue;
            String path = fill(r.path());
            if (r.path().startsWith("/api/complaints/{")) path = r.path().replaceFirst("\\{id}", complaint.toString()).replaceAll("\\{[^}]+}", UUID.randomUUID().toString());
            int status = mvc.perform(request(HttpMethod.valueOf(r.method()), path).header("Authorization", outsider)
                    .contentType("application/json").content("{}")).andReturn().getResponse().getStatus();
            assertThat(status).as(r.key()).isBetween(400, 499);
            checked++;
        }
        assertThat(checked).isGreaterThan(15);
        assertThat(db.sql(counts).query(Long.class).single()).isEqualTo(before);
        assertThat(db.sql("select signed_at is null and outcome is null and text_original = 'Fictional words' from complaint where id = ?").param(complaint).query(Boolean.class).single()).isTrue();
    }

    @Test
    void loadingExistingRecordsIsRefusedToAnOrdinaryOfficerAndBatchesAreInvisibleToThem() throws Exception {
        assertThat(all().stream().map(Route::key)).contains("GET /api/imports/profiles", "POST /api/imports/inspect", "POST /api/imports",
                "POST /api/imports/{id}/commit", "POST /api/imports/{id}/undo", "POST /api/imports/{id}/discard");
        mvc.perform(request(HttpMethod.GET, "/api/imports/profiles").header("Authorization", outsider)).andExpect(status().isForbidden());
        mvc.perform(request(HttpMethod.POST, "/api/imports/inspect").header("Authorization", outsider).contentType("application/json")
                .content("{\"profile\":\"fir-generic\",\"csv\":\"a\\nb\"}")).andExpect(status().isForbidden());
        for (String tail : new String[] {"", "/rows", "/errors.csv"})
            mvc.perform(request(HttpMethod.GET, "/api/imports/" + UUID.randomUUID() + tail).header("Authorization", outsider)).andExpect(status().isNotFound());
    }

    @Test
    void adminRoutesRefuseAnOrdinaryOfficer() throws Exception {
        for (String key : ADMIN_ONLY) {
            var parts = key.split(" ");
            assertThat(all().stream().map(Route::key)).as("route exists: " + key).contains(key);
            int status = mvc.perform(request(HttpMethod.valueOf(parts[0]), parts[1]).header("Authorization", outsider)).andReturn().getResponse().getStatus();
            assertThat(status).as(key).isEqualTo(403);
        }
    }
}
