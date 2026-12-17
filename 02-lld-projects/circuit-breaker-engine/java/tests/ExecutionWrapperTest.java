import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.concurrent.Callable;

public class ExecutionWrapperTest {

    @Test
    void execute_success() throws Exception {
        CircuitBreakerConfig config = new CircuitBreakerConfig(1, 1000);
        CircuitBreaker breaker = new CircuitBreaker(config, () -> 0L);
        ExecutionWrapper wrapper = new ExecutionWrapper(breaker, BackoffPolicy.of(10, 100), Sleeper.none(), 1);
        
        String result = wrapper.execute(() -> "ok");
        
        Assertions.assertEquals("ok", result);
    }

    @Test
    void execute_bulkheadFull() {
        Bulkhead bulkhead = new Bulkhead(1);
        bulkhead.tryAcquire(); // Fill the only slot
        
        CircuitBreakerConfig config = new CircuitBreakerConfig(1, 1000);
        CircuitBreaker breaker = new CircuitBreaker(config, () -> 0L);
        ExecutionWrapper wrapper = new ExecutionWrapper(breaker, BackoffPolicy.of(10, 100), Sleeper.none(), 1, bulkhead);
        
        Assertions.assertThrows(BulkheadFullException.class, () -> wrapper.execute(() -> "fail"));
    }

    @Test
    void execute_circuitBreakerOpen() throws Exception {
        CircuitBreakerConfig config = new CircuitBreakerConfig(1, 1000);
        CircuitBreaker breaker = new CircuitBreaker(config, () -> 0L);
        ExecutionWrapper wrapper = new ExecutionWrapper(breaker, BackoffPolicy.of(10, 100), Sleeper.none(), 2);

        // First call fails, triggering the failure threshold (1) and opening the breaker
        try {
            wrapper.execute(() -> { throw new RuntimeException("boom"); });
        } catch (Exception ignored) {
            // Expected failure
        }

        // Second call should fail immediately because the breaker is now OPEN
        Assertions.assertThrows(CircuitBreakerOpenException.class, () -> wrapper.execute(() -> "should not run"));
    }
}
