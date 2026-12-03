package tests;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;

public class ApiGatewayAll_versionsTest {

    // --- v1 tests ---
    @Test
    public void testV1BasicRouting() {
        v1_basic.ApiGateway gw = new v1_basic.ApiGateway();
        gw.registerBackend("users", req -> new v1_basic.ApiGateway.Response(200, null, "Users Data"));
        gw.addRoute("/api/users", "users");

        v1_basic.ApiGateway.Request req = new v1_basic.ApiGateway.Request("/api/users/1", "GET", null, null);
        v1_basic.ApiGateway.Response res = gw.handle(req);
        assertEquals(200, res.statusCode);
        assertEquals("Users Data", res.body);
    }

    @Test
    public void testV1NotFound() {
        v1_basic.ApiGateway gw = new v1_basic.ApiGateway();
        v1_basic.ApiGateway.Request req = new v1_basic.ApiGateway.Request("/api/unknown", "GET", null, null);
        v1_basic.ApiGateway.Response res = gw.handle(req);
        assertEquals(404, res.statusCode);
    }

    @Test
    public void testV1AuthFilterUnauthorized() {
        v1_basic.ApiGateway gw = new v1_basic.ApiGateway();
        gw.addPreFilter(new v1_basic.ApiGateway.AuthFilter());
        gw.registerBackend("users", req -> new v1_basic.ApiGateway.Response(200, null, "Users Data"));
        gw.addRoute("/api/users", "users");

        v1_basic.ApiGateway.Request req = new v1_basic.ApiGateway.Request("/api/users/1", "GET", null, null);
        v1_basic.ApiGateway.Response res = gw.handle(req);
        assertEquals(401, res.statusCode);
    }

    @Test
    public void testV1AuthFilterAuthorized() {
        v1_basic.ApiGateway gw = new v1_basic.ApiGateway();
        gw.addPreFilter(new v1_basic.ApiGateway.AuthFilter());
        gw.registerBackend("users", req -> new v1_basic.ApiGateway.Response(200, null, "Users Data"));
        gw.addRoute("/api/users", "users");

        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer token");
        v1_basic.ApiGateway.Request req = new v1_basic.ApiGateway.Request("/api/users/1", "GET", headers, null);
        v1_basic.ApiGateway.Response res = gw.handle(req);
        assertEquals(200, res.statusCode);
    }
    
    @Test
    public void testV1BackendError() {
        v1_basic.ApiGateway gw = new v1_basic.ApiGateway();
        gw.registerBackend("users", req -> {
            throw new RuntimeException("DB Error");
        });
        gw.addRoute("/api/users", "users");
        
        v1_basic.ApiGateway.Request req = new v1_basic.ApiGateway.Request("/api/users/1", "POST", null, null);
        v1_basic.ApiGateway.Response res = gw.handle(req);
        assertEquals(500, res.statusCode);
    }
    
    @Test
    public void testV1BoundedRequestBody() {
        v1_basic.ApiGateway gw = new v1_basic.ApiGateway();
        gw.registerBackend("users", req -> new v1_basic.ApiGateway.Response(200, null, "OK"));
        gw.addRoute("/api/users", "users");
        
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 1024 * 1024 + 1; i++) {
            sb.append("a");
        }
        v1_basic.ApiGateway.Request req = new v1_basic.ApiGateway.Request("/api/users/1", "POST", null, sb.toString());
        v1_basic.ApiGateway.Response res = gw.handle(req);
        assertEquals(413, res.statusCode);
    }

    @Test
    public void testV1DownstreamCancellation() {
        v1_basic.ApiGateway gw = new v1_basic.ApiGateway();
        gw.registerBackend("users", req -> new v1_basic.ApiGateway.Response(200, null, "OK"));
        gw.addRoute("/api/users", "users");
        
        v1_basic.ApiGateway.Request req = new v1_basic.ApiGateway.Request("/api/users/1", "GET", null, null);
        req.isCancelled = true;
        v1_basic.ApiGateway.Response res = gw.handle(req);
        assertEquals(499, res.statusCode);
    }

    @Test
    public void testV1DeadlinePropagation() {
        v1_basic.ApiGateway gw = new v1_basic.ApiGateway();
        gw.registerBackend("users", req -> new v1_basic.ApiGateway.Response(200, null, "OK"));
        gw.addRoute("/api/users", "users");
        
        v1_basic.ApiGateway.Request req = new v1_basic.ApiGateway.Request("/api/users/1", "GET", null, null);
        req.deadlineMs = System.currentTimeMillis() - 1000; // Past
        v1_basic.ApiGateway.Response res = gw.handle(req);
        assertEquals(504, res.statusCode);
    }

    @Test
    public void testV1DuplicateRetryEligibility() {
        v1_basic.ApiGateway gw = new v1_basic.ApiGateway();
        int[] calls = {0};
        gw.registerBackend("users", req -> {
            calls[0]++;
            if (calls[0] == 1) throw new RuntimeException("DB Error");
            return new v1_basic.ApiGateway.Response(200, null, "OK");
        });
        gw.addRoute("/api/users", "users");
        
        v1_basic.ApiGateway.Request req = new v1_basic.ApiGateway.Request("/api/users/1", "GET", null, null);
        v1_basic.ApiGateway.Response res = gw.handle(req);
        assertEquals(200, res.statusCode);
        assertEquals(2, calls[0]);
    }
}
