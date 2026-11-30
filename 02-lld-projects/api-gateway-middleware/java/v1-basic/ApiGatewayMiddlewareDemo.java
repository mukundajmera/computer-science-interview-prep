import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Runnable demonstration exercising the core middleware pipeline flows:
 * successful routing, authentication short-circuit (401), rate limiting (429)
 * with injectable clock recovery, circuit breaker tripping (503), unmatched
 * routes (404), and structured exception handling (500).
 */
public class ApiGatewayMiddlewareDemo {

    public static void main(String[] args) {
        AtomicLong fakeClock = new AtomicLong(1_000L);

        LoggingFilter loggingFilter = new LoggingFilter(fakeClock::get);
        Set<String> tokens = new HashSet<>(Collections.singletonList("Bearer secret-token"));
        AuthenticationFilter authFilter = new AuthenticationFilter(tokens);
        RateLimitingFilter rateLimitingFilter = new RateLimitingFilter(2, 1_000L, fakeClock::get);
        CircuitBreakerFilter circuitBreakerFilter = new CircuitBreakerFilter(2, 5_000L, fakeClock::get);

        ApiGateway gateway = new ApiGateway();
        gateway.addFilter(loggingFilter);
        gateway.addFilter(authFilter);
        gateway.addFilter(rateLimitingFilter);

        gateway.addRoute("/api/orders", ctx -> {
            ctx.getResponse().setStatusCode(200);
            ctx.getResponse().setHeader("Content-Type", "application/json");
            ctx.getResponse().setBody("{\"service\":\"orders\",\"path\":\"" + ctx.getRequest().getPath() + "\"}");
        });

        gateway.addRoute("/api/payments", Collections.singletonList(circuitBreakerFilter), ctx -> {
            ctx.getResponse().setStatusCode(500);
            ctx.getResponse().setBody("{\"error\":\"Payment upstream timeout\"}");
        });

        gateway.addRoute("/api/crash", ctx -> {
            throw new IllegalStateException("Unexpected database failure");
        });

        Map<String, String> validHeaders = new HashMap<>();
        validHeaders.put("Authorization", "Bearer secret-token");
        validHeaders.put("X-Client-Id", "client-1");

        ResponseContext ok = gateway.handle(new RequestContext("GET", "/api/orders/42", validHeaders));
        System.out.println("1. Authorized request: " + ok.getStatusCode() + " " + ok.getBody());

        ResponseContext unauth = gateway.handle(new RequestContext("GET", "/api/orders/42", null));
        System.out.println("2. Missing token: " + unauth.getStatusCode() + " " + unauth.getBody());

        ResponseContext secondAllowed = gateway.handle(new RequestContext("GET", "/api/orders/43", validHeaders));
        ResponseContext limited = gateway.handle(new RequestContext("GET", "/api/orders/44", validHeaders));
        System.out.println("3. Second allowed: " + secondAllowed.getStatusCode()
                + " | Third rate-limited: " + limited.getStatusCode() + " " + limited.getBody());

        fakeClock.addAndGet(1_000L);
        ResponseContext recovered = gateway.handle(new RequestContext("GET", "/api/orders/45", validHeaders));
        System.out.println("4. After window advance: " + recovered.getStatusCode() + " " + recovered.getBody());

        fakeClock.addAndGet(1_000L);
        ResponseContext fail1 = gateway.handle(new RequestContext("POST", "/api/payments/charge", validHeaders));
        ResponseContext fail2 = gateway.handle(new RequestContext("POST", "/api/payments/charge", validHeaders));
        fakeClock.addAndGet(1_000L);
        ResponseContext openCircuit = gateway.handle(new RequestContext("POST", "/api/payments/charge", validHeaders));
        System.out.println("5. Circuit breaker: fail1=" + fail1.getStatusCode()
                + ", fail2=" + fail2.getStatusCode()
                + ", open=" + openCircuit.getStatusCode() + " " + openCircuit.getBody());

        ResponseContext notFound = gateway.handle(new RequestContext("GET", "/api/unknown", validHeaders));
        System.out.println("6. Unmatched route: " + notFound.getStatusCode() + " " + notFound.getBody());

        fakeClock.addAndGet(1_000L);
        ResponseContext crashed = gateway.handle(new RequestContext("GET", "/api/crash", validHeaders));
        System.out.println("7. Backend exception: " + crashed.getStatusCode() + " " + crashed.getBody());

        System.out.println("8. Recorded log entries (" + loggingFilter.getEntries().size() + "):");
        for (int i = 0; i < Math.min(6, loggingFilter.getEntries().size()); i++) {
            System.out.println("   " + loggingFilter.getEntries().get(i));
        }
    }
}
