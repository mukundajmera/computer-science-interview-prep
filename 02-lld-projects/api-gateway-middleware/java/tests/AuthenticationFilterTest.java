import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.HashMap;
import java.util.Map;

public class AuthenticationFilterTest {

    @Test
    public void testAuthorizedRequestProceeds() throws Exception {
        Set<String> tokens = new HashSet<>();
        tokens.add("secret-token");
        AuthenticationFilter filter = new AuthenticationFilter(tokens);

        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "secret-token");
        RequestContext request = new RequestContext("GET", "/test", headers);
        HttpContext context = new HttpContext(request);

        boolean[] chainCalled = {false};
        FilterChain chain = new FilterChain(Collections.emptyList(), ctx -> chainCalled[0] = true);

        filter.doFilter(context, chain);

        Assertions.assertTrue(chainCalled[0], "Chain should have been called for valid token");
        Assertions.assertEquals(200, context.getResponse().getStatusCode());
    }

    @Test
    public void testMissingTokenRejectsWith401() throws Exception {
        Set<String> tokens = new HashSet<>();
        tokens.add("secret-token");
        AuthenticationFilter filter = new AuthenticationFilter(tokens);

        RequestContext request = new RequestContext("GET", "/test", new HashMap<>());
        HttpContext context = new HttpContext(request);

        boolean[] chainCalled = {false};
        FilterChain chain = new FilterChain(Collections.emptyList(), ctx -> chainCalled[0] = true);

        filter.doFilter(context, chain);

        Assertions.assertFalse(chainCalled[0], "Chain should not be called for missing token");
        Assertions.assertEquals(401, context.getResponse().getStatusCode());
        Assertions.assertTrue(context.getResponse().getBody().contains("Unauthorized"));
    }

    @Test
    public void testConstructorValidation() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new AuthenticationFilter(null, "Auth");
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new AuthenticationFilter(new HashSet<>(), "  ");
        });
    }
}
