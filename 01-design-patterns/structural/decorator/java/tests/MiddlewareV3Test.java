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

    private RequestHandler fullStack() {
        return new LoggingMiddleware(new RateLimitMiddleware(
            new CachingMiddleware(new AuthenticationMiddleware(new ApplicationHandler()))));
    }

    @Test
    @DisplayName("Full stack does not serve a cached authenticated response to an anonymous caller")
    void testCacheDoesNotLeakToAnonymous() {
        // Old code keyed the cache by path only: the anonymous request got the first caller's 200 as a HIT.
        RequestHandler handler = fullStack();
        HttpResponse first = handler.handle(request("/api/protected", "GET", "valid-token-123", "9.9.9.9"));
        HttpResponse second = handler.handle(request("/api/protected", "GET", null, "8.8.8.8"));
        assertEquals(200, first.getStatusCode());
        assertEquals(401, second.getStatusCode());
        assertEquals("{\"error\": \"Unauthorized\"}", second.getBody());
        assertEquals("MISS", second.getHeader("X-Cache"));
    }

    @Test
    @DisplayName("Full stack does not share a cache entry between credentials")
    void testCacheSeparatesCredentials() {
        RequestHandler handler = fullStack();
        assertEquals("MISS", handler.handle(request("/api/protected", "GET", "valid-token-123", "1.1.1.1")).getHeader("X-Cache"));
        assertEquals("MISS", handler.handle(request("/api/protected", "GET", "admin-token-456", "2.2.2.2")).getHeader("X-Cache"));
        HttpResponse bad = handler.handle(request("/api/protected", "GET", "wrong", "3.3.3.3"));
        assertEquals(401, bad.getStatusCode());
        assertEquals("MISS", bad.getHeader("X-Cache"));
        HttpResponse cased = handler.handle(request("/api/protected", "GET", "VALID-TOKEN-123", "3.3.3.4"));
        assertEquals(401, cased.getStatusCode());
        assertEquals("MISS", cased.getHeader("X-Cache"));
    }

    @Test
    @DisplayName("Regression guard (passes on old code too): same credential and anonymous public paths still hit the cache")
    void testCacheStillHitsForTheSameCredential() {
        RequestHandler handler = fullStack();
        assertEquals("MISS", handler.handle(request("/api/protected", "GET", "valid-token-123", "1.1.1.1")).getHeader("X-Cache"));
        assertEquals("HIT", handler.handle(request("/api/protected", "GET", "valid-token-123", "1.1.1.1")).getHeader("X-Cache"));
        assertEquals("MISS", handler.handle(request("/api/users", "GET", null, "4.4.4.4")).getHeader("X-Cache"));
        assertEquals("HIT", handler.handle(request("/api/users", "GET", null, "4.4.4.4")).getHeader("X-Cache"));
    }

    @Test
    @DisplayName("Caching middleware alone separates credentials")
    void testCachingAloneSeparatesCredentials() {
        RequestHandler handler = new CachingMiddleware(new ApplicationHandler());
        assertEquals("MISS", handler.handle(request("/api/users", "GET", "valid-token-123", null)).getHeader("X-Cache"));
        assertEquals("MISS", handler.handle(get("/api/users")).getHeader("X-Cache"));
        assertEquals("HIT", handler.handle(request("/api/users", "GET", "valid-token-123", null)).getHeader("X-Cache"));
        assertEquals("HIT", handler.handle(get("/api/users")).getHeader("X-Cache"));
    }

    @Test
    @DisplayName("Cache key uses the path and the whole credential without ambiguity")
    void testCacheKeyShape() {
        int[] calls = {0};
        RequestHandler echo = req -> {
            calls[0]++;
            HttpResponse r = new HttpResponse();
            r.setBody("n=" + calls[0]);
            return r;
        };
        RequestHandler handler = new CachingMiddleware(echo);
        handler.handle(request("/a", "GET", "same", null));
        assertEquals("MISS", handler.handle(request("/b", "GET", "same", null)).getHeader("X-Cache"));
        handler.handle(request("/a", "GET", "aaaaaaaaaaaa1", null));
        assertEquals("MISS", handler.handle(request("/a", "GET", "aaaaaaaaaaaa2", null)).getHeader("X-Cache"));
        handler.handle(request("/a", "GET", "aaaaa1aaaaaaaa", null));
        assertEquals("MISS", handler.handle(request("/a", "GET", "aaaaa2aaaaaaaa", null)).getHeader("X-Cache"));
        handler.handle(request("/a", "GET", "1zzzzzzzzzzzzz", null));
        assertEquals("MISS", handler.handle(request("/a", "GET", "2zzzzzzzzzzzzz", null)).getHeader("X-Cache"));
        HttpRequest two = new HttpRequest("GET", "/pBearer");
        two.setHeader("Authorization", " q");
        handler.handle(request("/p", "GET", "q", null));
        assertEquals("MISS", handler.handle(two).getHeader("X-Cache"));
    }

    @Test
    @DisplayName("Cache key keeps the first characters of the header and the case of the path")
    void testCacheKeyFirstCharsAndCase() {
        int[] calls = {0};
        RequestHandler echo = req -> {
            calls[0]++;
            HttpResponse r = new HttpResponse();
            r.setBody("n=" + calls[0]);
            return r;
        };
        RequestHandler handler = new CachingMiddleware(echo);
        HttpRequest one = new HttpRequest("GET", "/a");
        one.setHeader("Authorization", "Aaaaaaa token");
        handler.handle(one);
        // Differs only in the first character, only in the seventh, only by outer whitespace.
        for (String other : new String[] {"Baaaaaa token", "Aaaaaab token", " Aaaaaaa token", "Aaaaaaa token "}) {
            HttpRequest two = new HttpRequest("GET", "/a");
            two.setHeader("Authorization", other);
            assertEquals("MISS", handler.handle(two).getHeader("X-Cache"), other);
        }
        handler.handle(new HttpRequest("GET", "/Path"));
        assertEquals("MISS", handler.handle(new HttpRequest("GET", "/path")).getHeader("X-Cache"));
        handler.handle(new HttpRequest("GET", "/q"));
        assertEquals("MISS", handler.handle(new HttpRequest("GET", "x/q")).getHeader("X-Cache"));
        assertEquals("MISS", handler.handle(new HttpRequest("GET", "/q/")).getHeader("X-Cache"));
        assertEquals("MISS", handler.handle(new HttpRequest("GET", "|q")).getHeader("X-Cache"));
        assertEquals("HIT", handler.handle(new HttpRequest("GET", "/Path")).getHeader("X-Cache"));
    }

    @Test
    @DisplayName("A bare token header does not share the entry of the Bearer header")
    void testBareTokenDoesNotShareBearerEntry() {
        RequestHandler handler = fullStack();
        HttpResponse first = handler.handle(request("/api/protected", "GET", "valid-token-123", "1.1.1.1"));
        HttpRequest bare = new HttpRequest("GET", "/api/protected");
        bare.setHeader("Authorization", "valid-token-123");
        bare.setHeader("X-Client-IP", "2.2.2.2");
        HttpResponse second = handler.handle(bare);
        assertEquals(200, first.getStatusCode());
        assertEquals(401, second.getStatusCode());
        assertEquals("MISS", second.getHeader("X-Cache"));
    }

    @Test
    @DisplayName("Cache key keeps the query string and the whole long path")
    void testCacheKeyQueryAndLongPath() {
        RequestHandler echo = req -> new HttpResponse();
        RequestHandler handler = new CachingMiddleware(echo);
        handler.handle(new HttpRequest("GET", "/search?q=1"));
        assertEquals("MISS", handler.handle(new HttpRequest("GET", "/search?q=2")).getHeader("X-Cache"));
        assertEquals("MISS", handler.handle(new HttpRequest("GET", "/search")).getHeader("X-Cache"));
        assertEquals("HIT", handler.handle(new HttpRequest("GET", "/search?q=1")).getHeader("X-Cache"));
        handler.handle(new HttpRequest("GET", "/api/users/1001"));
        assertEquals("MISS", handler.handle(new HttpRequest("GET", "/api/users/1002")).getHeader("X-Cache"));
        assertEquals("HIT", handler.handle(new HttpRequest("GET", "/api/users/1001")).getHeader("X-Cache"));
        String longPath = "/" + "segment/".repeat(12);
        handler.handle(new HttpRequest("GET", longPath + "a"));
        assertEquals("MISS", handler.handle(new HttpRequest("GET", longPath + "b")).getHeader("X-Cache"));
    }
}
