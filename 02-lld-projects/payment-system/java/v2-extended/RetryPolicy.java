/**
 * RetryPolicy for payment-system (v2-extended).
 */
public class RetryPolicy {
    private final int maxRetries;
    private final long baseDelayMs;
    private final double multiplier;

    public RetryPolicy() {
        this(2, 100L, 2.0);
    }

    public RetryPolicy(int maxRetries, long baseDelayMs, double multiplier) {
        if (maxRetries < 0) {
            throw new IllegalArgumentException("maxRetries must be non-negative");
        }
        if (baseDelayMs < 0) {
            throw new IllegalArgumentException("baseDelayMs must be non-negative");
        }
        if (multiplier < 1.0) {
            throw new IllegalArgumentException("multiplier must be >= 1.0");
        }
        this.maxRetries = maxRetries;
        this.baseDelayMs = baseDelayMs;
        this.multiplier = multiplier;
    }

    public boolean shouldRetry(int attempt, boolean transientError) {
        return transientError && attempt <= maxRetries;
    }

    public long nextDelayMs(int attempt) {
        if (attempt <= 0) {
            return 0L;
        }
        return (long) (baseDelayMs * Math.pow(multiplier, attempt - 1));
    }

    public String describe() {
        return "RetryPolicy:maxRetries=" + maxRetries + ",baseDelayMs=" + baseDelayMs;
    }
}
