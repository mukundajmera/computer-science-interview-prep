import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Runs the v3 gateway end to end: a bounded, TTL-and-LRU response cache placed
 * late in the route pipeline, with a fake clock so expiry is visible in the
 * output without sleeping.
 */
public class ApiGatewayMiddlewareV3Demo {

    public static void main(String[] args) throws Exception {
        AtomicLong clock = new AtomicLong(1_000L);
        ResponseCache cache = new ResponseCache(2, 5_000L, clock::get);
        CachingFilter cachingFilter = new CachingFilter(cache,
                Arrays.asList("Accept-Language"),
                Collections.singleton("GET"), "X-Cache");

        ApiGateway gateway = new ApiGateway();
        gateway.addGlobalFilter("auth", 10,
                new AuthenticationFilter(new HashSet<>(Collections.singleton("demo-token"))));
        gateway.addGlobalFilter("log", 50, new LoggingFilter());

        AtomicInteger backendCalls = new AtomicInteger();
        BackendHandler orders = context -> {
            backendCalls.incrementAndGet();
            context.getResponse().setStatusCode(200);
            context.getResponse().setHeader("Content-Type", "application/json");
            context.getResponse().setBody("{\"order\":42,\"backendCalls\":"
                    + backendCalls.get() + "}");
        };
        List<OrderedFilter> routeFilters = Arrays.asList(
                new OrderedFilter("cache", 90, cachingFilter));
        gateway.addRoute("/api/orders", routeFilters, orders);

        System.out.println("1. first GET /api/orders/42: " + call(gateway, "GET", "/api/orders/42", "en"));
        System.out.println("2. repeat GET:            " + call(gateway, "GET", "/api/orders/42", "en"));
        System.out.println("   backend calls so far:  " + backendCalls.get());
        System.out.println("3. same path, fr header:  " + call(gateway, "GET", "/api/orders/42", "fr"));
        System.out.println("   backend calls so far:  " + backendCalls.get());

        clock.addAndGet(5_000L);
        System.out.println("4. after the TTL passes:  " + call(gateway, "GET", "/api/orders/42", "en"));
        System.out.println("   backend calls so far:  " + backendCalls.get());

        call(gateway, "GET", "/api/orders/43", "en");
        call(gateway, "GET", "/api/orders/42", "en");
        call(gateway, "GET", "/api/orders/44", "en");
        System.out.println("5. cap is 2, three keys were used, cache size: " + cache.size());
        System.out.println("6. hits=" + cache.getHits() + " misses=" + cache.getMisses()
                + " evictions=" + cache.getEvictions()
                + " expirations=" + cache.getExpirations()
                + String.format(" hitRate=%.2f", cache.hitRate()));
    }

    private static String call(ApiGateway gateway, String method, String path, String language)
            throws Exception {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "demo-token");
        headers.put("Accept-Language", language);
        ResponseContext response = gateway.handle(new RequestContext(method, path, headers));
        return response.getStatusCode() + " cache=" + response.getHeader("X-Cache")
                + " body=" + response.getBody();
    }
}
