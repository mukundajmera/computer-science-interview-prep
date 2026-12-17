import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class HalfOpenStateTest {

    @Test
    public void testPermitsAreConsumedCorrectly() {
        CircuitBreakerConfig config = new CircuitBreakerConfig(2, 1000, 3);
        Clock clock = () -> 0L;
        HalfOpenState state = new HalfOpenState(config, clock, 0);

        Assertions.assertEquals(3, state.getRemainingPermits());
        Assertions.assertTrue(state.acquirePermission(null));
        Assertions.assertEquals(2, state.getRemainingPermits());
        Assertions.assertTrue(state.acquirePermission(null));
        Assertions.assertEquals(1, state.getRemainingPermits());
    }

    @Test
    public void testRejectionWhenPermitsExhausted() {
        CircuitBreakerConfig config = new CircuitBreakerConfig(2, 1000, 1);
        Clock clock = () -> 0L;
        HalfOpenState state = new HalfOpenState(config, clock, 0);

        Assertions.assertTrue(state.acquirePermission(null));
        Assertions.assertEquals(0, state.getRemainingPermits());
        Assertions.assertFalse(state.acquirePermission(null), "Should reject when permits are 0");
    }

    @Test
    public void testInitialPermitsConsumedBoundary() {
        // Test that if we start with all permits consumed, we get 0 immediately
        CircuitBreakerConfig config = new CircuitBreakerConfig(2, 1000, 5);
        Clock clock = () -> 0L;
        HalfOpenState state = new HalfOpenState(config, clock, 5);

        Assertions.assertEquals(0, state.getRemainingPermits());
        Assertions.assertFalse(state.acquirePermission(null));
    }
}
