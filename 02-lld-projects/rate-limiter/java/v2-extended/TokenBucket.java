/**
 * Rate Limiter - V2 Extended
 * 
 * Token Bucket algorithm - core implementation.
 * Tokens are added at a constant rate and consumed by requests.
 */

/**
 * State for a single client's token bucket.
 */
class TokenBucketState implements ClientState {
    private double tokens;
    private long lastRefillTimeMs;
    private final long createdAt;

    public TokenBucketState(double initialTokens) {
        long now = System.currentTimeMillis();
        this.tokens = initialTokens;
        this.lastRefillTimeMs = now;
        this.createdAt = now;
    }

    public double getTokens() {
        return tokens;
    }

    public void setTokens(double tokens) {
        this.tokens = tokens;
    }

    public long getLastRefillTimeMs() {
        return lastRefillTimeMs;
    }

    public void setLastRefillTimeMs(long lastRefillTimeMs) {
        this.lastRefillTimeMs = lastRefillTimeMs;
    }

    @Override
    public long getCreatedAt() {
        return createdAt;
    }

    @Override
    public int getMemoryUsage() {
        return 48;
    }
}

/**
 * Token Bucket rate limiting algorithm.
 * 
 * Properties:
 * - Allows burst up to bucket capacity
 * - Smooth rate limiting over time
 * - O(1) time and space per operation
 */
public class TokenBucket implements RateLimitAlgorithm {
    private final RateLimitConfig defaultConfig;

    public TokenBucket() {
        this.defaultConfig = null;
    }

    public TokenBucket(RateLimitConfig config) {
        this.defaultConfig = config;
    }

    @Override
    public String getAlgorithmName() {
        return "TokenBucket";
    }

    /**
     * Create initial state for a new client.
     */
    @Override
    public TokenBucketState createInitialState() {
        double initial = defaultConfig != null ? defaultConfig.getBucketCapacity() : -1.0;
        return new TokenBucketState(initial);
    }

    /**
     * Refill tokens based on elapsed time.
     */
    private void refillTokens(TokenBucketState state, RateLimitConfig config, long currentTimeMs) {
        if (state.getTokens() < 0) {
            state.setTokens(config.getBucketCapacity());
            state.setLastRefillTimeMs(currentTimeMs);
            return;
        }
        long elapsedMs = currentTimeMs - state.getLastRefillTimeMs();
        
        if (elapsedMs > 0) {
            double tokensToAdd = elapsedMs * config.getRefillRatePerMs();
            double newTokens = Math.min(
                config.getBucketCapacity(),
                state.getTokens() + tokensToAdd
            );
            state.setTokens(newTokens);
            state.setLastRefillTimeMs(currentTimeMs);
        }
    }

    /**
     * Try to acquire a token for a request using the default config.
     */
    public RateLimitResult tryAcquire(TokenBucketState state) {
        return tryAcquire(state, defaultConfig);
    }

    @Override
    public RateLimitResult tryAcquire(ClientState state, RateLimitConfig config) {
        TokenBucketState bucketState = (TokenBucketState) state;
        long currentTimeMs = System.currentTimeMillis();
        
        // Refill tokens based on elapsed time
        refillTokens(bucketState, config, currentTimeMs);
        
        if (bucketState.getTokens() >= 1.0) {
            // Consume a token
            bucketState.setTokens(bucketState.getTokens() - 1.0);
            
            return RateLimitResult.builder()
                .allowed(true)
                .remainingRequests((int) bucketState.getTokens())
                .resetTimeMs(calculateResetTime(config, currentTimeMs))
                .retryAfterMs(0)
                .algorithmUsed(getAlgorithmName())
                .build();
        } else {
            // No tokens available
            long waitTimeMs = (long) ((1.0 - bucketState.getTokens()) / config.getRefillRatePerMs());
            
            return RateLimitResult.builder()
                .allowed(false)
                .remainingRequests(0)
                .resetTimeMs(currentTimeMs + waitTimeMs)
                .retryAfterMs(waitTimeMs)
                .algorithmUsed(getAlgorithmName())
                .build();
        }
    }

    /**
     * Get remaining tokens without consuming.
     */
    public int getRemainingTokens(TokenBucketState state) {
        return getRemainingRequests(state, defaultConfig);
    }

    @Override
    public int getRemainingRequests(ClientState state, RateLimitConfig config) {
        TokenBucketState bucketState = (TokenBucketState) state;
        long currentTimeMs = System.currentTimeMillis();
        refillTokens(bucketState, config, currentTimeMs);
        return (int) bucketState.getTokens();
    }

    private long calculateResetTime(RateLimitConfig config, long currentTimeMs) {
        // Reset when bucket would be full
        return currentTimeMs + (long) (config.getBucketCapacity() / config.getRefillRatePerMs());
    }
}
