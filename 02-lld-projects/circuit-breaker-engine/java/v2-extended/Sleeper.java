import java.util.List;

/**
 * Abstraction over the pause between retry attempts.
 *
 * <p>Backoff is only useful if something actually waits, but a test that waits
 * is a slow test. Injecting the sleep keeps the delay policy real and the suite
 * fast: production passes {@link #thread()}, tests pass {@link #recording} and
 * assert on the delays that would have been taken.
 */
@FunctionalInterface
public interface Sleeper {

    /**
     * Pauses for {@code millis} milliseconds.
     *
     * @param millis non-negative delay
     * @throws InterruptedException if the thread is interrupted while waiting
     */
    void sleep(long millis) throws InterruptedException;

    /** @return a sleeper that really waits on the calling thread */
    static Sleeper thread() {
        return Thread::sleep;
    }

    /** @return a sleeper that returns at once and records nothing */
    static Sleeper none() {
        return millis -> {
        };
    }

    /**
     * Returns a sleeper that records each requested delay in {@code sink} and
     * returns immediately.
     *
     * @param sink list that receives the delays, in order
     * @return a recording sleeper
     */
    static Sleeper recording(final List<Long> sink) {
        if (sink == null) {
            throw new IllegalArgumentException("sink must not be null");
        }
        return sink::add;
    }
}
