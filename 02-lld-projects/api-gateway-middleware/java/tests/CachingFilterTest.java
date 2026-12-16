import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class CachingFilterTest {

    @Test
    public void testCachingFilterCachesGetRequests() throws Exception {
        ResponseCache cache = new ResponseCache(1, 1000L);
        CachingFilter filter = new CachingFilter(cache);
        
        RequestContext request = new RequestContext("GET", "/test", new HashMap<>());
        HttpContext context = new HttpContext(request);
        
        // First call: miss, should call backend
        boolean[] backendCalled = {false};
        FilterChain chain = new FilterChain(Collections.emptyList(), ctx -> {
            backendCalled[0] = true;
            ctx.getResponse().setStatusCode(200);
            ctx.getResponse().setBody("data");
        });
        
        filter.doFilter(context, chain);
        
        Assertions.assertTrue(backendCalled[0]);
        Assertions.assertEquals("MISS", context.getResponse().getHeader("X-Cache"));
        
        // Second call: hit, should not call backend
        backendCalled[0] = false;
        HttpContext context2 = new HttpContext(new RequestContext("GET", "/test", new HashMap<>()));
        filter.doFilter(context2, chain);
        
        Assertions.assertFalse(backendCalled[0]);
        Assertions.assertEquals("HIT", context2.getResponse().getHeader("X-Cache"));
        Assertions.assertEquals("data", context2.getResponse().getBody());
    }

    @Test
    public void testCachingFilterRejectsEmptyMethods() {
        ResponseCache cache = new ResponseCache(1, 1000L);
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new CachingFilter(cache, Collections.emptyList(), Collections.singleton(""), "X-Cache");
        });
    }

    @Test
    public void testCachingFilterDoesNotCacheNonGetByDefault() throws Exception {
        ResponseCache cache = new ResponseCache(1, 1000L);
        CachingFilter filter = new CachingFilter(cache);
        
        RequestContext request = new RequestContext("POST", "/test", new HashMap<>());
        HttpContext context = new HttpContext(request);
        
        boolean[] backendCalled = {false};
        FilterChain chain = new FilterChain(Collections.emptyList(), ctx -> {
            backendCalled[0] = true;
            ctx.getResponse().setStatusCode(200);
        });
        
        filter.doFilter(context, chain);
        
        Assertions.assertTrue(backendCalled[0]);
        // Should not have set X-Cache header because it's not a cacheable method
        Assertions.assertNull(context.getResponse().getHeader("X-Cache"));
    }
}
