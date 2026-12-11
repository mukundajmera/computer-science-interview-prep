import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

/**
 * Exponential backoff with capped jitter.
 *
 * <p>For retry number {@code n} (the first retry is 1) the delay is:
 * <pre>
 *   exponential = min(baseDelayMs * 2^(n-1), maxDelayMs)
 *   jitter      = floor(random * jitterRatio * exponential)
 *   delay       = exponential + jitter
 * </pre>
 *
 * <p>So the delay never exceeds {@code maxDelayMs * (1 + jitterRatio)}, and the
 * jitter is proportional to the current delay rather than a fixed window. The
 * point of the jitter is that clients that failed at the same moment do not come
 * back in lockstep: a fixed schedule synchronises retries, and a synchronised
 * retry is a second wave aimed at the service that just fell over.
 *
 * <p>The random source is injectable, so a test pins the exact delays. A
 * {@link DoubleSupplier} that returns the same value every call gives a
 * deterministic run; production passes {@link #jittered} which reads
 * {@link ThreadLocalRandom}.
 *
 * <p>Thread Safety: Immutable; safe to share across threads.
 * Time Complexity: O(1) per delay.
 * Space Complexity: O(1).
 */
public final class BackoffPolicy {

    private final long baseDelayMs;
    private final long maxDelayMs;
    private final double jitterRatio;
    private final DoubleSupplier random;

    public BackoffPolicy(long baseDelayMs, long maxDelayMs, double jitterRatio,
                         DoubleSupplier random) {
        if (baseDelayMs < 1) {
            throw new IllegalArgumentException("baseDelayMs must be >= 1");
        }
        if (maxDelayMs < baseDelayMs) {
            throw new IllegalArgumentException("maxDelayMs must be >= baseDelayMs");
        }
        if (jitterRatio < 0.0d || jitterRatio > 1.0d) {
            throw new IllegalArgumentException("jitterRatio must be between 0 and 1");
        }
        if (random == null) {
            throw new IllegalArgumentException("random must not be null");
        }
        this.baseDelayMs = baseDelayMs;
        this.maxDelayMs = maxDelayMs;
        this.jitterRatio = jitterRatio;
        this.random = random;
    }

    /** A policy with no jitter. */
    public static BackoffPolicy of(long baseDelayMs, long maxDelayMs) {
        return new BackoffPolicy(baseDelayMs, maxDelayMs, 0.0d, () -> 0.0d);
    }

    /** A policy with a jitter band of {@code jitterRatio} and the thread's random source. */
    public static BackoffPolicy jittered(long baseDelayMs, long maxDelayMs, double jitterRatio) {
        return new BackoffPolicy(baseDelayMs, maxDelayMs, jitterRatio,
                () -> ThreadLocalRandom.current().nextDouble());
    }

    /**
     * Returns the delay to take before retry number {@code retryNumber}.
     *
     * @param retryNumber 1 for the first retry, 2 for the second, and so on
     * @return delay in milliseconds, never negative
     */
    public long delayMillis(int retryNumber) {
        long exponential = exponentialDelay(retryNumber);
        long jitter = (long) Math.floor(sampleRandom() * jitterRatio * exponential);
        return exponential + jitter;
    }

    /** The delay before jitter, capped at {@code maxDelayMs}. */
    public long exponentialDelay(int retryNumber) {
        if (retryNumber < 1) {
            throw new IllegalArgumentException("retryNumber must be >= 1");
        }
        int shift = retryNumber - 1;
        if (shift >= 62) {
            return maxDelayMs;
        }
        long raw = baseDelayMs << shift;
        if (raw < 0 || raw > maxDelayMs) {
            return maxDelayMs;
        }
        return raw;
    }

    private double sampleRandom() {
        double value = random.getAsDouble();
        if (value < 0.0d) {
            return 0.0d;
        }
        return Math.min(value, 1.0d);
    }

    public long getBaseDelayMs() {
        return baseDelayMs;
    }

    public long getMaxDelayMs() {
        return maxDelayMs;
    }

    public double getJitterRatio() {
        return jitterRatio;
    }
}
