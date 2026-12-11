import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Runnable demonstration of the v2 ordered pipeline.
 *
 * <p>Prints the real execution trace so the three merge rules are visible: lower
 * order runs first, a global filter wins a tie against a route filter at the
 * same order, and filters that share an order inside one list keep their
 * registration order. It then shows the snapshot rule: a global filter added
 * after a route is registered does not join that route's pipeline.
 */
public class ApiGatewayMiddlewareV2Demo {

    private static Filter tracer(String label, List<String> trace) {
        return (ctx, chain) -> {
            trace.add(label);
            chain.doFilter(ctx);
        };
    }

    public static void main(String[] args) {
        List<String> trace = new ArrayList<>();
        AtomicLong clock = new AtomicLong(1_000L);

        Set<String> tokens = new HashSet<>(Collections.singletonList("Bearer secret-token"));
        AuthenticationFilter auth = new AuthenticationFilter(tokens);
        LoggingFilter logging = new LoggingFilter(clock::get);
        RateLimitingFilter rateLimit = new RateLimitingFilter(3, 1_000L, clock::get);

        ApiGateway gateway = new ApiGateway();
        gateway.addGlobalFilter("auth", 10, auth);
        gateway.addGlobalFilter("logging", 20, logging);
        gateway.addGlobalFilter("rate-limit", 30, rateLimit);
        gateway.addGlobalFilter("global-trace", 40, tracer("global-trace(40)", trace));

        Route orders = gateway.addRoute(
                "/api/orders",
                Arrays.asList(
                        new OrderedFilter("route-first", 15, tracer("route-first(15)", trace)),
                        new OrderedFilter("route-tie", 40, tracer("route-tie(40)", trace))),
                ctx -> {
                    ctx.getResponse().setStatusCode(200);
                    ctx.getResponse().setBody("{\"service\":\"orders\"}");
                });

        System.out.println("1. /api/orders merged pipeline size: " + orders.getPipeline().size());

        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer secret-token");
        headers.put("X-Client-Id", "demo-client");

        ResponseContext ok = gateway.handle(new RequestContext("GET", "/api/orders/42", headers));
        System.out.println("2. Authorized request: " + ok.getStatusCode() + " " + ok.getBody());
        System.out.println("   execution trace: " + trace);

        trace.clear();
        ResponseContext unauth = gateway.handle(new RequestContext("GET", "/api/orders/42", null));
        System.out.println("3. Missing token: " + unauth.getStatusCode() + " " + unauth.getBody()
                + " trace: " + trace);

        gateway.addGlobalFilter("late-trace", 5, tracer("late-trace(5)", trace));
        ResponseContext afterLateFilter = gateway.handle(new RequestContext("GET", "/api/orders/43", headers));
        System.out.println("4. After a global filter is added at order 5, /api/orders still runs "
                + orders.getPipeline().size() + " filters (snapshot), status " + afterLateFilter.getStatusCode());

        Route late = gateway.addRoute("/api/late", ctx -> {
            ctx.getResponse().setStatusCode(200);
            ctx.getResponse().setBody("{\"service\":\"late\"}");
        });
        System.out.println("5. A route registered after that change runs " + late.getPipeline().size() + " filters");

        ResponseContext notFound = gateway.handle(new RequestContext("GET", "/api/unknown", headers));
        System.out.println("6. Unmatched route: " + notFound.getStatusCode() + " " + notFound.getBody());

        System.out.println("7. Log entries recorded: " + logging.getEntries().size());
    }
}
