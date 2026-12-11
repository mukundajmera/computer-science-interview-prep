import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Sliding-window log rate-limiting filter keyed per client.
 *
 * <p>Accepts an injectable millisecond clock ({@link LongSupplier}) so tests
 * can deterministically advance time and verify window recovery without
 * sleeping. Clients are identified by {@code X-Client-Id}, falling back to
 * {@code Authorization}, and finally {@code "anonymous"}.
 *
 * <p>Thread Safety: Uses a {@link ConcurrentHashMap} of per-client timestamp
 * deques synchronized per client, allowing independent clients to proceed
 * concurrently while serializing quota checks for the same client.
 *
 * <p>Time Complexity: O(1) amortized per request (each timestamp is appended
 * once and evicted once).
 * Space Complexity: O(C * maxRequests) where C is the number of active clients.
 */
public class RateLimitingFilter implements Filter {

    private final int maxRequests;
    private final long windowMs;
    private final LongSupplier clock;
    private final ConcurrentHashMap<String, Deque<Long>> requestLogs;

    public RateLimitingFilter(int maxRequests, long windowMs) {
        this(maxRequests, windowMs, System::currentTimeMillis);
    }

    public RateLimitingFilter(int maxRequests, long windowMs, LongSupplier clock) {
        if (maxRequests <= 0) {
            throw new IllegalArgumentException("maxRequests must be positive");
        }
        if (windowMs <= 0) {
            throw new IllegalArgumentException("windowMs must be positive");
        }
        if (clock == null) {
            throw new IllegalArgumentException("clock must not be null");
        }
        this.maxRequests = maxRequests;
        this.windowMs = windowMs;
        this.clock = clock;
        this.requestLogs = new ConcurrentHashMap<>();
    }

    @Override
    public void doFilter(HttpContext context, FilterChain chain) throws Exception {
        String clientKey = resolveClientKey(context.getRequest());
        Deque<Long> timestamps = requestLogs.computeIfAbsent(clientKey, k -> new ArrayDeque<>());

        int remaining;
        synchronized (timestamps) {
            long now = clock.getAsLong();
            long cutoff = now - windowMs;
            while (!timestamps.isEmpty() && timestamps.peekFirst() <= cutoff) {
                timestamps.pollFirst();
            }

            if (timestamps.size() >= maxRequests) {
                ResponseContext response = context.getResponse();
                response.setStatusCode(429);
                response.setHeader("Content-Type", "application/json");
                response.setHeader("X-RateLimit-Remaining", "0");
                response.setBody("{\"error\":\"Too Many Requests\",\"status\":429}");
                return;
            }

            timestamps.addLast(now);
            remaining = maxRequests - timestamps.size();
        }

        context.getResponse().setHeader("X-RateLimit-Remaining", String.valueOf(remaining));
        chain.doFilter(context);
    }

    private String resolveClientKey(RequestContext request) {
        String clientId = request.getHeader("X-Client-Id");
        if (clientId != null && !clientId.trim().isEmpty()) {
            return clientId;
        }
        String auth = request.getHeader(AuthenticationFilter.DEFAULT_HEADER);
        if (auth != null && !auth.trim().isEmpty()) {
            return auth;
        }
        return "anonymous";
    }
}
