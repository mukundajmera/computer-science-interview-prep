import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

public class RateLimitingFilterTest {

    @Test
    public void testNormalRequestAllowed() throws Exception {
        AtomicLong clock = new AtomicLong(1000L);
        RateLimitingFilter filter = new RateLimitingFilter(5, 1000L, clock::get);
        
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Client-Id", "client1");
        RequestContext request = new RequestContext("GET", "/test", headers);
        HttpContext context = new HttpContext(request);
        
        boolean[] chainCalled = {false};
        FilterChain chain = new FilterChain(Collections.emptyList(), ctx -> chainCalled[0] = true);
        
        filter.doFilter(context, chain);
        
        Assertions.assertTrue(chainCalled[0]);
        Assertions.assertEquals("4", context.getResponse().getHeader("X-RateLimit-Remaining"));
    }

    @Test
    public void testRejectionWhenLimitExceeded() throws Exception {
        AtomicLong clock = new AtomicLong(1000L);
        RateLimitingFilter filter = new RateLimitingFilter(1, 1000L, clock::get);
        
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Client-Id", "client1");
        
        // First request
        filter.doFilter(new HttpContext(new RequestContext("GET", "/test", headers)), new FilterChain(Collections.emptyList(), ctx -> {}));
        
        // Second request
        HttpContext context2 = new HttpContext(new RequestContext("GET", "/test", headers));
        filter.doFilter(context2, new FilterChain(Collections.emptyList(), ctx -> {}));
        
        Assertions.assertEquals(429, context2.getResponse().getStatusCode());
        Assertions.assertEquals("0", context2.getResponse().getHeader("X-RateLimit-Remaining"));
    }

    @Test
    public void testWindowRecoveryAfterTimeAdvances() throws Exception {
        AtomicLong clock = new AtomicLong(1000L);
        RateLimitingFilter filter = new RateLimitingFilter(1, 1000L, clock::get);
        
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Client-Id", "client1");
        
        // Exhaust limit
        filter.doFilter(new HttpContext(new RequestContext("GET", "/test", headers)), new FilterChain(Collections.emptyList(), ctx -> {}));
        
        // Advance time past window
        clock.set(2001L);
        
        // Should be allowed again
        boolean[] chainCalled = {false};
        HttpContext context2 = new HttpContext(new RequestContext("GET", "/test", headers));
        filter.doFilter(context2, new FilterChain(Collections.emptyList(), ctx -> chainCalled[0] = true));
        
        Assertions.assertTrue(chainCalled[0]);
        Assertions.assertEquals("0", context2.getResponse().getHeader("X-RateLimit-Remaining"));
    }
}
