import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.concurrent.atomic.AtomicLong;

public class OpenStateTest {

    @Test
    void acquirePermissionReturnsFalseBeforeTimeout() {
        AtomicLong time = new AtomicLong(0);
        Clock clock = time::get;
        CircuitBreakerConfig config = new CircuitBreakerConfig(1, 1000);
        OpenState state = new OpenState(config, clock);
        CircuitBreaker breaker = new CircuitBreaker(config, clock);
        
        // Force breaker into OpenState
        breaker.transitionTo(breaker.getState(), state);
        
        Assertions.assertFalse(state.acquirePermission(breaker));
    }

    @Test
    void acquirePermissionReturnsTrueAfterTimeout() {
        AtomicLong time = new AtomicLong(0);
        Clock clock = time::get;
        CircuitBreakerConfig config = new CircuitBreakerConfig(1, 1000);
        OpenState state = new OpenState(config, clock);
        CircuitBreaker breaker = new CircuitBreaker(config, clock);
        
        // Force breaker into OpenState
        breaker.transitionTo(breaker.getState(), state);
        
        time.set(1001);
        Assertions.assertTrue(state.acquirePermission(breaker));
        Assertions.assertEquals("HALF_OPEN", breaker.getStateName());
    }

    @Test
    void getStateNameReturnsOpen() {
        AtomicLong time = new AtomicLong(0);
        Clock clock = time::get;
        CircuitBreakerConfig config = new CircuitBreakerConfig(1, 1000);
        OpenState state = new OpenState(config, clock);
        
        Assertions.assertEquals("OPEN", state.getStateName());
    }

    @Test
    void onSuccessAndOnErrorAreNoOps() {
        AtomicLong time = new AtomicLong(0);
        Clock clock = time::get;
        CircuitBreakerConfig config = new CircuitBreakerConfig(1, 1000);
        OpenState state = new OpenState(config, clock);
        CircuitBreaker breaker = new CircuitBreaker(config, clock);
        
        breaker.transitionTo(breaker.getState(), state);
        
        state.onSuccess(breaker);
        state.onError(new RuntimeException(), breaker);
        
        Assertions.assertEquals("OPEN", breaker.getStateName());
    }
}
