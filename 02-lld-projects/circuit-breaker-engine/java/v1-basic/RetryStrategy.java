import java.util.Objects;
import java.util.concurrent.Callable;

/**
 * Strategy for retrying transient failures before a call is recorded as a
 * failure by the {@link CircuitBreaker}.
 *
 * <p>In v1-basic, retries execute immediately with no sleep so unit tests run
 * deterministically; backoff with jitter is a v2-extended enhancement.
 */
@FunctionalInterface
public interface RetryStrategy {

    /**
     * Executes {@code action} according to this retry policy.
     *
     * <p>Time Complexity: O(attempts) where attempts = 1 + maxRetries
     * <p>Space Complexity: O(1)
     *
     * @param action callable to execute
     * @param <T>    result type
     * @return result of the first successful attempt
     * @throws Exception the last exception thrown when all attempts fail
     */
    <T> T execute(Callable<T> action) throws Exception;

    /**
     * Strategy that runs the action once with zero retries.
     *
     * @return no-retry strategy
     */
    static RetryStrategy none() {
        return fixed(0);
    }

    /**
     * Strategy that retries up to {@code maxRetries} times after the initial
     * attempt (total {@code 1 + maxRetries} attempts).
     *
     * @param maxRetries non-negative retry count
     * @return fixed-count retry strategy
     * @throws IllegalArgumentException if {@code maxRetries < 0}
     */
    static RetryStrategy fixed(int maxRetries) {
        if (maxRetries < 0) {
            throw new IllegalArgumentException("maxRetries must be >= 0");
        }
        return new RetryStrategy() {
            @Override
            public <T> T execute(Callable<T> action) throws Exception {
                Objects.requireNonNull(action, "action must not be null");
                Exception lastException = null;
                for (int attempt = 0; attempt <= maxRetries; attempt++) {
                    try {
                        return action.call();
                    } catch (Exception e) {
                        lastException = e;
                    }
                }
                throw lastException;
            }
        };
    }
}
