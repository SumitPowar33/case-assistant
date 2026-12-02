package in.caseassistant;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;

/**
 * PostgreSQL's error detail quotes the row it refused ("Failing row contains (...)"), so a refused write would put a
 * victim's name, a statement's words or an officer's reason into the server log. The driver is told to leave the detail
 * out of its messages; the rule that refused (its name) is still said. Set in code so no installation's settings file
 * can leave it out. The database server's own log is a deployment setting (log_error_verbosity = terse).
 */
@Component
class DatabasePrivacy implements BeanPostProcessor {
    @Override
    public Object postProcessBeforeInitialization(Object bean, String name) {
        if (bean instanceof HikariDataSource source) source.addDataSourceProperty("logServerErrorDetail", "false");
        return bean;
    }
}
