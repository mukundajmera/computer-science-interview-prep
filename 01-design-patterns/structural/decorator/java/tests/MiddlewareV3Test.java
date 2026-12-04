import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class MiddlewareV3Test {

    private HttpRequest request(String path, String method, String token, String ip) {
        HttpRequest req = new HttpRequest(method, path);
        if (token != null) {
            req.setHeader("Authorization", "Bearer " + token);
        }
        if (ip != null) {
            req.setHeader("X-Client-IP", ip);
        }
        return req;
    }

    private HttpRequest get(String path) {
        return request(path, "GET", null, null);
    }

    @Test
    @DisplayName("Application handler routes by path")
    void testApplicationRoutes() {
        RequestHandler app = new ApplicationHandler();
        HttpResponse users = app.handle(get("/api/users"));
        assertEquals(200, users.getStatusCode());
        assertTrue(users.getBody().contains("Alice"));
        assertEquals("application/json", users.getHeader("Content-Type"));
        assertEquals(404, app.handle(get("/nope")).getStatusCode());
        assertEquals(401, app.handle(get("/api/protected")).getStatusCode());
    }

    @Test
    @DisplayName("Authentication sets the user only for a valid token")
    void testAuthentication() {
        RequestHandler handler = new AuthenticationMiddleware(new ApplicationHandler());
        HttpRequest good = request("/api/protected", "GET", "valid-token-123", null);
        assertEquals(200, handler.handle(good).getStatusCode());
        assertEquals("AuthenticatedUser", good.getAttribute("user"));
        HttpRequest bad = request("/api/protected", "GET", "wrong", null);
        assertEquals(401, handler.handle(bad).getStatusCode());
        assertNull(bad.getAttribute("user"));
    }

    @Test
    @DisplayName("Authentication ignores a non-Bearer scheme")
    void testNonBearer() {
        RequestHandler handler = new AuthenticationMiddleware(new ApplicationHandler());
        HttpRequest req = get("/api/protected");
        req.setHeader("Authorization", "Basic valid-token-123");
        assertEquals(401, handler.handle(req).getStatusCode());
    }

    @Test
    @DisplayName("Rate limit blocks the sixth request from one client only")
    void testRateLimit() {
        RequestHandler handler = new RateLimitMiddleware(new ApplicationHandler());
        for (int i = 0; i < 5; i++) {
            assertEquals(200, handler.handle(request("/api/users", "GET", null, "1.1.1.1")).getStatusCode());
        }
        HttpResponse blocked = handler.handle(request("/api/users", "GET", null, "1.1.1.1"));
        assertEquals(429, blocked.getStatusCode());
        assertEquals("60", blocked.getHeader("Retry-After"));
        assertEquals(200, handler.handle(request("/api/users", "GET", null, "2.2.2.2")).getStatusCode());
    }

    @Test
    @DisplayName("Requests without an IP share the unknown counter")
    void testUnknownIp() {
        RequestHandler handler = new RateLimitMiddleware(new ApplicationHandler());
        for (int i = 0; i < 5; i++) {
            assertEquals(200, handler.handle(get("/api/users")).getStatusCode());
        }
        assertEquals(429, handler.handle(get("/api/users")).getStatusCode());
    }

    @Test
    @DisplayName("Caching marks MISS then HIT for GET")
    void testCaching() {
        RequestHandler handler = new CachingMiddleware(new ApplicationHandler());
        assertEquals("MISS", handler.handle(get("/api/users")).getHeader("X-Cache"));
        assertEquals("HIT", handler.handle(get("/api/users")).getHeader("X-Cache"));
    }

    @Test
    @DisplayName("Caching skips non-GET and non-200 responses")
    void testCachingSkips() {
        RequestHandler handler = new CachingMiddleware(new ApplicationHandler());
        assertNull(handler.handle(request("/api/users", "POST", null, null)).getHeader("X-Cache"));
        assertEquals("MISS", handler.handle(get("/nope")).getHeader("X-Cache"));
        assertEquals("MISS", handler.handle(get("/nope")).getHeader("X-Cache"));
    }

    @Test
    @DisplayName("Logging middleware passes the response through")
    void testLogging() {
        RequestHandler handler = new LoggingMiddleware(new ApplicationHandler());
        assertEquals(200, handler.handle(get("/api/users")).getStatusCode());
        assertEquals(404, handler.handle(get("/nope")).getStatusCode());
    }

    @Test
    @DisplayName("Full stack serves an authenticated request")
    void testFullStack() {
        RequestHandler handler = new LoggingMiddleware(new RateLimitMiddleware(
            new CachingMiddleware(new AuthenticationMiddleware(new ApplicationHandler()))));
        HttpResponse response = handler.handle(request("/api/protected", "GET", "valid-token-123", "9.9.9.9"));
        assertEquals(200, response.getStatusCode());
        assertTrue(response.getBody().contains("Welcome"));
    }

    @Test
    @DisplayName("Full stack caches before authentication")
    void testCacheBeforeAuth() {
        // Pinned as current behavior: the cache sits outside the auth middleware, so a response
        // cached for an authenticated caller is served to an unauthenticated one.
        RequestHandler handler = new LoggingMiddleware(new RateLimitMiddleware(
            new CachingMiddleware(new AuthenticationMiddleware(new ApplicationHandler()))));
        handler.handle(request("/api/protected", "GET", "valid-token-123", "9.9.9.9"));
        HttpResponse second = handler.handle(request("/api/protected", "GET", null, "8.8.8.8"));
        assertEquals(200, second.getStatusCode());
        assertEquals("HIT", second.getHeader("X-Cache"));
    }
}
