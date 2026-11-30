package in.caseassistant;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerMapping;

/** The case-team guard on reads under /api/firs/{firId}/, called directly for the requests a route test cannot make. */
@SpringBootTest
class ReadAccessTest {
    @Autowired ReadAccess guard;

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    static MockHttpServletRequest get(String method, String route, Map<String, String> vars) {
        var req = new MockHttpServletRequest(method, "/api/firs/x/people");
        if (route != null) req.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, route);
        if (vars != null) req.setAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE, vars);
        return req;
    }

    @Test
    void writesTheFirItselfAndRoutesWithoutACaseIdAreLeftToTheirHandlers() throws Exception {
        var res = new MockHttpServletResponse();
        assertThat(guard.preHandle(get("POST", "/api/firs/{firId}/people", Map.of("firId", "bad")), res, null)).isTrue();
        assertThat(guard.preHandle(get("GET", null, null), res, null)).isTrue();                       // no route matched
        assertThat(guard.preHandle(get("GET", "/api/firs/{id}", Map.of("id", "bad")), res, null)).isTrue();   // the FIR itself
        assertThat(guard.preHandle(get("GET", "/api/firs/{firId}/people", null), res, null)).isTrue();   // no path variables
        assertThat(guard.preHandle(get("GET", "/api/firs/{firId}/people", Map.of("other", "x")), res, null)).isTrue();
        assertThat(res.getStatus()).isEqualTo(200);
    }

    @Test
    void aBadIdOrACallerWithoutASignInGetsNotFound() throws Exception {
        var bad = new MockHttpServletResponse();
        assertThat(guard.preHandle(get("HEAD", "/api/firs/{id}/people", Map.of("id", "not-a-uuid")), bad, null)).isFalse();
        assertThat(bad.getStatus()).isEqualTo(404);
        var none = new MockHttpServletResponse();                                                       // no authentication at all
        assertThat(guard.preHandle(get("GET", "/api/firs/{firId}/people", Map.of("firId", UUID.randomUUID().toString())), none, null)).isFalse();
        assertThat(none.getStatus()).isEqualTo(404);
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("someone", null));   // not a sign-in token
        for (String route : new String[] {"/api/firs/{firId}/people", "/api/firs/{firId}/evidence"}) {
            var res = new MockHttpServletResponse();
            assertThat(guard.preHandle(get("GET", route, Map.of("firId", UUID.randomUUID().toString())), res, null)).isFalse();
            assertThat(res.getStatus()).isEqualTo(404);
        }
    }
}
