import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Map;

public class RateLimitResultTest {

    @Test
    public void testSuccessfulRequestProperties() {
        RateLimitResult result = new RateLimitResult(true, 5, 1000L);
        
        Assertions.assertTrue(result.isAllowed());
        Assertions.assertEquals(5, result.getRemainingRequests());
        Assertions.assertEquals(5, result.getRemainingTokens());
        Assertions.assertEquals(1000L, result.getResetTimeMs());
        Assertions.assertEquals(0L, result.getRetryAfterMs());
        Assertions.assertEquals("TokenBucket", result.getAlgorithmUsed());
    }

    @Test
    public void testRejectedRequestCalculatesRetryAfter() {
        // Using builder to set specific values
        long now = System.currentTimeMillis();
        long resetTime = now + 5000;
        
        RateLimitResult result = RateLimitResult.builder()
                .allowed(false)
                .remainingRequests(0)
                .resetTimeMs(resetTime)
                .retryAfterMs(5000)
                .algorithmUsed("CustomAlgo")
                .build();
        
        Assertions.assertFalse(result.isAllowed());
        Assertions.assertEquals(0, result.getRemainingRequests());
        Assertions.assertEquals(5000L, result.getRetryAfterMs());
        Assertions.assertEquals("CustomAlgo", result.getAlgorithmUsed());
    }

    @Test
    public void testHeadersGeneration() {
        RateLimitResult result = new RateLimitResult(false, 0, 20000L);
        Map<String, String> headers = result.getHeaders();
        
        Assertions.assertEquals("0", headers.get("X-RateLimit-Remaining"));
        Assertions.assertEquals("20", headers.get("X-RateLimit-Reset"));
        // Since allowed is false, Retry-After should be present
        Assertions.assertNotNull(headers.get("Retry-After"));
    }
}
