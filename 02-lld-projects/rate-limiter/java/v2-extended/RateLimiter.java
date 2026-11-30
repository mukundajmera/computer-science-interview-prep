import java.util.HashMap;
import java.util.Map;

/**
 * Rate Limiter - V2 Extended
 * 
 * Main rate limiter class supporting pluggable RateLimitAlgorithm strategies.
 */
public class RateLimiter {
    private final RateLimitAlgorithm algorithm;
    private final RateLimitConfig config;
    private final Map<String, ClientState> clientStates;

    public RateLimiter(RateLimitConfig config) {
        this(new TokenBucket(config), config);
    }

    public RateLimiter(RateLimitAlgorithm algorithm, RateLimitConfig config) {
        this.algorithm = algorithm;
        this.config = config;
        this.clientStates = new HashMap<>();
    }

    /**
     * Check if a request from the given client should be allowed.
     * 
     * @param clientKey Unique identifier for the client (user ID, IP, API key)
     * @return RateLimitResult indicating if request is allowed
     */
    public RateLimitResult allowRequest(String clientKey) {
        if (clientKey == null || clientKey.isEmpty()) {
            throw new IllegalArgumentException("Client key cannot be null or empty");
        }

        ClientState state = getOrCreateState(clientKey);
        return algorithm.tryAcquire(state, config);
    }

    /**
     * Get remaining requests for a client without consuming quota.
     */
    public int getRemainingRequests(String clientKey) {
        ClientState state = clientStates.get(clientKey);
        if (state == null) {
            return config.getMaxRequests();
        }
        return algorithm.getRemainingRequests(state, config);
    }

    /**
     * Reset rate limit state for a client.
     */
    public void resetClient(String clientKey) {
        clientStates.remove(clientKey);
    }

    /**
     * Get or create state for a client.
     */
    private ClientState getOrCreateState(String clientKey) {
        return clientStates.computeIfAbsent(clientKey, k -> algorithm.createInitialState());
    }

    /**
     * Get the number of tracked clients.
     */
    public int getClientCount() {
        return clientStates.size();
    }
}
