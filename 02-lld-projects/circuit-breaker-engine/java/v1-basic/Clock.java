/**
 * Injectable time source for circuit breaker timeout evaluation.
 *
 * <p>Decouples timeout checks from wall-clock time so tests can advance time
 * deterministically without sleeping.
 */
@FunctionalInterface
public interface Clock {

    /**
     * Returns the current timestamp in milliseconds.
     *
     * <p>Time Complexity: O(1)
     * <p>Space Complexity: O(1)
     *
     * @return current time in milliseconds
     */
    long currentTimeMillis();

    /**
     * Returns a clock backed by {@link System#currentTimeMillis()}.
     *
     * @return system wall-clock instance
     */
    static Clock system() {
        return System::currentTimeMillis;
    }
}
