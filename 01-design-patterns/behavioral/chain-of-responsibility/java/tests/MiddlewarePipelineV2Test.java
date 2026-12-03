import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import chainofresponsibility.v2.MiddlewarePipelineDemo.*;

/**
 * Tests for the v2-variant HTTP middleware pipeline (auth, rate limit, sanitization).
 */
public class MiddlewarePipelineV2Test {

    private Middleware buildPipeline(int maxPerMinute) {
        Middleware pipeline = new AuthMiddleware();
        pipeline.linkWith(new RateLimitMiddleware(maxPerMinute))
                .linkWith(new SanitizationMiddleware());
        return pipeline;
    }

    @Test
    @DisplayName("Valid request passes the full pipeline with 200")
    void testValidRequestPassesFullPipeline() {
        Middleware pipeline = buildPipeline(2);
        HttpResponse res = pipeline.handle(
                new HttpRequest("/api/resource", "Bearer sec_tok", "payload", "10.0.0.1"));
        assertTrue(res.isSuccess());
        assertEquals(200, res.getStatusCode());
    }

    @Test
    @DisplayName("Missing or malformed token short-circuits with 401")
    void testMissingOrMalformedTokenRejected() {
        Middleware pipeline = buildPipeline(2);
        HttpResponse noToken = pipeline.handle(
                new HttpRequest("/api/resource", null, "payload", "10.0.0.2"));
        assertEquals(401, noToken.getStatusCode());
        assertFalse(noToken.isSuccess());

        HttpResponse badScheme = pipeline.handle(
                new HttpRequest("/api/resource", "Basic abc123", "payload", "10.0.0.3"));
        assertEquals(401, badScheme.getStatusCode());
    }

    @Test
    @DisplayName("Body containing a script tag is rejected with 400")
    void testScriptTagBodyRejected() {
        Middleware pipeline = buildPipeline(2);
        HttpResponse res = pipeline.handle(new HttpRequest(
                "/api/resource", "Bearer sec_tok", "<script>hack</script>", "10.0.0.4"));
        assertEquals(400, res.getStatusCode());
        assertFalse(res.isSuccess());
    }

    @Test
    @DisplayName("Rate limiter trips after the per-IP maximum and tracks IPs separately")
    void testRateLimitPerIp() {
        Middleware pipeline = buildPipeline(2);
        HttpRequest req = new HttpRequest("/api/resource", "Bearer sec_tok", "ok", "192.168.1.1");
        assertEquals(200, pipeline.handle(req).getStatusCode());
        assertEquals(200, pipeline.handle(req).getStatusCode());
        // Third request from the same IP exceeds the limit.
        assertEquals(429, pipeline.handle(req).getStatusCode());

        // A different IP has its own counter and is unaffected.
        HttpRequest other = new HttpRequest("/api/resource", "Bearer sec_tok", "ok", "192.168.1.2");
        assertEquals(200, pipeline.handle(other).getStatusCode());
    }
}
