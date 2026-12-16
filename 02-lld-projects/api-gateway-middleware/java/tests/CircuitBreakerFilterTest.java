import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicLong;

public class CircuitBreakerFilterTest {

    @Test
    public void testNormalFlowSuccess() throws Exception {
        AtomicLong clock = new AtomicLong(1000L);
        CircuitBreakerFilter filter = new CircuitBreakerFilter(2, 5000L, clock::get);
        HttpContext context = new HttpContext(new RequestContext("GET", "/test", Collections.emptyMap()));
        FilterChain chain = new FilterChain(Collections.emptyList(), ctx -> ctx.getResponse().setStatusCode(200));

        filter.doFilter(context, chain);

        Assertions.assertEquals(CircuitBreakerFilter.State.CLOSED, filter.getState());
        Assertions.assertEquals(200, context.getResponse().getStatusCode());
    }

    @Test
    public void testCircuitOpensAfterThresholdFailures() throws Exception {
        AtomicLong clock = new AtomicLong(1000L);
        CircuitBreakerFilter filter = new CircuitBreakerFilter(1, 5000L, clock::get);
        
        // Fail once
        HttpContext context1 = new HttpContext(new RequestContext("GET", "/test", Collections.emptyMap()));
        FilterChain chain1 = new FilterChain(Collections.emptyList(), ctx -> ctx.getResponse().setStatusCode(500));
        filter.doFilter(context1, chain1);

        Assertions.assertEquals(CircuitBreakerFilter.State.OPEN, filter.getState());

        // Next request should be rejected with 503
        HttpContext context2 = new HttpContext(new RequestContext("GET", "/test", Collections.emptyMap()));
        filter.doFilter(context2, new FilterChain(Collections.emptyList(), ctx -> {}));

        Assertions.assertEquals(503, context2.getResponse().getStatusCode());
    }

    @Test
    public void testConstructorValidation() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new CircuitBreakerFilter(0, 1000L, System::currentTimeMillis);
        });
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new CircuitBreakerFilter(1, -1L, System::currentTimeMillis);
        });
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new CircuitBreakerFilter(1, 1000L, null);
        });
    }
}
