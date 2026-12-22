package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class PolitenessPolicyTest {

    @Test
    public void testWaitForHostNormalExecution() {
        // Given a policy with a small delay
        PolitenessPolicy policy = new PolitenessPolicy(10);
        
        // When calling waitForHost, it should execute without throwing exceptions
        // for a valid URL.
        Assertions.assertDoesNotThrow(() -> {
            policy.waitForHost("http://example.com/page1");
            policy.waitForHost("http://example.com/page2");
        });
    }

    @Test
    public void testWaitForHostWithInvalidUrl() {
        // Given a policy
        PolitenessPolicy policy = new PolitenessPolicy(100);
        
        // When passing an invalid URL string that cannot be parsed as a URI
        // The implementation catches URISyntaxException and returns silently.
        Assertions.assertDoesNotThrow(() -> {
            policy.waitForHost("http://invalid url with spaces.com");
        });
    }

    @Test
    public void testWaitForHostWithNullHost() {
        // Given a policy
        PolitenessPolicy policy = new PolitenessPolicy(100);
        
        // When passing a URL that results in a null host (e.g., opaque URI)
        // The implementation checks for host == null and returns.
        Assertions.assertDoesNotThrow(() -> {
            policy.waitForHost("mailto:user@example.com");
        });
    }
}
