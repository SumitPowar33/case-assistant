package in.caseassistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

/**
 * What a person typed (a password, a name, a statement's words, an officer's reason) must not reach the server log when it
 * is refused: PostgreSQL's error detail quotes the whole failing row, and Spring's own warning for a request it refuses
 * quotes the rejected value. Fictional data only.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class LogPrivacyApiTest {
    @Autowired JdbcClient db;
    @Autowired ApiErrors errors;
    @Autowired MockMvc mvc;

    @Test
    void aRefusedRequestIsNeverQuotedInTheLog(CapturedOutput log) throws Exception {
        // a field over its limit: the password of a sign-in
        mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"fictional.officer\",\"password\":\"" + "FictionalSecretWord-".repeat(11) + "\"}"))
                .andExpect(status().isBadRequest());
        // a body that cannot be read: the reader's message quotes the text it stopped at
        mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON).content("{\"username\": FictionalUnquotedSecret}"))
                .andExpect(status().isBadRequest());
        assertThat(log.getAll()).doesNotContain("FictionalSecretWord").doesNotContain("FictionalUnquotedSecret").doesNotContain("rejected value");
    }

    @Test
    void aRefusedRowIsNeverQuotedInTheLog(CapturedOutput log) {
        var refused = catchThrowableOfType(() -> db.sql("insert into state_pack (code, name, version, languages, status) values ('ZZ', ?, '1', array['en'], 'nonsense')")
                .param("Fictional Secret Words").update(), DataIntegrityViolationException.class);
        assertThat(refused).isNotNull();
        var answer = errors.refused(refused);
        assertThat(answer.getStatusCode().value()).isEqualTo(400);
        assertThat(log.getAll()).contains("database refused an entry").contains("check constraint").doesNotContain("Fictional Secret Words");
        assertThat(refused.getMessage()).doesNotContain("Fictional Secret Words");
        assertThat(refused.getMostSpecificCause().getMessage()).doesNotContain("Fictional Secret Words");
    }
}
