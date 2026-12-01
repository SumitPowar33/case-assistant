package in.caseassistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * A refused database write must not put what was written (a name, a statement's words, an officer's reason) into the
 * server log: PostgreSQL's error detail quotes the whole failing row. Fictional data only.
 */
@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class DatabaseLogPrivacyApiTest {
    @Autowired JdbcClient db;
    @Autowired ApiErrors errors;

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
