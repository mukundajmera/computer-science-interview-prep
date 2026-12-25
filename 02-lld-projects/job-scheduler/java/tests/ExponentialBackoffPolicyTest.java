import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class ExponentialBackoffPolicyTest {

    @Test
    public void testNextDelayCalculatesExponentially() {
        // baseDelay 100, multiplier 2.0
        // attempt 1: 100 * 2^0 = 100
        // attempt 2: 100 * 2^1 = 200
        // attempt 3: 100 * 2^2 = 400
        ExponentialBackoffPolicy policy = new ExponentialBackoffPolicy(5, 100L, 2.0, 1000L);
        
        Assertions.assertEquals(100L, policy.nextDelayMs(1));
        Assertions.assertEquals(200L, policy.nextDelayMs(2));
        Assertions.assertEquals(400L, policy.nextDelayMs(3));
    }

    @Test
    public void testEdgeCaseZeroAttemptReturnsZero() {
        ExponentialBackoffPolicy policy = new ExponentialBackoffPolicy(3, 100L, 2.0, 30000L);
        
        // Per implementation: if (attempt <= 0) return 0L
        Assertions.assertEquals(0L, policy.nextDelayMs(0));
        Assertions.assertEquals(0L, policy.nextDelayMs(-1));
    }

    @Test
    public void testConstructorRejectsInvalidArguments() {
        // Test negative maxRetries
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new ExponentialBackoffPolicy(-1, 100L, 2.0, 30000L);
        });

        // Test multiplier < 1.0
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new ExponentialBackoffPolicy(3, 100L, 0.9, 30000L);
        });

        // Test maxDelayMs < baseDelayMs
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new ExponentialBackoffPolicy(3, 500L, 2.0, 100L);
        });
    }
}
