import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * v2 track tests: the merged, order-sorted route pipeline.
 *
 * <p>One test per merge rule (order ascending, global before route on a tie,
 * registration order inside one list, snapshot at registration, route filters
 * stay on their route) plus the failure cases.
 */
public class ApiGatewayMiddlewareV2Test {

    private static Filter tracer(String label, List<String> trace) {
        return (ctx, chain) -> {
            trace.add(label);
            chain.doFilter(ctx);
        };
    }

    private static Map<String, String> authHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer valid");
        headers.put("X-Client-Id", "client-1");
        return headers;
    }

    private static ResponseContext call(ApiGateway gateway) {
        return gateway.handle(new RequestContext("GET", "/api/orders/1", authHeaders()));
    }

    @Test
    public void testLowerOrderRunsFirst() {
        List<String> trace = new ArrayList<>();
        ApiGateway gateway = new ApiGateway();
        gateway.addGlobalFilter("late", 30, tracer("late", trace));
        gateway.addGlobalFilter("early", 10, tracer("early", trace));
        gateway.addGlobalFilter("middle", 20, tracer("middle", trace));
        gateway.addRoute("/api/orders", ctx -> ctx.getResponse().setStatusCode(200));

        ResponseContext response = call(gateway);

        assertEquals(200, response.getStatusCode());
        assertEquals(Arrays.asList("early", "middle", "late"), trace);
    }

    @Test
    public void testGlobalFilterRunsBeforeRouteFilterAtTheSameOrder() {
        List<String> trace = new ArrayList<>();
        ApiGateway gateway = new ApiGateway();
        gateway.addGlobalFilter("global-tie", 50, tracer("global", trace));
        gateway.addRoute(
                "/api/orders",
                Collections.singletonList(new OrderedFilter("route-tie", 50, tracer("route", trace))),
                ctx -> ctx.getResponse().setStatusCode(200));

        call(gateway);

        assertEquals(Arrays.asList("global", "route"), trace);
    }

    @Test
    public void testRegistrationOrderIsKeptInsideOneListAtTheSameOrder() {
        List<String> trace = new ArrayList<>();
        ApiGateway gateway = new ApiGateway();
        gateway.addGlobalFilter("first", 10, tracer("first", trace));
        gateway.addGlobalFilter("second", 10, tracer("second", trace));
        gateway.addGlobalFilter("third", 10, tracer("third", trace));
        gateway.addRoute("/api/orders", ctx -> ctx.getResponse().setStatusCode(200));

        call(gateway);

        assertEquals(Arrays.asList("first", "second", "third"), trace);
    }

    @Test
    public void testPipelineIsSnapshottedWhenTheRouteIsRegistered() {
        List<String> trace = new ArrayList<>();
        ApiGateway gateway = new ApiGateway();
        gateway.addGlobalFilter("before", 10, tracer("before", trace));
        Route route = gateway.addRoute("/api/orders", ctx -> ctx.getResponse().setStatusCode(200));
        int sizeAtRegistration = route.getPipeline().size();

        gateway.addGlobalFilter("after", 5, tracer("after", trace));
        call(gateway);

        assertEquals(1, sizeAtRegistration);
        assertEquals(1, route.getPipeline().size());
        assertEquals(Collections.singletonList("before"), trace);
    }

    @Test
    public void testRouteFiltersStayOnTheirOwnRoute() {
        List<String> trace = new ArrayList<>();
        ApiGateway gateway = new ApiGateway();
        gateway.addGlobalFilter("global", 10, tracer("global", trace));
        gateway.addRoute(
                "/api/orders",
                Collections.singletonList(new OrderedFilter("orders-only", 20, tracer("orders-only", trace))),
                ctx -> ctx.getResponse().setStatusCode(200));
        gateway.addRoute("/api/payments", ctx -> ctx.getResponse().setStatusCode(200));

        ResponseContext orders = gateway.handle(new RequestContext("GET", "/api/orders/1", authHeaders()));
        ResponseContext payments = gateway.handle(new RequestContext("GET", "/api/payments/1", authHeaders()));

        assertEquals(200, orders.getStatusCode());
        assertEquals(200, payments.getStatusCode());
        assertEquals(Arrays.asList("global", "orders-only", "global"), trace);
    }

    @Test
    public void testShortCircuitStillStopsTheOrderedPipeline() {
        AtomicInteger backendCalls = new AtomicInteger(0);
        ApiGateway gateway = new ApiGateway();
        gateway.addGlobalFilter("auth", 10,
                new AuthenticationFilter(new HashSet<>(Collections.singletonList("Bearer valid"))));
        gateway.addGlobalFilter("logging", 20, new LoggingFilter(() -> 1_000L));
        gateway.addRoute("/api/orders", ctx -> {
            backendCalls.incrementAndGet();
            ctx.getResponse().setStatusCode(200);
        });

        ResponseContext denied = gateway.handle(new RequestContext("GET", "/api/orders/1", null));
        ResponseContext allowed = call(gateway);

        assertEquals(401, denied.getStatusCode());
        assertEquals(200, allowed.getStatusCode());
        assertEquals(1, backendCalls.get());
    }

    @Test
    public void testUnorderedRegistrationRejectsNullFilter() {
        ApiGateway gateway = new ApiGateway();

        assertThrows(IllegalArgumentException.class, () -> gateway.addGlobalFilter("bad", 10, null));
        assertThrows(IllegalArgumentException.class, () -> new OrderedFilter("bad", 10, null));
        assertThrows(IllegalArgumentException.class, () -> gateway.addRoute("/api/orders", null, null));
    }
}
