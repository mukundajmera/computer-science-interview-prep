import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class ClosedStateTest {

    @Test
    public void testAcquirePermissionAndSuccessResetConsecutiveFailures() {
        CircuitBreakerConfig config = new CircuitBreakerConfig(3, 1000L);
        Clock clock = () -> 1000L;
        CircuitBreaker breaker = new CircuitBreaker(config, clock);
        ClosedState closedState = (ClosedState) breaker.getState();

        Assertions.assertEquals("CLOSED", closedState.getStateName());
        Assertions.assertTrue(closedState.acquirePermission(breaker));
        Assertions.assertEquals(0, closedState.getConsecutiveFailureCount());

        closedState.onError(new RuntimeException("failure 1"), breaker);
        Assertions.assertEquals(1, closedState.getConsecutiveFailureCount());

        closedState.onError(new RuntimeException("failure 2"), breaker);
        Assertions.assertEquals(2, closedState.getConsecutiveFailureCount());

        closedState.onSuccess(breaker);
        Assertions.assertEquals(0, closedState.getConsecutiveFailureCount());
        Assertions.assertEquals("CLOSED", breaker.getStateName());
    }

    @Test
    public void testBoundaryThresholdOfOneTransitionsToOpenOnFirstFailure() {
        CircuitBreakerConfig config = new CircuitBreakerConfig(1, 1000L);
        Clock clock = () -> 2000L;
        CircuitBreaker breaker = new CircuitBreaker(config, clock);
        ClosedState closedState = (ClosedState) breaker.getState();

        Assertions.assertEquals(0, closedState.getConsecutiveFailureCount());
        closedState.onError(new RuntimeException("boundary failure"), breaker);

        Assertions.assertEquals(1, closedState.getConsecutiveFailureCount());
        Assertions.assertEquals("OPEN", breaker.getStateName());
        Assertions.assertTrue(breaker.getState() instanceof OpenState);
    }

    @Test
    public void testConsecutiveFailuresReachingThresholdTransitionsToOpen() {
        CircuitBreakerConfig config = new CircuitBreakerConfig(2, 5000L);
        Clock clock = () -> 3000L;
        CircuitBreaker breaker = new CircuitBreaker(config, clock);
        ClosedState closedState = (ClosedState) breaker.getState();

        closedState.onError(new RuntimeException("error 1"), breaker);
        Assertions.assertEquals(1, closedState.getConsecutiveFailureCount());
        Assertions.assertEquals("CLOSED", breaker.getStateName());

        closedState.onError(new RuntimeException("error 2"), breaker);
        Assertions.assertEquals(2, closedState.getConsecutiveFailureCount());
        Assertions.assertEquals("OPEN", breaker.getStateName());
    }

    @Test
    public void testInterleavedSuccessPreventsTransitionToOpen() {
        CircuitBreakerConfig config = new CircuitBreakerConfig(2, 5000L);
        Clock clock = () -> 4000L;
        CircuitBreaker breaker = new CircuitBreaker(config, clock);
        ClosedState closedState = (ClosedState) breaker.getState();

        closedState.onError(new RuntimeException("error 1"), breaker);
        Assertions.assertEquals(1, closedState.getConsecutiveFailureCount());

        closedState.onSuccess(breaker);
        Assertions.assertEquals(0, closedState.getConsecutiveFailureCount());

        closedState.onError(new RuntimeException("error 2"), breaker);
        Assertions.assertEquals(1, closedState.getConsecutiveFailureCount());
        Assertions.assertEquals("CLOSED", breaker.getStateName());
    }
}
