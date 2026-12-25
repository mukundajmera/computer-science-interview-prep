/**
 * ExponentialBackoffPolicy for job-scheduler (v2-extended).
 */
public class ExponentialBackoffPolicy implements RetryPolicy {
    private final int maxRetries;
    private final long baseDelayMs;
    private final double multiplier;
    private final long maxDelayMs;

    public ExponentialBackoffPolicy() {
        this(3, 100L, 2.0, 30000L);
    }

    public ExponentialBackoffPolicy(int maxRetries, long baseDelayMs, double multiplier, long maxDelayMs) {
        if (maxRetries < 0) {
            throw new IllegalArgumentException("maxRetries must be non-negative");
        }
        if (baseDelayMs < 0) {
            throw new IllegalArgumentException("baseDelayMs must be non-negative");
        }
        if (multiplier < 1.0) {
            throw new IllegalArgumentException("multiplier must be >= 1.0");
        }
        if (maxDelayMs < baseDelayMs) {
            throw new IllegalArgumentException("maxDelayMs must be >= baseDelayMs");
        }
        this.maxRetries = maxRetries;
        this.baseDelayMs = baseDelayMs;
        this.multiplier = multiplier;
        this.maxDelayMs = maxDelayMs;
    }

    @Override
    public boolean shouldRetry(int attempt) {
        return attempt <= maxRetries;
    }

    @Override
    public long nextDelayMs(int attempt) {
        if (attempt <= 0) {
            return 0L;
        }
        long delay = (long) (baseDelayMs * Math.pow(multiplier, attempt - 1));
        return Math.min(delay, maxDelayMs);
    }

    @Override
    public String describe() {
        return "ExponentialBackoffPolicy:maxRetries=" + maxRetries + ",baseDelayMs=" + baseDelayMs;
    }
}
