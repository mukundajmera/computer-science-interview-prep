import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class BackoffPolicyTest {

    @Test
    public void testExponentialDelayCalculatesCorrectly() {
        // baseDelayMs=10, maxDelayMs=100, jitterRatio=0.0
        BackoffPolicy policy = BackoffPolicy.of(10, 100);
        
        // retry 1: 10 * 2^(1-1) = 10
        Assertions.assertEquals(10L, policy.delayMillis(1));
        // retry 2: 10 * 2^(2-1) = 20
        Assertions.assertEquals(20L, policy.delayMillis(2));
        // retry 4: 10 * 2^(4-1) = 80
        Assertions.assertEquals(80L, policy.delayMillis(4));
        // retry 5: 10 * 2^(5-1) = 160 -> capped at 100
        Assertions.assertEquals(100L, policy.delayMillis(5));
    }

    @Test
    public void testEdgeCaseInvalidInputsThrowException() {
        // baseDelayMs < 1
        Assertions.assertThrows(IllegalArgumentException.class, () -> 
            new BackoffPolicy(0, 100, 0.1, () -> 0.5));
        
        // maxDelayMs < baseDelayMs
        Assertions.assertThrows(IllegalArgumentException.class, () -> 
            new BackoffPolicy(100, 50, 0.1, () -> 0.5));
            
        // retryNumber < 1
        BackoffPolicy policy = BackoffPolicy.of(10, 100);
        Assertions.assertThrows(IllegalArgumentException.class, () -> 
            policy.exponentialDelay(0));
    }

    @Test
    public void testJitteredDelayWithFixedRandom() {
        // baseDelayMs=100, maxDelayMs=1000, jitterRatio=0.5
        // random returns 0.2
        // exponential = 100 * 2^(1-1) = 100
        // jitter = floor(0.2 * 0.5 * 100) = floor(10) = 10
        // total = 110
        BackoffPolicy policy = new BackoffPolicy(100, 1000, 0.5, () -> 0.2);
        
        Assertions.assertEquals(110L, policy.delayMillis(1));
        Assertions.assertEquals(100L, policy.getBaseDelayMs());
        Assertions.assertEquals(0.5, policy.getJitterRatio());
    }
}
