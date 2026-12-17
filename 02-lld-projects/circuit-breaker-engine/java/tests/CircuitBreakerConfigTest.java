import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class CircuitBreakerConfigTest {

    @Test
    public void testValidConfigurationValues() {
        CircuitBreakerConfig config = new CircuitBreakerConfig(5, 1000L, 3);
        
        Assertions.assertEquals(5, config.getFailureThreshold());
        Assertions.assertEquals(1000L, config.getResetTimeoutMs());
        Assertions.assertEquals(3, config.getPermittedCallsInHalfOpen());
    }

    @Test
    public void testBoundaryConfigurationValues() {
        // Testing minimum allowed values (1, 1, 1)
        CircuitBreakerConfig config = new CircuitBreakerConfig(1, 1L, 1);
        
        Assertions.assertEquals(1, config.getFailureThreshold());
        Assertions.assertEquals(1L, config.getResetTimeoutMs());
        Assertions.assertEquals(1, config.getPermittedCallsInHalfOpen());
    }

    @Test
    public void testInvalidConfigurationThrowsException() {
        // Test non-positive failure threshold
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new CircuitBreakerConfig(0, 1000L, 1);
        });

        // Test non-positive reset timeout
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new CircuitBreakerConfig(5, 0L, 1);
        });

        // Test non-positive permitted calls
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new CircuitBreakerConfig(5, 1000L, 0);
        });
    }
}
