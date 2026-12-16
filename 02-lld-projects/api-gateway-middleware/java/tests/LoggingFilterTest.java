import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

public class LoggingFilterTest {

    @Test
    public void testLoggingNormalRequestFlow() throws Exception {
        AtomicLong clock = new AtomicLong(1000L);
        LoggingFilter filter = new LoggingFilter(clock::get);
        HttpContext context = new HttpContext(new RequestContext("GET", "/test", null));
        
        FilterChain chain = new FilterChain(null, ctx -> {
            clock.addAndGet(50L);
            ctx.getResponse().setStatusCode(200);
        });

        filter.doFilter(context, chain);

        List<String> entries = filter.getEntries();
        Assertions.assertEquals(2, entries.size());
        Assertions.assertEquals("REQUEST GET /test", entries.get(0));
        Assertions.assertEquals("RESPONSE GET /test -> 200 (50ms)", entries.get(1));
    }

    @Test
    public void testLoggingHandlesException() {
        AtomicLong clock = new AtomicLong(1000L);
        LoggingFilter filter = new LoggingFilter(clock::get);
        HttpContext context = new HttpContext(new RequestContext("POST", "/error", null));
        
        FilterChain chain = new FilterChain(null, ctx -> {
            clock.addAndGet(20L);
            throw new RuntimeException("Backend failed");
        });

        Assertions.assertThrows(RuntimeException.class, () -> {
            filter.doFilter(context, chain);
        });

        List<String> entries = filter.getEntries();
        Assertions.assertEquals(2, entries.size());
        Assertions.assertEquals("REQUEST POST /error", entries.get(0));
        Assertions.assertEquals("RESPONSE POST /error -> ERROR RuntimeException (20ms)", entries.get(1));
    }

    @Test
    public void testClearEntries() {
        LoggingFilter filter = new LoggingFilter();
        filter.getEntries(); // Access to ensure list exists
        filter.clear();
        Assertions.assertEquals(0, filter.getEntries().size());
    }
}
