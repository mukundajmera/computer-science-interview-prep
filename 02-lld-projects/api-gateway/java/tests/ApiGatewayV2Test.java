package tests;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;

public class ApiGatewayV2Test {

    // --- v2 tests ---
    @Test
    public void testV2RateLimiting() {
        v2_extended.ApiGateway gw = new v2_extended.ApiGateway();
        gw.addFilter(new v2_extended.ApiGateway.RateLimitFilter(2, 1));
        gw.registerBackend("users", req -> new v2_extended.ApiGateway.Response(200, null, "Users Data"));
        gw.addRoute("/api/users", "users");

        Map<String, String> headers = new HashMap<>();
        headers.put("Client-ID", "test_client");
        v2_extended.ApiGateway.Request req = new v2_extended.ApiGateway.Request("/api/users/1", "GET", headers, null);

        assertEquals(200, gw.handle(req).statusCode);
        assertEquals(200, gw.handle(req).statusCode);
        assertEquals(429, gw.handle(req).statusCode);
    }

    @Test
    public void testV2LoggingFilter() {
        v2_extended.ApiGateway gw = new v2_extended.ApiGateway();
        v2_extended.ApiGateway.LoggingFilter logger = new v2_extended.ApiGateway.LoggingFilter();
        gw.addFilter(logger);
        gw.registerBackend("users", req -> new v2_extended.ApiGateway.Response(200, null, "Users Data"));
        gw.addRoute("/api/users", "users");

        v2_extended.ApiGateway.Request req = new v2_extended.ApiGateway.Request("/api/users/1", "GET", null, null);
        gw.handle(req);
        
        assertEquals(1, logger.logs.size());
        assertTrue(logger.logs.get(0).contains("200"));
    }
    
    @Test
    public void testV2MultipleFilters() {
        v2_extended.ApiGateway gw = new v2_extended.ApiGateway();
        gw.addFilter(new v2_extended.ApiGateway.AuthFilter());
        gw.addFilter(new v2_extended.ApiGateway.RateLimitFilter(2, 1));
        gw.registerBackend("users", req -> new v2_extended.ApiGateway.Response(200, null, "Users Data"));
        gw.addRoute("/api/users", "users");
        
        Map<String, String> headers1 = new HashMap<>();
        headers1.put("Client-ID", "test");
        v2_extended.ApiGateway.Request req1 = new v2_extended.ApiGateway.Request("/api/users/1", "GET", headers1, null);
        assertEquals(401, gw.handle(req1).statusCode);
        
        Map<String, String> headers2 = new HashMap<>();
        headers2.put("Authorization", "token");
        headers2.put("Client-ID", "test");
        v2_extended.ApiGateway.Request req2 = new v2_extended.ApiGateway.Request("/api/users/1", "GET", headers2, null);
        assertEquals(200, gw.handle(req2).statusCode);
    }

    @Test
    public void testV2IdempotencyKeyEnablesRetryOnPost() {
        v2_extended.ApiGateway gw = new v2_extended.ApiGateway();
        int[] calls = {0};
        gw.registerBackend("svc", req -> new v2_extended.ApiGateway.Response(++calls[0] == 1 ? 503 : 200, null, "x"));
        gw.addRoute("/api", "svc");
        Map<String, String> headers = new HashMap<>();
        headers.put("Idempotency-Key", "k");
        v2_extended.ApiGateway.Request req = new v2_extended.ApiGateway.Request("/api/x", "POST", headers, null);
        assertEquals(200, gw.handle(req).statusCode);
        assertEquals(2, calls[0]);
    }

    @Test
    public void testV2PostWithoutKeyIsNotRetried() {
        v2_extended.ApiGateway gw = new v2_extended.ApiGateway();
        int[] calls = {0};
        gw.registerBackend("svc", req -> { calls[0]++; throw new RuntimeException("fail"); });
        gw.addRoute("/api", "svc");
        v2_extended.ApiGateway.Request req = new v2_extended.ApiGateway.Request("/api/x", "POST", new HashMap<>(), null);
        assertEquals(500, gw.handle(req).statusCode);
        assertEquals(1, calls[0]);
    }

    @Test
    public void testV2PayloadLimitBoundary() {
        v2_extended.ApiGateway gw = new v2_extended.ApiGateway();
        gw.registerBackend("svc", req -> new v2_extended.ApiGateway.Response(200, null, "OK"));
        gw.addRoute("/api", "svc");
        StringBuilder exact = new StringBuilder();
        for (int i = 0; i < 1024 * 1024; i++) exact.append('a');
        v2_extended.ApiGateway.Request ok = new v2_extended.ApiGateway.Request("/api/x", "POST", new HashMap<>(), exact.toString());
        v2_extended.ApiGateway.Request big = new v2_extended.ApiGateway.Request("/api/x", "POST", new HashMap<>(), exact.toString() + "a");
        assertEquals(200, gw.handle(ok).statusCode);
        assertEquals(413, gw.handle(big).statusCode);
    }

    @Test
    public void testV2RouteNotFound() {
        v2_extended.ApiGateway gw = new v2_extended.ApiGateway();
        assertEquals(404, gw.handle(new v2_extended.ApiGateway.Request("/none", "GET", new HashMap<>(), null)).statusCode);
    }
}
