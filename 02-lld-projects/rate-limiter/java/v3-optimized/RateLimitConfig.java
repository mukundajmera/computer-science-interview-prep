/**
 * Rate Limiter - V3 Optimized
 * 
 * Configuration for rate limiting.
 */
public class RateLimitConfig {
    private final int bucketCapacity;      // Maximum tokens / requests per window
    private final double refillRatePerMs;  // Tokens added per millisecond
    private final long windowSizeMs;       // Window size in milliseconds

    public RateLimitConfig(int bucketCapacity, int refillPerSecond) {
        this(bucketCapacity, refillPerSecond / 1000.0,
                refillPerSecond > 0 ? Math.max(1L, (long) (bucketCapacity * 1000.0 / refillPerSecond)) : 1000L);
    }

    public RateLimitConfig(int maxRequests, double refillRatePerMs, long windowSizeMs) {
        this.bucketCapacity = maxRequests;
        this.refillRatePerMs = refillRatePerMs;
        this.windowSizeMs = windowSizeMs;
    }

    public int getBucketCapacity() {
        return bucketCapacity;
    }

    public int getMaxRequests() {
        return bucketCapacity;
    }

    public double getRefillRatePerMs() {
        return refillRatePerMs;
    }

    public long getWindowSizeMs() {
        return windowSizeMs;
    }

    /**
     * Create a config for X requests per second.
     */
    public static RateLimitConfig perSecond(int requestsPerSecond) {
        return new RateLimitConfig(requestsPerSecond, requestsPerSecond / 1000.0, 1000L);
    }

    /**
     * Create a config for X requests per minute.
     */
    public static RateLimitConfig perMinute(int requestsPerMinute) {
        return new RateLimitConfig(requestsPerMinute, requestsPerMinute / 60000.0, 60000L);
    }
}
