package in.caseassistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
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

/** Loading existing FIRs from a file. Fictional states, stations, officers and people only. */
@SpringBootTest
@AutoConfigureMockMvc
class ImportApiTest {
    static final String HEAD = "FIR No,Registration Date,Sections,Brief Facts,IO,Complainant,Victim,Accused,GD No,Status\n";
    static final String GOOD = HEAD
            + "1,05/03/2024 10:00,IPC 379,Fictional phone theft,io.one,Fictional Complainant,,Fictional Accused One; Fictional Accused Two,GD-1,open\n"
            + "2,06/03/2024 11:00,IPC 376,Fictional case,io.one,Fictional Complainant Two,Fictional Victim,,GD-2,closed\n";

    @Autowired MockMvc mvc;
    @Autowired JdbcClient db;
    @Autowired ObjectMapper json;
    @Autowired JwtEncoder tokens;
    @Autowired Modules modules;
    @Autowired Policies policies;
    @Autowired javax.sql.DataSource dataSource;
    UUID s1, s2, s3, sx, ioUser;
    String sho1, sho2, sp, stateAdmin, platformAdmin, io, otherStateAdmin;

    UUID station(String state, String district, String name) {
        return db.sql("insert into police_station (state_code, district_id, name) values (?,district_id_of(?,?),?) returning id").params(state, state, district, name).query(UUID.class).single();
    }

    UUID user(String role, UUID station, String name, String username) {
        return db.sql("insert into app_user (station_id, full_name, rank, role, username) values (?,?,'Insp',?,?) returning id")
                .params(station, name, role, username).query(UUID.class).single();
    }

    String bearer(UUID user) {
        return TestAuth.bearer(tokens, user);
    }

    @BeforeEach
    void setUp() {
        db.sql("truncate fir, police_station, state_pack, app_user, import_batch cascade").update();
        db.sql("insert into state_pack (code, name, version, languages) values ('IN','National','1',array['en']), ('XX','Other','1',array['en'])").update();
        s1 = station("IN", "North", "Fictional North PS");
        s2 = station("IN", "North", "Fictional North Two PS");
        s3 = station("IN", "South", "Fictional South PS");
        sx = station("XX", "East", "Fictional East PS");
        ioUser = user("io", s1, "Fictional IO One", "io.one");
        io = bearer(ioUser);
        sho1 = bearer(user("sho", s1, "Fictional SHO One", "sho.one"));
        sho2 = bearer(user("sho", s2, "Fictional SHO Two", "sho.two"));
        sp = bearer(user("sp", s1, "Fictional SP North", "sp.north"));
        stateAdmin = bearer(user("state_admin", s1, "Fictional State Admin", "admin.in"));
        platformAdmin = bearer(user("state_admin", null, "Fictional Platform Admin", "admin.all"));
        otherStateAdmin = bearer(user("state_admin", sx, "Fictional Other State Admin", "admin.xx"));
    }

    ResultActions send(String who, String path, Object body) throws Exception {
        return mvc.perform(post(path).header("Authorization", who).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    Map<String, Object> stageBody(UUID station, String csv) {
        var m = new LinkedHashMap<String, Object>();
        m.put("stationId", station);
        m.put("profile", "fir-generic");
        m.put("complaintLanguage", "en");
        m.put("filename", "old-firs.csv");
        m.put("csv", csv);
        return m;
    }

    UUID stage(String who, UUID station, String csv) throws Exception {
        var out = json.readTree(send(who, "/api/imports", stageBody(station, csv)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        return UUID.fromString(out.get("id").asText());
    }

    ResultActions commit(String who, UUID batch) throws Exception {
        return send(who, "/api/imports/" + batch + "/commit", Map.of("authority", "Order 12/2026 of the Fictional SP"));
    }

    @Test
    void anAccusedWithTheSameNameAsOneInAnotherFirIsFlaggedNotMerged() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD)).andExpect(status().isOk());
        String next = HEAD + "5,10/03/2024 10:00,IPC 379,Fictional theft,,,,fictional  ACCUSED one.,GD-5,open\n"
                + "6,11/03/2024 10:00,IPC 379,Fictional theft,,,,Fictional Accused One,GD-6,open\n"
                + "7,12/03/2024 10:00,IPC 379,Fictional theft,,,,Fictional Other Person,GD-7,open\n";
        UUID b = stage(sho1, s1, next);
        mvc.perform(get("/api/imports/" + b).header("Authorization", sho1)).andExpect(jsonPath("$.rows_warning").value(2)).andExpect(jsonPath("$.rows_ok").value(1));
        mvc.perform(get("/api/imports/" + b + "/rows?status=warning").header("Authorization", sho1))
                .andExpect(jsonPath("$[0].messages[?(@.field=='accused_names')].text").value(org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.containsString("FIR 2024/1"))))
                .andExpect(jsonPath("$[1].messages[?(@.field=='accused_names')].text").value(org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.containsString("FIR 2024/1"))));
        commit(sho1, b).andExpect(status().isOk()).andExpect(jsonPath("$.rows_imported").value(3));
        assertThat(db.sql("select count(*) from person where full_name = 'Fictional Accused One'").query(Long.class).single()).isEqualTo(2);
        assertThat(db.sql("select count(*) from person where role = 'accused' and import_batch_id = ?").param(b).query(Long.class).single()).isEqualTo(3);
    }

    @Test
    void theSameNameInAnotherStationIsNotFlagged() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD)).andExpect(status().isOk());
        UUID b = stage(sho2, s2, HEAD + "1,10/03/2024 10:00,IPC 379,Fictional theft,,,,Fictional Accused One,GD-5,open\n");
        mvc.perform(get("/api/imports/" + b).header("Authorization", sho2)).andExpect(jsonPath("$.rows_warning").value(0)).andExpect(jsonPath("$.rows_ok").value(1));
    }

    @Test
    void theColumnsAreSuggestedFromTheHeader() throws Exception {
        send(sho1, "/api/imports/inspect", Map.of("profile", "fir-generic", "csv", GOOD)).andExpect(status().isOk())
                .andExpect(jsonPath("$.rows").value(2)).andExpect(jsonPath("$.suggested.fir_no").value("FIR No"))
                .andExpect(jsonPath("$.suggested.io_username").value("IO")).andExpect(jsonPath("$.required[0]").exists());
        mvc.perform(get("/api/imports/profiles").header("Authorization", sho1)).andExpect(status().isOk()).andExpect(jsonPath("$[?(@.id=='fir-generic')]").isNotEmpty());
    }

    @Test
    void aFileIsStagedAndCheckedAndNothingReachesTheCasesYet() throws Exception {
        String csv = GOOD + "3,31/02/2024,,,,,,,,\n1,07/03/2024,,,,,,,,\n4,08/03/2024 09:00,,,,,,,,,,extra\n";
        UUID b = stage(sho1, s1, csv);
        mvc.perform(get("/api/imports/" + b).header("Authorization", sho1)).andExpect(jsonPath("$.status").value("staged"))
                .andExpect(jsonPath("$.rows_total").value(5)).andExpect(jsonPath("$.rows_ok").value(2)).andExpect(jsonPath("$.rows_error").value(3))
                .andExpect(jsonPath("$.created_by_name").value("Fictional SHO One")).andExpect(jsonPath("$.file_sha256").value(ImportController.sha(csv)));
        assertThat(db.sql("select count(*) from fir").query(Long.class).single()).isZero();
        mvc.perform(get("/api/imports/" + b + "/rows?status=error").header("Authorization", sho1)).andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].messages[0].level").value("error")).andExpect(jsonPath("$[0].raw.['FIR No']").value("3"));
        mvc.perform(get("/api/imports/" + b + "/rows").header("Authorization", sho1)).andExpect(jsonPath("$.length()").value(5));
        String errors = mvc.perform(get("/api/imports/" + b + "/errors.csv").header("Authorization", sho1)).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv")).andReturn().getResponse().getContentAsString();
        assertThat(errors).contains("\"row\",\"status\",\"field\",\"problem\"").contains("same FIR number as row 1").contains("more values than the header");
        mvc.perform(get("/api/imports").header("Authorization", sho1)).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void aSectionsCellWithThousandsOfClausesIsKeptAsOtherAndDoesNotBreakTheCheck() throws Exception {
        UUID b = stage(sho1, s1, HEAD + "1,05/03/2024 10:00,IPC 420" + "(a)".repeat(5000) + ",Fictional phone theft,io.one,Fictional Complainant,,,GD-1,open\n");
        mvc.perform(get("/api/imports/" + b + "/rows").header("Authorization", sho1)).andExpect(jsonPath("$[0].status").value("warning"))
                .andExpect(jsonPath("$[0].messages[?(@.field == 'sections')].level").value("warning"));
    }

    @Test
    void approvingImportsTheGoodRowsWithPeopleSectionsAndTheIo() throws Exception {
        UUID b = stage(sho1, s1, GOOD + "9,xx,,,,,,,,\n");
        commit(sho1, b).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("imported")).andExpect(jsonPath("$.rows_imported").value(2))
                .andExpect(jsonPath("$.approved_by_name").value("Fictional SHO One")).andExpect(jsonPath("$.authority_note").value("Order 12/2026 of the Fictional SP"));
        var firs = db.sql("select fir_no, io_id, concluded, contents_language, gd_entry_no, import_batch_id from fir order by fir_no").query().listOfRows();
        assertThat(firs).hasSize(2);
        assertThat(firs.get(0)).containsEntry("io_id", ioUser).containsEntry("concluded", false).containsEntry("contents_language", "en").containsEntry("gd_entry_no", "GD-1");
        assertThat(firs.get(1)).containsEntry("concluded", true);
        assertThat(db.sql("select count(*) from person where import_batch_id = ?").param(b).query(Long.class).single()).isEqualTo(5);
        assertThat(db.sql("select count(*) from fir_section").query(Long.class).single()).isEqualTo(2);
        assertThat(db.sql("select count(*) from fir_io_assignment").query(Long.class).single()).isZero();
        assertThat(db.sql("select count(*) from import_row where batch_id = ? and (raw is not null or parsed is not null)").param(b).query(Long.class).single())
                .as("personal data leaves staging").isZero();
        assertThat(db.sql("select count(*) from import_row where batch_id = ? and status = 'imported'").param(b).query(Long.class).single()).isEqualTo(2);
        commit(sho1, b).andExpect(status().isConflict());
    }

    @Test
    void legacyRapeCasesAreMaskedAndConcludedCasesHaveNoLiveDeadlines() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        UUID masked = db.sql("select id from fir where fir_no = 2").query(UUID.class).single();
        UUID open = db.sql("select id from fir where fir_no = 1").query(UUID.class).single();
        assertThat(db.sql("select display_name from person_public where fir_id = ? and role = 'victim'").param(masked).query(String.class).single()).isEqualTo("Victim V1");
        assertThat(db.sql("select identity_protected_case(?)").param(open).query(Boolean.class).single()).isFalse();
        assertThat(db.sql("select count(*) from case_deadline where fir_id = ?").param(masked).query(Long.class).single()).isZero();
        assertThat(db.sql("select count(*) from case_deadline where fir_id = ? and kind = 'victim_progress_update'").param(open).query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void theSameFileAgainIsSkippedAndADifferentRowWithTheSameNumberIsNeverOverwritten() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        String changed = HEAD + "1,05/03/2024 10:00,IPC 379,A different story,io.one,,,,GD-1,open\n" + GOOD.substring(GOOD.indexOf("\n2,") + 1);
        UUID again = stage(sho1, s1, changed);
        mvc.perform(get("/api/imports/" + again).header("Authorization", sho1)).andExpect(jsonPath("$.rows_duplicate").value(2)).andExpect(jsonPath("$.rows_ok").value(0));
        mvc.perform(get("/api/imports/" + again + "/rows?status=duplicate").header("Authorization", sho1))
                .andExpect(jsonPath("$[0].messages[*].text").value(org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.containsString("differs"))))
                .andExpect(jsonPath("$[1].messages[*].text").value(org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.containsString("Already imported"))));
        commit(sho1, again).andExpect(status().isConflict());
        assertThat(db.sql("select contents_original from fir where fir_no = 1").query(String.class).single()).isEqualTo("Fictional phone theft");
    }

    @Test
    void anFirTakenBetweenStagingAndApprovalIsSkippedNotOverwritten() throws Exception {
        UUID b = stage(sho1, s1, GOOD);
        db.sql("""
                insert into fir (station_id, fir_year, fir_no, gd_entry_no, registered_at, information_received_at, contents_original, contents_language, action_taken)
                values (?,2024,1,'GD-X','2024-03-05T04:00Z','2024-03-05T04:00Z','Fictional live FIR','en','investigate')""").param(s1).update();
        commit(sho1, b).andExpect(jsonPath("$.rows_imported").value(1));
        assertThat(db.sql("select contents_original from fir where fir_no = 1").query(String.class).single()).isEqualTo("Fictional live FIR");
        assertThat(db.sql("select count(*) from import_row where batch_id = ? and status = 'skipped'").param(b).query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void anIoMovedToAnotherStationBeforeApprovalIsNotNamedOnTheImportedFirs() throws Exception {
        UUID b = stage(sho1, s1, GOOD);
        db.sql("update app_user set station_id = ? where id = ?").params(s3, ioUser).update();   // transferred between check and approval
        commit(sho1, b).andExpect(status().isOk()).andExpect(jsonPath("$.rows_imported").value(2));
        assertThat(db.sql("select count(*) from fir where io_id is not null").query(Long.class).single()).as("left for the SHO to assign").isZero();
    }

    @Test
    void whoMayLoadRecordsForWhichStation() throws Exception {
        send(io, "/api/imports", stageBody(s1, GOOD)).andExpect(status().isForbidden());
        send(sho1, "/api/imports", stageBody(s2, GOOD)).andExpect(status().isForbidden());
        send(sho2, "/api/imports", stageBody(s1, GOOD)).andExpect(status().isForbidden());
        send(sp, "/api/imports", stageBody(s3, GOOD)).andExpect(status().isForbidden());
        send(otherStateAdmin, "/api/imports", stageBody(s1, GOOD)).andExpect(status().isForbidden());
        send(stateAdmin, "/api/imports", stageBody(sx, GOOD)).andExpect(status().isForbidden());
        for (String who : new String[] {sp, stateAdmin, platformAdmin}) send(who, "/api/imports", stageBody(s2, GOOD)).andExpect(status().isCreated());
        send(platformAdmin, "/api/imports", stageBody(sx, GOOD)).andExpect(status().isCreated());
        send(io, "/api/imports/inspect", Map.of("profile", "fir-generic", "csv", GOOD)).andExpect(status().isForbidden());
        mvc.perform(get("/api/imports/profiles").header("Authorization", io)).andExpect(status().isForbidden());
    }

    @Test
    void aBatchIsInvisibleToThoseWhoMayNotLoadForItsStation() throws Exception {
        UUID b = stage(sho1, s1, GOOD);
        for (String who : new String[] {sho2, io, otherStateAdmin}) {
            mvc.perform(get("/api/imports/" + b).header("Authorization", who)).andExpect(status().isNotFound());
            mvc.perform(get("/api/imports/" + b + "/rows").header("Authorization", who)).andExpect(status().isNotFound());
            mvc.perform(get("/api/imports/" + b + "/errors.csv").header("Authorization", who)).andExpect(status().isNotFound());
            commit(who, b).andExpect(status().isNotFound());
            send(who, "/api/imports/" + b + "/discard", Map.of()).andExpect(status().isNotFound());
            send(who, "/api/imports/" + b + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isNotFound());
            mvc.perform(get("/api/imports").header("Authorization", who)).andExpect(jsonPath("$.length()").value(0));
        }
        mvc.perform(get("/api/imports").header("Authorization", sp)).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/imports")).andExpect(status().isUnauthorized());
    }

    @Test
    void badRequestsAreRefusedBeforeAnythingIsStored() throws Exception {
        send(sho1, "/api/imports", stageBody(s1, "")).andExpect(status().isBadRequest());
        send(sho1, "/api/imports", stageBody(s1, HEAD)).andExpect(status().isBadRequest());
        send(sho1, "/api/imports", stageBody(s1, "a,b\n\"x,1")).andExpect(status().isBadRequest());
        send(sho1, "/api/imports", stageBody(s1, "Colour,Size\nred,big")).andExpect(status().isBadRequest());
        var body = stageBody(s1, GOOD);
        body.put("profile", "nope");
        send(sho1, "/api/imports", body).andExpect(status().isBadRequest());
        body.put("profile", "fir-generic");
        body.put("mapping", Map.of("fir_no", "FIR No", "registered_at", "No such column"));
        send(sho1, "/api/imports", body).andExpect(status().isBadRequest());
        body.put("mapping", Map.of("fir_no", "FIR No", "registered_at", "Registration Date"));
        send(sho1, "/api/imports", body).andExpect(status().isCreated());
        body.put("complaintLanguage", "English!");
        send(sho1, "/api/imports", body).andExpect(status().isBadRequest());
        send(sho1, "/api/imports/inspect", Map.of("profile", "nope", "csv", GOOD)).andExpect(status().isBadRequest());
        send(sho1, "/api/imports", stageBody(s1, HEAD + "1,05/03/2024\n".repeat(ImportController.MAX_ROWS + 1))).andExpect(status().isPayloadTooLarge());
        assertThat(db.sql("select count(*) from import_batch").query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void approvalNeedsTheAuthorityAndAtLeastOneGoodRow() throws Exception {
        UUID b = stage(sho1, s1, GOOD);
        send(sho1, "/api/imports/" + b + "/commit", Map.of("authority", "short")).andExpect(status().isBadRequest());
        UUID bad = stage(sho1, s1, HEAD + "x,y\n");
        commit(sho1, bad).andExpect(status().isConflict());
        assertThat(db.sql("select status from import_batch where id = ?").param(bad).query(String.class).single()).isEqualTo("staged");
    }

    @Test
    void aStagedBatchCanBeDiscardedAndItsDataIsRemoved() throws Exception {
        UUID b = stage(sho1, s1, GOOD);
        send(sho1, "/api/imports/" + b + "/discard", Map.of()).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("discarded"));
        assertThat(db.sql("select count(*) from import_row where batch_id = ? and (raw is not null or parsed is not null)").param(b).query(Long.class).single()).isZero();
        send(sho1, "/api/imports/" + b + "/discard", Map.of()).andExpect(status().isConflict());
        commit(sho1, b).andExpect(status().isConflict());
        assertThat(db.sql("select count(*) from fir").query(Long.class).single()).isZero();
    }

    @Test
    void anImportCanBeUndoneUntilWorkIsRecordedOnIt() throws Exception {
        UUID b = stage(sho1, s1, GOOD);
        send(sho1, "/api/imports/" + b + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isConflict());
        commit(sho1, b);
        send(sho1, "/api/imports/" + b + "/undo", Map.of("reason", "short")).andExpect(status().isBadRequest());
        UUID fir = db.sql("select id from fir where fir_no = 1").query(UUID.class).single();
        db.sql("insert into fir_io_assignment (fir_id, to_io, assigned_by) values (?,?,?)").params(fir, ioUser, ioUser).update();
        send(sho1, "/api/imports/" + b + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isConflict());
        assertThat(db.sql("select status from import_batch where id = ?").param(b).query(String.class).single()).isEqualTo("imported");
        assertThat(db.sql("select count(*) from fir").query(Long.class).single()).isEqualTo(2);
    }

    @Test
    void undoRefusesOnceAnOfficerAddedASectionToAnImportedFir() throws Exception {
        UUID b = stage(sho1, s1, GOOD);
        commit(sho1, b);
        UUID fir = db.sql("select id from fir where fir_no = 1").query(UUID.class).single();
        db.sql("""
                insert into fir_section (fir_id, act, section, chosen_by, added_at, reason)
                values (?, 'IPC', '506', ?, clock_timestamp(), 'Fictional reason for the added section')""")
                .params(fir, ioUser).update();
        send(sho1, "/api/imports/" + b + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isConflict())
                .andExpect(status().reason("Sections were added to some of these FIRs, so the batch cannot be undone."));
        assertThat(db.sql("select count(*) from fir_section where added_at is not null").query(Long.class).single()).isEqualTo(1);
        assertThat(db.sql("select status from import_batch where id = ?").param(b).query(String.class).single()).isEqualTo("imported");
    }

    @Test
    void undoWaitsForASectionAnOfficerIsAddingAtThatMomentAndThenRefuses() throws Exception {
        UUID b = stage(sho1, s1, GOOD);
        commit(sho1, b);
        UUID fir = db.sql("select id from fir where fir_no = 1").query(UUID.class).single();
        undoWhileWriting(b, "insert into fir_section (fir_id, act, section, chosen_by, added_at, reason) values (?, 'IPC', '506', '" + ioUser
                + "', clock_timestamp(), 'Fictional reason for the added section')", fir, "Sections were added to some of these FIRs, so the batch cannot be undone.");
        assertThat(db.sql("select count(*) from fir_section where fir_id = ? and added_at is not null").param(fir).query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void undoRefusesWhenSomeoneAddedAPersonAndOtherwiseRemovesTheBatch() throws Exception {
        UUID b = stage(sho1, s1, GOOD);
        commit(sho1, b);
        UUID fir = db.sql("select id from fir where fir_no = 1").query(UUID.class).single();
        db.sql("insert into person (fir_id, role, full_name) values (?, 'witness', 'Fictional Added Witness')").param(fir).update();
        send(sho1, "/api/imports/" + b + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isConflict());
        db.sql("delete from person where full_name = 'Fictional Added Witness'").update();
        send(sho1, "/api/imports/" + b + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("undone"))
                .andExpect(jsonPath("$.undone_by_name").value("Fictional SHO One")).andExpect(jsonPath("$.undo_reason").value("Wrong file uploaded"));
        assertThat(db.sql("select count(*) from fir").query(Long.class).single()).isZero();
        assertThat(db.sql("select count(*) from person").query(Long.class).single()).isZero();
        send(sho1, "/api/imports/" + b + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isConflict());
    }

    @Test
    void batchRecordsCannotBeDeleted() {
        UUID b = db.sql("""
                insert into import_batch (station_id, entity, profile, filename, file_sha256, complaint_language, rows_total, created_by)
                values (?,'fir','fir-generic','f.csv','00','en',0,?) returning id""").params(s1, ioUser).query(UUID.class).single();
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> db.sql("delete from import_batch where id = ?").param(b).update()).hasMessageContaining("kept as written");
    }

    // ---- arrests file ----------------------------------------------------------------------------------------------

    static final String AHEAD = "FIR No,Accused,Arrested On,Place,Grounds,Person Informed,Arrested By,First Remand,Released,Release Type,Punishment Class\n";
    static final String ARRESTS = AHEAD
            + "1,Fictional Accused One,06/03/2024 18:30,Fictional Chowk,Theft,Fictional Relative,io.one,07/03/2024,,,less_than_10_years\n"
            + "1,Fictional Accused Two,06/03/2024,,,,,07/03/2024,15/03/2024,bail,less_than_10_years\n"
            + "2,Fictional Stranger,06/03/2024,,,,,,,,less_than_10_years\n"
            + "9,Fictional Accused One,06/03/2024,,,,,,,,less_than_10_years\n";

    UUID stageArrests(String who, UUID station, String csv) throws Exception {
        var body = stageBody(station, csv);
        body.put("profile", "arrest-generic");
        body.put("filename", "old-arrests.csv");
        return UUID.fromString(json.readTree(send(who, "/api/imports", body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText());
    }

    UUID firId(int no) {
        return db.sql("select id from fir where fir_no = ?").param(no).query(UUID.class).single();
    }

    @Test
    void arrestsAreCheckedAgainstTheFirsAndLoadedAsTheOldRecordHasThem() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD)).andExpect(status().isOk());
        UUID b = stageArrests(sho1, s1, ARRESTS);
        mvc.perform(get("/api/imports/" + b).header("Authorization", sho1)).andExpect(jsonPath("$.entity").value("arrest"))
                .andExpect(jsonPath("$.rows_warning").value(2)).andExpect(jsonPath("$.rows_error").value(2));
        assertThat(db.sql("select count(*) from arrest").query(Long.class).single()).as("nothing before approval").isZero();
        mvc.perform(get("/api/imports/" + b + "/rows?status=error").header("Authorization", sho1))
                .andExpect(jsonPath("$[0].messages[0].text").value(org.hamcrest.Matchers.containsString("No accused of this name")))
                .andExpect(jsonPath("$[1].messages[0].text").value(org.hamcrest.Matchers.containsString("Load the FIR file first")));
        commit(sho1, b).andExpect(status().isOk()).andExpect(jsonPath("$.rows_imported").value(2));
        assertThat(db.sql("select count(*) from arrest where import_batch_id = ?").param(b).query(Long.class).single()).isEqualTo(2);
        var one = db.sql("""
                select a.*, ist_date(a.arrested_at) as day from arrest a join person p on p.id = a.person_id where p.full_name = 'Fictional Accused One'""").query().singleRow();
        assertThat(one.get("place")).isEqualTo("Fictional Chowk");
        assertThat(one.get("arresting_officer")).isEqualTo(ioUser);
        assertThat(one.get("first_remand_on").toString()).isEqualTo("2024-03-07");
        assertThat(one.get("remand_recorded_by")).as("the approver entered it").isNotNull();
        assertThat(one.get("released_on")).isNull();
        assertThat(one.get("source_hash")).isNotNull();
        var two = db.sql("select a.* from arrest a join person p on p.id = a.person_id where p.full_name = 'Fictional Accused Two'").query().singleRow();
        assertThat(two.get("place")).isEqualTo(ArrestImport.MISSING);
        assertThat(two.get("arresting_officer")).isNull();
        assertThat(two.get("release_basis")).isEqualTo("bail");
        assertThat(two.get("release_recorded_by")).isNotNull();
        // the case page lists both, the one without an arresting officer too
        mvc.perform(get("/api/firs/" + firId(1) + "/arrests").header("Authorization", sho1)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.place=='Fictional Chowk')].arresting_officer_name").value("Fictional IO One"))
                .andExpect(jsonPath("$[?(@.place=='Not in the old record')].arresting_officer_name").value((Object) null));
        // the accused still in custody shows the 60/90-day deadline; the released one does not count
        assertThat(db.sql("select count(*) from case_deadline where fir_id = ? and kind = 'chargesheet_custody'").param(firId(1)).query(Long.class).single()).isEqualTo(1);
        assertThat(db.sql("select raw is null and parsed is null from import_row where batch_id = ? limit 1").param(b).query(Boolean.class).single()).isTrue();
    }

    @Test
    void anArrestInAConcludedOldCaseStartsNoClock() throws Exception {
        commit(sho1, stage(sho1, s1, HEAD + "3,05/03/2024 10:00,IPC 379,Fictional theft,,,,Fictional Accused Three,GD-3,disposed\n")).andExpect(status().isOk());
        commit(sho1, stageArrests(sho1, s1, AHEAD + "3,Fictional Accused Three,06/03/2024,,,,,07/03/2024,,,less_than_10_years\n")).andExpect(status().isOk());
        assertThat(db.sql("select count(*) from arrest").query(Long.class).single()).isEqualTo(1);
        assertThat(db.sql("select count(*) from case_deadline where fir_id = ? and kind = 'chargesheet_custody'").param(firId(3)).query(Long.class).single()).isZero();
    }

    @Test
    void theSameArrestAgainIsSkippedAndNeverChanged() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        commit(sho1, stageArrests(sho1, s1, ARRESTS));
        UUID again = stageArrests(sho1, s1, ARRESTS);
        mvc.perform(get("/api/imports/" + again).header("Authorization", sho1)).andExpect(jsonPath("$.rows_duplicate").value(2)).andExpect(jsonPath("$.rows_error").value(2));
        mvc.perform(get("/api/imports/" + again + "/rows?status=duplicate").header("Authorization", sho1))
                .andExpect(jsonPath("$[0].messages[*].text").value(org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.containsString("same content"))));
        UUID differs = stageArrests(sho1, s1, AHEAD + "1,Fictional Accused One,06/03/2024 09:00,Elsewhere,,,,,,,less_than_10_years\n");
        mvc.perform(get("/api/imports/" + differs + "/rows?status=duplicate").header("Authorization", sho1))
                .andExpect(jsonPath("$[0].messages[*].text").value(org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.containsString("already recorded"))));
        send(sho1, "/api/imports/" + differs + "/commit", Map.of("authority", "Order 13/2026 of the Fictional SP")).andExpect(status().isConflict());
                assertThat(db.sql("select count(*) from arrest").query(Long.class).single()).isEqualTo(2);
    }

    @Test
    void anArrestRecordedBetweenStagingAndApprovalIsSkippedAndTheRestLoaded() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        String one = "1,Fictional Accused One,06/03/2024 18:30,Fictional Chowk,Theft,,,07/03/2024,,,less_than_10_years\n";
        UUID first = stageArrests(sho1, s1, AHEAD + one);
        UUID second = stageArrests(sho1, s1, AHEAD + one + "1,Fictional Accused Two,06/03/2024,,,,,07/03/2024,,,less_than_10_years\n");
        commit(sho1, first).andExpect(status().isOk());
        commit(sho1, second).andExpect(status().isOk()).andExpect(jsonPath("$.rows_imported").value(1));
        mvc.perform(get("/api/imports/" + second + "/rows?status=skipped").header("Authorization", sho1))
                .andExpect(jsonPath("$[0].messages[*].text").value(org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.containsString("This arrest was recorded in the meantime"))));
        assertThat(db.sql("select a.import_batch_id from arrest a join person p on p.id = a.person_id where p.full_name = 'Fictional Accused One'")
                .query(UUID.class).single()).as("the first record is never overwritten").isEqualTo(first);
    }

    @Test
    void theSameAccusedTwiceOnOneDayInOneFileIsAnError() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        UUID b = stageArrests(sho1, s1, AHEAD + "1,Fictional Accused One,06/03/2024 09:00,,,,,,,,less_than_10_years\n1,Fictional Accused One,06/03/2024 21:00,,,,,,,,less_than_10_years\n");
        mvc.perform(get("/api/imports/" + b).header("Authorization", sho1)).andExpect(jsonPath("$.rows_error").value(1)).andExpect(jsonPath("$.rows_warning").value(1));
    }

    @Test
    void anArrestBatchCanBeUndoneAndLoadedAgain() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        String row = AHEAD + "1,Fictional Accused One,06/03/2024 18:30,,,,,,,,less_than_10_years\n";
        UUID b = stageArrests(sho1, s1, row);
        commit(sho1, b).andExpect(status().isOk());
        // the FIR batch cannot be undone while an arrest hangs on its people
        UUID firBatch = db.sql("select id from import_batch where entity = 'fir'").query(UUID.class).single();
        send(sho1, "/api/imports/" + firBatch + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isConflict());
        send(sho1, "/api/imports/" + b + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("undone")).andExpect(jsonPath("$.undo_reason").value("Wrong file uploaded"));
        assertThat(db.sql("select count(*) from arrest").query(Long.class).single()).isZero();
        assertThat(db.sql("select count(*) from fir").query(Long.class).single()).isEqualTo(2);
        commit(sho1, stageArrests(sho1, s1, row)).andExpect(status().isOk());
        assertThat(db.sql("select count(*) from arrest").query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void anArrestBatchCannotBeUndoneOnceARemandWasRecordedOnAnImportedArrest() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        UUID b = stageArrests(sho1, s1, AHEAD + "1,Fictional Accused One,06/03/2024 18:30,,,,,,,,less_than_10_years\n");
        commit(sho1, b).andExpect(status().isOk());
        UUID arrest = db.sql("select id from arrest").query(UUID.class).single();
        send(sho1, "/api/firs/" + firId(1) + "/arrests/" + arrest + "/first-remand", Map.of("firstRemandOn", "2024-03-07")).andExpect(status().isNoContent());
        send(sho1, "/api/imports/" + b + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isConflict());
        assertThat(db.sql("select status from import_batch where id = ?").param(b).query(String.class).single()).isEqualTo("imported");
        assertThat(db.sql("select count(*) from arrest").query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void anArrestBatchCannotBeUndoneOnceACorrectionWasRecorded() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        UUID b = stageArrests(sho1, s1, AHEAD + "1,Fictional Accused One,06/03/2024 18:30,,,,,07/03/2024,,,less_than_10_years\n");
        commit(sho1, b).andExpect(status().isOk());
        UUID arrest = db.sql("select id from arrest").query(UUID.class).single();
        db.sql("insert into arrest_correction (arrest_id, first_remand_on, max_punishment, reason, recorded_by) values (?, '2024-03-08', 'life', 'Fictional correction reason', ?)")
                .params(arrest, ioUser).update();
        send(sho1, "/api/imports/" + b + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isConflict());
        assertThat(db.sql("select count(*) from arrest").query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void arrestsCanOnlyBeLoadedByTheStationsOwnLeadersAndTheProfilesAreListed() throws Exception {
        var body = stageBody(s1, ARRESTS);
        body.put("profile", "arrest-generic");
        send(sho2, "/api/imports", body).andExpect(status().isForbidden());
        send(io, "/api/imports", body).andExpect(status().isForbidden());
        send(sho1, "/api/imports/inspect", Map.of("profile", "arrest-generic", "csv", ARRESTS)).andExpect(status().isOk())
                .andExpect(jsonPath("$.suggested.accused_name").value("Accused")).andExpect(jsonPath("$.suggested.first_remand_on").value("First Remand"))
                .andExpect(jsonPath("$.suggested.arresting_officer").value("Arrested By"));
        mvc.perform(get("/api/imports/profiles").header("Authorization", sho1)).andExpect(jsonPath("$[?(@.id=='arrest-generic')].entity").value("arrest"))
                .andExpect(jsonPath("$[?(@.id=='fir-generic')].entity").value("fir"));
    }

    @Test
    void aStateLayoutIsOnlyForThatStatesStations() throws Exception {
        modules.sync();
        UUID mh = station("MH", "Fictional Pune Rural", "Fictional Pune PS");
        String shoMh = bearer(user("sho", mh, "Fictional SHO Pune", "sho.pune"));
        String csv = "FIR_NUM,FIR_REG_DT,ACT_SEC,थोडक्यात हकीकत,आरोपी,CASE_STAGE\n7,12-03-2024 09:15,IPC 379,Fictional theft of a fictional bicycle,Fictional Accused One,pending\n";
        var body = stageBody(s1, csv);
        body.put("profile", "fir-mh-cctns-fictional");
        send(sho1, "/api/imports", body).andExpect(status().isBadRequest())
                .andExpect(status().reason("This file layout is only for police stations of MH."));
        body.put("stationId", mh);
        body.remove("mapping");
        UUID b = UUID.fromString(json.readTree(send(shoMh, "/api/imports", body).andExpect(status().isCreated())
                .andExpect(jsonPath("$.rows_total").value(1)).andExpect(jsonPath("$.rows_error").value(0)).andReturn().getResponse().getContentAsString()).get("id").asText());
        mvc.perform(get("/api/imports/profiles").header("Authorization", shoMh))
                .andExpect(jsonPath("$[?(@.id == 'fir-mh-cctns-fictional')].module").value("MH"));
        assertThat(b).isNotNull();
    }

    /** The Maharashtra module asks for a second approver for the whole state (packs/MH/policies.json); nobody in MH can loosen it. */
    @Test
    void theMaharashtraModuleAsksASecondPersonToApproveEveryImport() throws Exception {
        modules.sync();
        policies.sync();
        assertThat(db.sql("select value from pack_policy where state_code = 'MH' and key = 'import_self_approval'").query(Integer.class).single()).isZero();
        UUID mh = station("MH", "Fictional Pune Rural", "Fictional Pune PS");
        String shoMh = bearer(user("sho", mh, "Fictional SHO Pune", "sho.pune"));
        String spMh = bearer(user("sp", mh, "Fictional SP Pune", "sp.pune"));
        String adminMh = bearer(user("state_admin", mh, "Fictional State Admin MH", "admin.mh"));
        mvc.perform(get("/api/policies").header("Authorization", shoMh)).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.key == 'import_self_approval')].effective").value(0))
                .andExpect(jsonPath("$[?(@.key == 'import_self_approval')].default").value(1));
        UUID b = stage(shoMh, mh, HEAD + "1,10/03/2024 10:00,IPC 379,Fictional theft,,,,Fictional Accused One,GD-5,open\n");
        commit(shoMh, b).andExpect(status().isForbidden());
        commit(spMh, b).andExpect(status().isOk());
        // the state admin cannot set the state back to self-approval: the module is the unit above
        send(adminMh, "/api/policy-settings", Map.of("level", "state", "stateCode", "MH", "key", "import_self_approval", "value", 1,
                "reason", "Fictional wish to loosen")).andExpect(status().isConflict());
        // a station in another state is not affected
        UUID other = stage(sho1, s1, HEAD + "1,10/03/2024 10:00,IPC 379,Fictional theft,,,,Fictional Accused One,GD-5,open\n");
        commit(sho1, other).andExpect(status().isOk());
    }

    /** A state law in an old FIR file (item 3, V57): read as that law in its own state, kept as Other elsewhere. */
    @Test
    void aStateLawInAnOldFirFileIsReadOnlyForAStationOfItsState() throws Exception {
        modules.sync();
        UUID mh = station("MH", "Fictional Pune Rural", "Fictional Pune PS");
        String shoMh = bearer(user("sho", mh, "Fictional SHO Pune", "sho.pune"));
        String spMh = bearer(user("sp", mh, "Fictional SP Pune", "sp.pune"));
        String row = "1,10/03/2025 10:00,MPID Act 3; BNS 318(4),Fictional deposit scheme,,,,Fictional Accused One,GD-5,open\n";
        UUID b = stage(shoMh, mh, HEAD + row);
        mvc.perform(get("/api/imports/" + b).header("Authorization", shoMh)).andExpect(jsonPath("$.rows_ok").value(1));
        commit(spMh, b).andExpect(status().isOk());
        assertThat(db.sql("select s.act || ' ' || s.section from fir_section s join fir f on f.id = s.fir_id where f.station_id = ? order by 1")
                .param(mh).query(String.class).list()).containsExactly("BNS 318(4)", "MPID Act 3");

        UUID other = stage(sho1, s1, HEAD + row);
        mvc.perform(get("/api/imports/" + other + "/rows?status=warning").header("Authorization", sho1))
                .andExpect(jsonPath("$[0].messages[?(@.field=='sections')].text").value(org.hamcrest.Matchers.hasItem(
                        org.hamcrest.Matchers.containsString("MPID Act is a law of MH"))));
        commit(sho1, other).andExpect(status().isOk());
        assertThat(db.sql("select s.act || ' ' || s.section from fir_section s join fir f on f.id = s.fir_id where f.station_id = ? order by 1")
                .param(s1).query(String.class).list()).containsExactly("BNS 318(4)", "Other MPID Act 3");
    }

    @Test
    void aStationThatAsksForASecondApproverRefusesSelfApproval() throws Exception {
        UUID b = stage(sho1, s1, GOOD);
        send(sho1, "/api/policy-settings", Map.of("level", "station", "stationId", s1, "key", "import_self_approval", "value", 0,
                "reason", "Fictional order on imports")).andExpect(status().isCreated());
        commit(sho1, b).andExpect(status().isForbidden());
        assertThat(db.sql("select status from import_batch where id = ?").param(b).query(String.class).single()).isEqualTo("staged");
        commit(sp, b).andExpect(status().isOk());
        // the policy can never be loosened again below it, and another station is not affected
        send(sho1, "/api/policy-settings", Map.of("level", "station", "stationId", s1, "key", "import_self_approval", "value", 2,
                "reason", "Fictional order on imports")).andExpect(status().isBadRequest());
        UUID other = stage(sho2, s2, HEAD + "1,10/03/2024 10:00,IPC 379,Fictional theft,,,,Fictional Accused One,GD-5,open\n");
        commit(sho2, other).andExpect(status().isOk());
    }

    @Test
    void theSessionTellsWhoMaySetPolicies() throws Exception {
        mvc.perform(get("/api/me").header("Authorization", sho1)).andExpect(jsonPath("$.can_set_policy").value(true));
        mvc.perform(get("/api/me").header("Authorization", stateAdmin)).andExpect(jsonPath("$.can_set_policy").value(true));
        mvc.perform(get("/api/me").header("Authorization", io)).andExpect(jsonPath("$.can_set_policy").value(false));
    }

    /** The screens show or hide things by permission and case scope from the packs, never by role name. */
    @Test
    void theSessionCarriesThePermissionsAndCaseScopeOfTheRole() throws Exception {
        mvc.perform(get("/api/me").header("Authorization", io)).andExpect(jsonPath("$.case_scope").value("none"))
                .andExpect(jsonPath("$.permissions").value(org.hamcrest.Matchers.containsInAnyOrder("fir.register", "case.lead")));
        mvc.perform(get("/api/me").header("Authorization", sho1)).andExpect(jsonPath("$.case_scope").value("station"))
                .andExpect(jsonPath("$.permissions").value(org.hamcrest.Matchers.hasItems("case.lead", "policy.set")));
        mvc.perform(get("/api/me").header("Authorization", sp)).andExpect(jsonPath("$.case_scope").value("district"))
                .andExpect(jsonPath("$.permissions").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem("case.lead"))));
        mvc.perform(get("/api/me").header("Authorization", stateAdmin)).andExpect(jsonPath("$.permissions").value(org.hamcrest.Matchers.hasItem("admin.manage")));
        // a role that no pack declares any more (left in the database) gives no permission at all
        db.sql("insert into role (code, label) values ('retired_role', 'Retired role') on conflict do nothing").update();
        String retired = bearer(user("retired_role", s1, "Fictional Retired", "retired.one"));
        mvc.perform(get("/api/me").header("Authorization", retired)).andExpect(jsonPath("$.case_scope").value("none"))
                .andExpect(jsonPath("$.permissions").isEmpty()).andExpect(jsonPath("$.can_import").value(false));
        db.sql("delete from app_user where username = 'retired.one'").update();
        db.sql("delete from role where code = 'retired_role'").update();
    }

    // ---- chargesheets file -----------------------------------------------------------------------------------------

    static final String CHEAD = "FIR No,Report No,Filed On,Court,Accused\n";

    UUID stageChargesheets(String who, UUID station, String csv) throws Exception {
        var body = stageBody(station, csv);
        body.put("profile", "chargesheet-generic");
        body.put("filename", "old-chargesheets.csv");
        return UUID.fromString(json.readTree(send(who, "/api/imports", body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText());
    }

    long custodyClocks(int firNo) {
        return db.sql("select count(*) from case_deadline where fir_id = ? and kind = 'chargesheet_custody'").param(firId(firNo)).query(Long.class).single();
    }

    @Test
    void aChargesheetEndsTheCustodyClockOfTheAccusedItNamesAndCanBeUndone() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        commit(sho1, stageArrests(sho1, s1, AHEAD + "1,Fictional Accused One,06/03/2024 18:30,,,,,07/03/2024,,,less_than_10_years\n"));
        assertThat(custodyClocks(1)).isEqualTo(1);
        UUID b = stageChargesheets(sho1, s1, CHEAD
                + "1,CS-12/2024,20/04/2024,Fictional JMFC Court,Fictional Accused One\n"
                + "1,CS-13/2024,21/04/2024,,Fictional Stranger\n"
                + "9,CS-14/2024,21/04/2024,,Fictional Accused One\n");
        mvc.perform(get("/api/imports/" + b).header("Authorization", sho1)).andExpect(jsonPath("$.entity").value("chargesheet"))
                .andExpect(jsonPath("$.rows_ok").value(1)).andExpect(jsonPath("$.rows_error").value(2));
        assertThat(db.sql("select count(*) from chargesheet").query(Long.class).single()).as("nothing before approval").isZero();
        commit(sho1, b).andExpect(status().isOk()).andExpect(jsonPath("$.rows_imported").value(1));
        var cs = db.sql("select * from chargesheet").query().singleRow();
        assertThat(cs.get("report_no")).isEqualTo("CS-12/2024");
        assertThat(cs.get("import_batch_id")).isEqualTo(b);
        assertThat(cs.get("recorded_by")).isNotNull();
        assertThat(db.sql("select count(*) from chargesheet_accused").query(Long.class).single()).isEqualTo(1);
        assertThat(custodyClocks(1)).as("the named accused is no longer counted down").isZero();
        mvc.perform(get("/api/firs/" + firId(1) + "/chargesheets").header("Authorization", sho1)).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].accused").value("A1")).andExpect(jsonPath("$[0].court").value("Fictional JMFC Court"));
        // the FIR and arrest batches cannot be undone while a chargesheet hangs on them; the chargesheet batch can
        UUID firBatch = db.sql("select id from import_batch where entity = 'fir'").query(UUID.class).single();
        send(sho1, "/api/imports/" + firBatch + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isConflict());
        send(sho1, "/api/imports/" + b + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("undone"));
        assertThat(db.sql("select count(*) from chargesheet").query(Long.class).single()).isZero();
        assertThat(db.sql("select count(*) from chargesheet_accused").query(Long.class).single()).isZero();
        assertThat(custodyClocks(1)).as("the clock is back").isEqualTo(1);
    }

    @Test
    void theSameChargesheetAgainIsSkippedAndTwiceInOneFileIsAnError() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        String row = "1,CS-12/2024,20/04/2024,Fictional JMFC Court,Fictional Accused One; Fictional Accused Two\n";
        commit(sho1, stageChargesheets(sho1, s1, CHEAD + row)).andExpect(status().isOk());
        UUID again = stageChargesheets(sho1, s1, CHEAD + row);
        mvc.perform(get("/api/imports/" + again + "/rows?status=duplicate").header("Authorization", sho1))
                .andExpect(jsonPath("$[0].messages[*].text").value(org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.containsString("same content"))));
        UUID differs = stageChargesheets(sho1, s1, CHEAD + "1,cs-12/2024,21/04/2024,Other Court,Fictional Accused One\n");
        mvc.perform(get("/api/imports/" + differs + "/rows?status=duplicate").header("Authorization", sho1))
                .andExpect(jsonPath("$[0].messages[*].text").value(org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.containsString("already recorded"))));
        send(sho1, "/api/imports/" + again + "/commit", Map.of("authority", "Order 13/2026 of the Fictional SP")).andExpect(status().isConflict());
        UUID twice = stageChargesheets(sho1, s1, CHEAD + "1,CS-20/2024,20/04/2024,,Fictional Accused One\n1,cs-20/2024,20/04/2024,,Fictional Accused Two\n");
        mvc.perform(get("/api/imports/" + twice).header("Authorization", sho1)).andExpect(jsonPath("$.rows_error").value(1)).andExpect(jsonPath("$.rows_warning").value(1));
        assertThat(db.sql("select count(*) from chargesheet").query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void aChargesheetRecordedBetweenStagingAndApprovalIsSkippedAndTheRestLoaded() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        String row = "1,CS-12/2024,20/04/2024,Fictional JMFC Court,Fictional Accused One\n";
        UUID first = stageChargesheets(sho1, s1, CHEAD + row);
        UUID second = stageChargesheets(sho1, s1, CHEAD + "1,cs-12/2024,22/04/2024,Other Court,Fictional Accused Two\n" + "1,CS-15/2024,25/04/2024,,Fictional Accused Two\n");
        commit(sho1, first).andExpect(status().isOk());
        commit(sho1, second).andExpect(status().isOk()).andExpect(jsonPath("$.rows_imported").value(1));
        mvc.perform(get("/api/imports/" + second + "/rows?status=skipped").header("Authorization", sho1))
                .andExpect(jsonPath("$[0].messages[*].text").value(org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.containsString("This chargesheet was recorded in the meantime"))));
        assertThat(db.sql("select court from chargesheet where report_no = 'CS-12/2024'").query(String.class).single()).isEqualTo("Fictional JMFC Court");
        assertThat(db.sql("select count(*) from chargesheet").query(Long.class).single()).isEqualTo(2);
        assertThat(db.sql("select count(*) from chargesheet_accused").query(Long.class).single()).as("no accused rows for the skipped one").isEqualTo(2);
    }

    @Test
    void aChargesheetBatchCannotBeUndoneOnceItWasCorrected() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        UUID b = stageChargesheets(sho1, s1, CHEAD + "1,CS-12/2024,20/04/2024,Fictional JMFC Court,Fictional Accused One\n");
        commit(sho1, b).andExpect(status().isOk());
        UUID cs = db.sql("select id from chargesheet").query(UUID.class).single();
        UUID one = db.sql("select id from person where full_name = 'Fictional Accused One'").query(UUID.class).single();
        send(sho1, "/api/firs/" + firId(1) + "/chargesheets/" + cs + "/corrections",
                Map.of("filedOn", "2024-04-21", "court", "Fictional Sessions Court", "reportNo", "CS-12/2024", "accusedIds", java.util.List.of(one), "reason", "Fictional wrong court")).andExpect(status().isCreated());
        send(sho1, "/api/imports/" + b + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isConflict());
        assertThat(db.sql("select count(*) from chargesheet").query(Long.class).single()).isEqualTo(2);
    }

    @Test
    void chargesheetsCanOnlyBeLoadedByTheStationsOwnLeaders() throws Exception {
        var body = stageBody(s1, CHEAD + "1,CS-1,20/04/2024,,Fictional Accused One\n");
        body.put("profile", "chargesheet-generic");
        send(sho2, "/api/imports", body).andExpect(status().isForbidden());
        send(io, "/api/imports", body).andExpect(status().isForbidden());
        send(sho1, "/api/imports/inspect", Map.of("profile", "chargesheet-generic", "csv", CHEAD + "1,CS-1,20/04/2024,,A\n")).andExpect(status().isOk())
                .andExpect(jsonPath("$.suggested.report_no").value("Report No")).andExpect(jsonPath("$.suggested.filed_on").value("Filed On"));
    }

    @Test
    void arrestAndChargesheetRowsWithTooManyValuesAreErrorsAndAMappingMustNameRealColumns() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD)).andExpect(status().isOk());
        UUID a = stageArrests(sho1, s1, AHEAD + "1,Fictional Accused One,06/03/2024,,,,,,,,less_than_10_years,extra\n");
        UUID c = stageChargesheets(sho1, s1, CHEAD + "1,CS-1,10/04/2024,Fictional Court,Fictional Accused One,extra\n");
        for (UUID b : new UUID[] {a, c})
            mvc.perform(get("/api/imports/" + b + "/rows?status=error").header("Authorization", sho1)).andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].messages[?(@.text=='This row has more values than the header has columns.')]").exists());
        var body = stageBody(s1, GOOD);
        body.put("mapping", Map.of("fir_no", "FIR No"));                                                       // the other required fields are not chosen
        send(sho1, "/api/imports", body).andExpect(status().isBadRequest());
        var all = new LinkedHashMap<String, String>(Map.of("fir_no", "FIR No", "registered_at", "Registration Date", "sections", "Sections", "complaint_text", "Brief Facts"));
        all.put("complainant_name", "No Such Column");                                                              // a mapped column that is not in the file
        body.put("mapping", all);
        send(sho1, "/api/imports", body).andExpect(status().isBadRequest());
    }

    // ---- evidence register file --------------------------------------------------------------------------------------

    static final String EHEAD = "FIR No,Item No,Type,Description,Date of Seizure,Panchnama,Seal No,Hash\n";
    static final String SHA = "cd".repeat(32);

    UUID stageEvidence(String who, UUID station, String csv) throws Exception {
        var body = stageBody(station, csv);
        body.put("profile", "evidence-generic");
        body.put("filename", "old-evidence.csv");
        return UUID.fromString(json.readTree(send(who, "/api/imports", body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText());
    }

    @Test
    void evidenceIsCheckedAgainstTheFirsAndLoadedAsTheRegisterHasIt() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        UUID b = stageEvidence(sho1, s1, EHEAD
                + "1,1/E-01,physical,Fictional iron rod,06/03/2024 12:00,Fictional panchnama 1,S-1,\n"
                + "1,1/E-02,Electronic,Fictional phone,06/03/2024 12:30,Fictional panchnama 1,S-2," + SHA.toUpperCase() + "\n"
                + "1,1/E-03,electronic,Fictional laptop,06/03/2024,,,\n"
                + "9,9/E-01,physical,Fictional knife,06/03/2024,,,\n"
                + "1,1/E-04,document,,07/03/2024,,,\n");
        mvc.perform(get("/api/imports/" + b).header("Authorization", sho1)).andExpect(jsonPath("$.entity").value("evidence"))
                .andExpect(jsonPath("$.rows_ok").value(2)).andExpect(jsonPath("$.rows_warning").value(1)).andExpect(jsonPath("$.rows_error").value(2));
        mvc.perform(get("/api/imports/" + b + "/rows?status=error").header("Authorization", sho1))
                .andExpect(jsonPath("$[0].messages[0].text").value(org.hamcrest.Matchers.containsString("SHA-256")))
                .andExpect(jsonPath("$[1].messages[0].text").value(org.hamcrest.Matchers.containsString("Load the FIR file first")));
        assertThat(db.sql("select count(*) from evidence_item").query(Long.class).single()).as("nothing before approval").isZero();
        commit(sho1, b).andExpect(status().isOk()).andExpect(jsonPath("$.rows_imported").value(3));
        var phone = db.sql("select * from evidence_item where label = '1/E-02'").query().singleRow();
        assertThat(phone.get("sha256")).isEqualTo(SHA);
        assertThat(phone.get("kind")).isEqualTo("electronic");
        assertThat(phone.get("import_batch_id")).isEqualTo(b);
        assertThat(phone.get("source_hash")).isNotNull();
        var doc = db.sql("select * from evidence_item where label = '1/E-04'").query().singleRow();
        assertThat(doc.get("description")).isEqualTo(ArrestImport.MISSING);
        assertThat(doc.get("seizure_memo")).isEqualTo(ArrestImport.MISSING);
        // the case page lists them; the imported phone has no 63(4) certificate yet, so it is not court-ready
        mvc.perform(get("/api/firs/" + firId(1) + "/evidence").header("Authorization", sho1)).andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[?(@.label=='1/E-02')].court_ready").value(false));
        // the FIR batch cannot be undone while evidence hangs on its FIRs
        UUID firBatch = db.sql("select id from import_batch where entity = 'fir'").query(UUID.class).single();
        send(sho1, "/api/imports/" + firBatch + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isConflict());
        assertThat(db.sql("select raw is null and parsed is null from import_row where batch_id = ? limit 1").param(b).query(Boolean.class).single()).isTrue();
    }

    @Test
    void theSameItemAgainIsSkippedAndNeverChangedAndTwiceInOneFileIsAnError() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        String row = "1,1/E-01,physical,Fictional iron rod,06/03/2024 12:00,Fictional panchnama 1,S-1,\n";
        commit(sho1, stageEvidence(sho1, s1, EHEAD + row)).andExpect(status().isOk());
        UUID again = stageEvidence(sho1, s1, EHEAD + row);
        mvc.perform(get("/api/imports/" + again + "/rows?status=duplicate").header("Authorization", sho1))
                .andExpect(jsonPath("$[0].messages[*].text").value(org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.containsString("same content"))));
        UUID differs = stageEvidence(sho1, s1, EHEAD + "1,1/e-01 ,physical,Fictional steel rod,06/03/2024 12:00,,,\n");
        mvc.perform(get("/api/imports/" + differs + "/rows?status=duplicate").header("Authorization", sho1))
                .andExpect(jsonPath("$[0].messages[*].text").value(org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.containsString("already on this FIR's evidence register"))));
        send(sho1, "/api/imports/" + differs + "/commit", Map.of("authority", "Order 13/2026 of the Fictional SP")).andExpect(status().isConflict());
        UUID twice = stageEvidence(sho1, s1, EHEAD + "1,1/E-05,physical,Fictional bag,06/03/2024 12:00,P-1,,\n1,1/e-05 ,physical,Fictional bag,06/03/2024 12:00,P-1,,\n");
        mvc.perform(get("/api/imports/" + twice).header("Authorization", sho1)).andExpect(jsonPath("$.rows_error").value(1)).andExpect(jsonPath("$.rows_ok").value(1));
        assertThat(db.sql("select description from evidence_item").query(String.class).single()).isEqualTo("Fictional iron rod");
    }

    @Test
    void anItemTypedByHandBetweenStagingAndApprovalIsSkipped() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        UUID b = stageEvidence(sho1, s1, EHEAD + "1,1/E-01,physical,Fictional iron rod,06/03/2024 12:00,P-1,,\n1,1/E-02,physical,Fictional bag,06/03/2024 12:00,P-1,,\n");
        send(sho1, "/api/firs/" + firId(1) + "/evidence", Map.of("label", "1/e-01", "description", "Fictional rod typed", "kind", "physical",
                "seizedAt", "2024-03-06T12:00:00+05:30", "seizureMemo", "P-1")).andExpect(status().isCreated());
        commit(sho1, b).andExpect(status().isOk()).andExpect(jsonPath("$.rows_imported").value(1));
        mvc.perform(get("/api/imports/" + b + "/rows?status=skipped").header("Authorization", sho1))
                .andExpect(jsonPath("$[0].messages[*].text").value(org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.containsString("in the meantime"))));
        assertThat(db.sql("select count(*) from evidence_item").query(Long.class).single()).isEqualTo(2);
    }

    @Test
    void anEvidenceBatchCanBeUndoneUntilAHandOverIsRecordedAndTypedItemsStay() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        String rows = EHEAD + "1,1/E-01,physical,Fictional iron rod,06/03/2024 12:00,P-1,S-1,\n";
        UUID b = stageEvidence(sho1, s1, rows);
        commit(sho1, b).andExpect(status().isOk());
        send(sho1, "/api/imports/" + b + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("undone"));
        assertThat(db.sql("select count(*) from evidence_item").query(Long.class).single()).isZero();
        UUID b2 = stageEvidence(sho1, s1, rows);
        commit(sho1, b2).andExpect(status().isOk());
        UUID item = db.sql("select id from evidence_item").query(UUID.class).single();
        send(sho1, "/api/firs/" + firId(1) + "/evidence/" + item + "/custody", Map.of("at", "2024-03-06T15:00:00+05:30", "handedBy", "Fictional IO",
                "receivedBy", "Fictional Malkhana", "location", "Fictional malkhana", "purpose", "Safe keeping", "sealIntact", true)).andExpect(status().isCreated());
        send(sho1, "/api/imports/" + b2 + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isConflict());
        assertThat(db.sql("select status from import_batch where id = ?").param(b2).query(String.class).single()).isEqualTo("imported");
        assertThat(db.sql("select count(*) from evidence_item").query(Long.class).single()).isEqualTo(1);
        // an item typed in the app can never be deleted, whatever happens to any batch
        assertThat(org.junit.jupiter.api.Assertions.assertThrows(Exception.class,
                () -> db.sql("delete from evidence_item where id = ?").param(item).update()).getMessage()).contains("stay on the register");
    }

    @Test
    void evidenceCanOnlyBeLoadedByTheStationsOwnLeadersAndBadRowsAreErrors() throws Exception {
        var body = stageBody(s1, EHEAD + "1,1/E-01,physical,Fictional rod,06/03/2024,,,\n");
        body.put("profile", "evidence-generic");
        send(sho2, "/api/imports", body).andExpect(status().isForbidden());
        send(io, "/api/imports", body).andExpect(status().isForbidden());
        send(sho1, "/api/imports/inspect", Map.of("profile", "evidence-generic", "csv", EHEAD + "1,1/E-01,physical,x,06/03/2024,,,\n")).andExpect(status().isOk())
                .andExpect(jsonPath("$.suggested.label").value("Item No")).andExpect(jsonPath("$.suggested.seized_at").value("Date of Seizure"))
                .andExpect(jsonPath("$.suggested.seizure_memo").value("Panchnama")).andExpect(jsonPath("$.suggested.sha256").value("Hash"));
        commit(sho1, stage(sho1, s1, GOOD));
        UUID b = stageEvidence(sho1, s1, EHEAD + "1,1/E-01,physical,Fictional rod,06/03/2024,,,,extra\n");
        mvc.perform(get("/api/imports/" + b + "/rows?status=error").header("Authorization", sho1)).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].messages[?(@.text=='This row has more values than the header has columns.')]").exists());
    }

    // ---- notices file ------------------------------------------------------------------------------------------------

    static final String NHEAD = "FIR No,Under Section,Issued To,Date of Issue,Documents Called For,Reply By,Status,Issued By\n";
    static final String NOTICES = NHEAD
            + "1,CrPC 91,Fictional Bank Ltd,10/03/2024 11:00,Account statement; KYC form,20/03/2024,pending,io.one\n"
            + "1,CrPC 41A,Fictional Accused One,11/03/2024 10:00,,,replied,\n"
            + "1,BNSS 94,Fictional Telecom Ltd,12/03/2024 10:00,Call records,,pending,io.one\n"
            + "2,CrPC 160,Fictional Witness,12/03/2024 10:00,,15/03/2024,pending,io.one\n"
            + "9,CrPC 160,Fictional Witness,12/03/2024 10:00,,,pending,io.one\n";

    UUID stageNotices(String who, UUID station, String csv) throws Exception {
        var body = stageBody(station, csv);
        body.put("profile", "notice-generic");
        body.put("filename", "old-notices.csv");
        return UUID.fromString(json.readTree(send(who, "/api/imports", body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText());
    }

    @Test
    void noticesAreLoadedUnderTheCodeTheyWereIssuedUnder() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        UUID b = stageNotices(sho1, s1, NOTICES);
        mvc.perform(get("/api/imports/" + b).header("Authorization", sho1)).andExpect(jsonPath("$.entity").value("notice"))
                .andExpect(jsonPath("$.rows_ok").value(0)).andExpect(jsonPath("$.rows_warning").value(3)).andExpect(jsonPath("$.rows_error").value(2));   // no notice text in this file
        mvc.perform(get("/api/imports/" + b + "/rows?status=error").header("Authorization", sho1))
                .andExpect(jsonPath("$[0].messages[0].text").value(org.hamcrest.Matchers.containsString("before 1 July 2024")))
                .andExpect(jsonPath("$[1].messages[0].text").value(org.hamcrest.Matchers.containsString("Load the FIR file first")));
        assertThat(db.sql("select count(*) from notice").query(Long.class).single()).as("nothing before approval").isZero();
        commit(sho1, b).andExpect(status().isOk()).andExpect(jsonPath("$.rows_imported").value(3));
        var bank = db.sql("select * from notice where addressee = 'Fictional Bank Ltd'").query().singleRow();
        assertThat(bank.get("kind")).isEqualTo("CrPC_91");
        assertThat(bank.get("signed_by")).isEqualTo(ioUser);
        assertThat(bank.get("status")).isEqualTo("sent");
        assertThat(bank.get("body")).isEqualTo(ArrestImport.MISSING);
        assertThat(bank.get("import_batch_id")).isEqualTo(b);
        var accused = db.sql("select * from notice where kind = 'CrPC_41A'").query().singleRow();
        assertThat(accused.get("signed_by")).as("not in the old record").isNull();
        assertThat(accused.get("status")).isEqualTo("complete");
        mvc.perform(get("/api/firs/" + firId(1) + "/notices").header("Authorization", sho1)).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.kind=='CrPC_91')].items_missing[*]").value(org.hamcrest.Matchers.containsInAnyOrder("Account statement", "KYC form")));
        // the open case shows the reply date; the concluded FIR 2 shows none
        assertThat(db.sql("select count(*) from case_deadline where fir_id = ? and kind = 'notice_reply:Fictional Bank Ltd'").param(firId(1)).query(Long.class).single()).isEqualTo(1);
        assertThat(db.sql("select count(*) from case_deadline where fir_id = ?").param(firId(2)).query(Long.class).single()).isZero();
        UUID firBatch = db.sql("select id from import_batch where entity = 'fir'").query(UUID.class).single();
        send(sho1, "/api/imports/" + firBatch + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isConflict());
    }

    @Test
    void aCompleteOldNoticeHasNothingMissing() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        commit(sho1, stageNotices(sho1, s1, NHEAD + "1,CrPC 91,Fictional Bank Ltd,10/03/2024 11:00,Account statement,,replied,io.one\n")).andExpect(status().isOk());
        mvc.perform(get("/api/firs/" + firId(1) + "/notices").header("Authorization", sho1)).andExpect(jsonPath("$[0].status").value("complete"))
                .andExpect(jsonPath("$[0].items_missing").isEmpty());
    }

    @Test
    void theSameNoticeAgainIsSkippedAndTwiceInOneFileIsAnError() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        String row = "1,CrPC 91,Fictional Bank Ltd,10/03/2024 11:00,Account statement,20/03/2024,pending,io.one\n";
        commit(sho1, stageNotices(sho1, s1, NHEAD + row)).andExpect(status().isOk());
        UUID again = stageNotices(sho1, s1, NHEAD + row);
        mvc.perform(get("/api/imports/" + again + "/rows?status=duplicate").header("Authorization", sho1))
                .andExpect(jsonPath("$[0].messages[*].text").value(org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.containsString("same content"))));
        UUID differs = stageNotices(sho1, s1, NHEAD + "1,CrPC 91,fictional bank  ltd,10/03/2024 16:00,Other papers,,replied,io.one\n");
        mvc.perform(get("/api/imports/" + differs + "/rows?status=duplicate").header("Authorization", sho1))
                .andExpect(jsonPath("$[0].messages[*].text").value(org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.containsString("already recorded"))));
        send(sho1, "/api/imports/" + differs + "/commit", Map.of("authority", "Order 13/2026 of the Fictional SP")).andExpect(status().isConflict());
        UUID twice = stageNotices(sho1, s1, NHEAD + "1,CrPC 160,Fictional Witness,12/03/2024 10:00,,,pending,io.one\n1,CrPC 160,Fictional  Witness,12/03/2024 15:00,,,pending,io.one\n");
        mvc.perform(get("/api/imports/" + twice).header("Authorization", sho1)).andExpect(jsonPath("$.rows_error").value(1)).andExpect(jsonPath("$.rows_warning").value(1));
        assertThat(db.sql("select count(*) from notice").query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void aNoticeWhoseSignerLeftBeforeApprovalIsSkipped() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        UUID b = stageNotices(sho1, s1, NHEAD + "1,CrPC 91,Fictional Bank Ltd,10/03/2024 11:00,Account statement,,pending,io.one\n"
                + "1,CrPC 160,Fictional Witness,12/03/2024 10:00,,,pending,\n");
        db.sql("update app_user set active = false where id = ?").param(ioUser).update();
        commit(sho1, b).andExpect(status().isOk()).andExpect(jsonPath("$.rows_imported").value(1));
        mvc.perform(get("/api/imports/" + b + "/rows?status=skipped").header("Authorization", sho1))
                .andExpect(jsonPath("$[0].messages[*].text").value(org.hamcrest.Matchers.hasItem(org.hamcrest.Matchers.containsString("no longer an active officer"))));
    }

    @Test
    void undoWaitsForAReplyBeingLoggedAtThatMomentAndThenRefuses() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        UUID b = stageNotices(sho1, s1, NHEAD + "1,CrPC 91,Fictional Bank Ltd,10/03/2024 11:00,Account statement,20/03/2024,pending,io.one\n");
        commit(sho1, b).andExpect(status().isOk());
        UUID notice = db.sql("select id from notice").query(UUID.class).single();
        undoWhileWriting(b, "insert into notice_reply (notice_id, received_at, channel, checks) values (?, clock_timestamp(), 'post', '[]')", notice,
                "Work has been recorded on some of these notices, so the batch cannot be undone.");
        assertThat(db.sql("select count(*) from notice_reply").query(Long.class).single()).isEqualTo(1);
    }

    /** Another officer's row is written but not yet committed when the undo is asked for: the undo must wait and refuse. */
    void undoWhileWriting(UUID batch, String insert, UUID parent, String refusal) throws Exception {
        var pool = java.util.concurrent.Executors.newSingleThreadExecutor();
        try (var other = dataSource.getConnection()) {
            other.setAutoCommit(false);
            try (var add = other.prepareStatement(insert)) {
                add.setObject(1, parent);
                add.executeUpdate();
            }
            var undo = pool.submit(() -> send(sho1, "/api/imports/" + batch + "/undo", Map.of("reason", "Wrong file uploaded")).andReturn().getResponse());
            Thread.sleep(1500);   // the undo has done its looking, or waits for the other writer
            other.commit();
            var answer = undo.get(20, java.util.concurrent.TimeUnit.SECONDS);
            assertThat(answer.getStatus()).isEqualTo(409);
            assertThat(answer.getErrorMessage()).isEqualTo(refusal);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void aNoticeBatchCanBeUndoneUntilAReplyIsRecorded() throws Exception {
        commit(sho1, stage(sho1, s1, GOOD));
        String rows = NHEAD + "1,CrPC 91,Fictional Bank Ltd,10/03/2024 11:00,Account statement,20/03/2024,pending,io.one\n";
        UUID b = stageNotices(sho1, s1, rows);
        commit(sho1, b).andExpect(status().isOk());
        send(sho1, "/api/imports/" + b + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("undone"));
        assertThat(db.sql("select count(*) from notice").query(Long.class).single()).isZero();
        UUID b2 = stageNotices(sho1, s1, rows);
        commit(sho1, b2).andExpect(status().isOk());
        UUID notice = db.sql("select id from notice").query(UUID.class).single();
        send(sho1, "/api/firs/" + firId(1) + "/notices/" + notice + "/replies", Map.of("receivedAt", "2024-03-18T10:00:00+05:30", "channel", "post",
                "checksJson", "[{\"item\":\"Account statement\",\"present\":true}]")).andExpect(status().isCreated());
        send(sho1, "/api/imports/" + b2 + "/undo", Map.of("reason", "Wrong file uploaded")).andExpect(status().isConflict());
        assertThat(db.sql("select count(*) from notice").query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void noticesCanOnlyBeLoadedByTheStationsOwnLeadersAndCrpcNoticesCannotBeTypedForNewFirs() throws Exception {
        var body = stageBody(s1, NHEAD + "1,CrPC 91,Fictional Bank Ltd,10/03/2024 11:00,Account statement,,pending,io.one\n");
        body.put("profile", "notice-generic");
        send(sho2, "/api/imports", body).andExpect(status().isForbidden());
        send(io, "/api/imports", body).andExpect(status().isForbidden());
        send(sho1, "/api/imports/inspect", Map.of("profile", "notice-generic", "csv", NOTICES)).andExpect(status().isOk())
                .andExpect(jsonPath("$.suggested.kind").value("Under Section")).andExpect(jsonPath("$.suggested.addressee").value("Issued To"))
                .andExpect(jsonPath("$.suggested.signed_by").value("Issued By")).andExpect(jsonPath("$.suggested.items_requested").value("Documents Called For"));
        commit(sho1, stage(sho1, s1, GOOD + "3,02/07/2024 10:00,BNS 303,Fictional theft,io.one,,,,GD-3,open\n"));
        send(sho1, "/api/firs/" + firId(3) + "/notices", Map.of("kind", "CrPC_160", "addressee", "Fictional Witness", "body", "Fictional text"))
                .andExpect(status().isBadRequest());
    }
}
