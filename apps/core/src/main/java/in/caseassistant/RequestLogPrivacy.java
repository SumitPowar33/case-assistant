package in.caseassistant;

import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.mvc.support.DefaultHandlerExceptionResolver;

/**
 * Spring's own warning for a request it refuses ("rejected value [...]", or the text a JSON body stopped at) quotes what
 * was typed: a password, a statement's words, a name. The warning is switched off; the answer to the caller is the same.
 * Set in code so no installation's settings file can leave it out (see also {@link DatabasePrivacy}).
 */
@Component
class RequestLogPrivacy implements WebMvcConfigurer {
    @Override
    public void extendHandlerExceptionResolvers(List<HandlerExceptionResolver> resolvers) {
        for (var each : resolvers)
            if (each instanceof DefaultHandlerExceptionResolver spring) spring.setWarnLogCategory(null);
    }
}
