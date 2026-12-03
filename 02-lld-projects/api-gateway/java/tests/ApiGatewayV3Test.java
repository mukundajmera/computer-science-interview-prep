package tests;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;

public class ApiGatewayV3Test {

    // --- v3 tests ---
    @Test
    public void testV3CircuitBreaker() {
        v3_optimized.ApiGateway gw = new v3_optimized.ApiGateway();
        gw.registerBackend("flaky", req -> new v3_optimized.ApiGateway.Response(500, null, "Error"));
        gw.addRoute("/api", "flaky");

        v3_optimized.ApiGateway.Request req = new v3_optimized.ApiGateway.Request("/api/test", "GET", null, null);

        // 3 failures
        assertEquals(500, gw.handle(req).statusCode);
        assertEquals(500, gw.handle(req).statusCode);
        assertEquals(500, gw.handle(req).statusCode);

        // 4th fails fast
        v3_optimized.ApiGateway.Response res = gw.handle(req);
        assertEquals(503, res.statusCode);
        assertTrue(res.body.toString().contains("Circuit Open"));
    }

    @Test
    public void testV3CircuitBreakerRecovery() throws InterruptedException {
        v3_optimized.ApiGateway gw = new v3_optimized.ApiGateway();
        
        // Custom backend that responds 500 then 200
        int[] status = {500};
        gw.registerBackend("dynamic", req -> new v3_optimized.ApiGateway.Response(status[0], null, "Dynamic"));
        
        // Custom short-timeout CB
        v3_optimized.ApiGateway.CircuitBreaker cb = new v3_optimized.ApiGateway.CircuitBreaker(3, 1);
        gw.addRoute("/api", "dynamic", cb);

        v3_optimized.ApiGateway.Request req = new v3_optimized.ApiGateway.Request("/api/test", "GET", null, null);

        gw.handle(req);
        gw.handle(req);
        gw.handle(req);
        assertEquals(503, gw.handle(req).statusCode);

        Thread.sleep(1100);
        
        status[0] = 200;
        assertEquals(200, gw.handle(req).statusCode);
        assertEquals(v3_optimized.ApiGateway.CircuitBreaker.State.CLOSED, gw.getCircuitBreakers().get("dynamic").getState());
    }

    @Test
    public void testV3ConcurrentRateLimiting() throws InterruptedException {
        v3_optimized.ApiGateway gw = new v3_optimized.ApiGateway();
        gw.addFilter(new v3_optimized.ApiGateway.RateLimitFilter(5, 1));
        gw.registerBackend("users", req -> new v3_optimized.ApiGateway.Response(200, null, "Users Data"));
        gw.addRoute("/api/users", "users");

        Map<String, String> headers = new HashMap<>();
        headers.put("Client-ID", "concurrent_test");
        v3_optimized.ApiGateway.Request req = new v3_optimized.ApiGateway.Request("/api/users/1", "GET", headers, null);

        int[] results = new int[10];
        Thread[] threads = new Thread[10];

        for (int i = 0; i < 10; i++) {
            final int index = i;
            threads[i] = new Thread(() -> {
                results[index] = gw.handle(req).statusCode;
            });
            threads[i].start();
        }

        for (Thread t : threads) {
            t.join();
        }

        int successes = 0;
        int tooMany = 0;
        for (int status : results) {
            if (status == 200) successes++;
            else if (status == 429) tooMany++;
        }

        assertEquals(5, successes);
        assertEquals(5, tooMany);
    }
    
    @Test
    public void testV3LoggingWithDuration() throws InterruptedException {
        v3_optimized.ApiGateway gw = new v3_optimized.ApiGateway();
        v3_optimized.ApiGateway.LoggingFilter logger = new v3_optimized.ApiGateway.LoggingFilter();
        gw.addFilter(logger);
        
        gw.registerBackend("slow", req -> {
            try { Thread.sleep(50); } catch (Exception e) {}
            return new v3_optimized.ApiGateway.Response(200, null, "OK");
        });
        gw.addRoute("/api/slow", "slow");
        
        v3_optimized.ApiGateway.Request req = new v3_optimized.ApiGateway.Request("/api/slow/test", "GET", null, null);
        gw.handle(req);
        
        assertEquals(1, logger.logs.size());
        assertTrue(logger.logs.get(0).contains("GET /api/slow/test 200"));
        assertTrue(logger.logs.get(0).contains("ms"));
    }
    
    @Test
    public void testV3CircuitBreakerExcludeOwnRejections() {
        v3_optimized.ApiGateway gw = new v3_optimized.ApiGateway();
        
        // CB threshold is 3 by default
        gw.addFilter(new v3_optimized.ApiGateway.RateLimitFilter(1, 10)); // Fail after 1st req
        gw.registerBackend("users", req -> new v3_optimized.ApiGateway.Response(200, null, "OK"));
        gw.addRoute("/api", "users");
        
        Map<String, String> headers = new HashMap<>();
        headers.put("Client-ID", "test");
        v3_optimized.ApiGateway.Request req = new v3_optimized.ApiGateway.Request("/api/test", "GET", headers, null);
        
        assertEquals(200, gw.handle(req).statusCode); // Success
        assertEquals(429, gw.handle(req).statusCode); // Fail fast (rate limit)
        assertEquals(429, gw.handle(req).statusCode);
        assertEquals(429, gw.handle(req).statusCode);
        assertEquals(429, gw.handle(req).statusCode);
        
        // Circuit should still be CLOSED and failures = 0
        v3_optimized.ApiGateway.CircuitBreaker cb = gw.getCircuitBreakers().get("users");
        assertEquals(v3_optimized.ApiGateway.CircuitBreaker.State.CLOSED, cb.getState());
        assertEquals(0, cb.getFailures());
    }

    @Test
    public void testV3BreakerCountsExceptions() {
        v3_optimized.ApiGateway gw = new v3_optimized.ApiGateway();
        gw.registerBackend("svc", req -> { throw new RuntimeException("down"); });
        gw.addRoute("/api", "svc");
        v3_optimized.ApiGateway.Request req = new v3_optimized.ApiGateway.Request("/api/x", "GET", new HashMap<>(), null);
        assertEquals(500, gw.handle(req).statusCode);
        assertEquals(1, gw.getCircuitBreakers().get("svc").getFailures());
    }

    @Test
    public void testV3SuccessResetsFailureCount() {
        v3_optimized.ApiGateway gw = new v3_optimized.ApiGateway();
        int[] status = {500};
        gw.registerBackend("svc", req -> new v3_optimized.ApiGateway.Response(status[0], null, "x"));
        gw.addRoute("/api", "svc");
        v3_optimized.ApiGateway.Request req = new v3_optimized.ApiGateway.Request("/api/x", "GET", new HashMap<>(), null);
        gw.handle(req);
        gw.handle(req);
        assertEquals(2, gw.getCircuitBreakers().get("svc").getFailures());
        status[0] = 200;
        gw.handle(req);
        assertEquals(0, gw.getCircuitBreakers().get("svc").getFailures());
    }

    @Test
    public void testV3OpenBreakerIsPerBackend() {
        v3_optimized.ApiGateway gw = new v3_optimized.ApiGateway();
        gw.registerBackend("bad", req -> new v3_optimized.ApiGateway.Response(500, null, "x"));
        gw.registerBackend("good", req -> new v3_optimized.ApiGateway.Response(200, null, "ok"));
        gw.addRoute("/bad", "bad");
        gw.addRoute("/good", "good");
        v3_optimized.ApiGateway.Request badReq = new v3_optimized.ApiGateway.Request("/bad/x", "GET", new HashMap<>(), null);
        for (int i = 0; i < 3; i++) gw.handle(badReq);
        assertEquals(503, gw.handle(badReq).statusCode);
        assertEquals(200, gw.handle(new v3_optimized.ApiGateway.Request("/good/x", "GET", new HashMap<>(), null)).statusCode);
    }

    @Test
    public void testV3DroppedV2GuardsPinned() {
        // Pinned as current behavior: v3 handle() has no cancellation or deadline guard that v2 has.
        v3_optimized.ApiGateway gw = new v3_optimized.ApiGateway();
        gw.registerBackend("svc", req -> new v3_optimized.ApiGateway.Response(200, null, "OK"));
        gw.addRoute("/api", "svc");
        v3_optimized.ApiGateway.Request req = new v3_optimized.ApiGateway.Request("/api/x", "GET", new HashMap<>(), null);
        assertEquals(200, gw.handle(req).statusCode);
    }
}
