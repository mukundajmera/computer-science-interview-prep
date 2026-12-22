package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class RobotsPolicyTest {

    @Test
    public void testIsAllowedNormalCase() {
        RobotsPolicy policy = new RobotsPolicy();
        policy.addRule("example.com", "/private");
        
        Assertions.assertFalse(policy.isAllowed("http://example.com/private/data"));
        Assertions.assertTrue(policy.isAllowed("http://example.com/public/data"));
    }

    @Test
    public void testIsAllowedEmptyAndBoundaryCases() {
        RobotsPolicy policy = new RobotsPolicy();
        
        // Test empty URL string (should return true as per catch block in isAllowed)
        Assertions.assertTrue(policy.isAllowed(""));
        
        // Test host with no rules
        Assertions.assertTrue(policy.isAllowed("http://unknown.com/"));
        
        // Test root path rule
        policy.addRule("site.com", "/");
        Assertions.assertFalse(policy.isAllowed("http://site.com/anything"));
    }

    @Test
    public void testCaseInsensitivity() {
        RobotsPolicy policy = new RobotsPolicy();
        // Add rule with mixed case
        policy.addRule("EXAMPLE.COM", "/secret");
        
        // Check against lowercase and mixed case URLs
        Assertions.assertFalse(policy.isAllowed("http://example.com/secret/page"));
        Assertions.assertFalse(policy.isAllowed("http://EXAMPLE.com/secret/page"));
        Assertions.assertTrue(policy.isAllowed("http://example.com/public"));
    }
}
