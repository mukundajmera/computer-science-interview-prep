import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Middleware filter that validates an incoming authentication token header.
 *
 * <p>Short-circuits the {@link FilterChain} with HTTP 401 Unauthorized when the
 * token is missing or unrecognized, preventing downstream filters and the
 * backend handler from executing.
 *
 * <p>Thread Safety: Immutable after construction; safe to share across threads.
 * Time Complexity: O(1) average per request via {@link HashSet} lookup.
 * Space Complexity: O(T) where T is the number of valid tokens.
 */
public class AuthenticationFilter implements Filter {

    public static final String DEFAULT_HEADER = "Authorization";

    private final Set<String> validTokens;
    private final String headerName;

    public AuthenticationFilter(Set<String> validTokens) {
        this(validTokens, DEFAULT_HEADER);
    }

    public AuthenticationFilter(Set<String> validTokens, String headerName) {
        if (validTokens == null) {
            throw new IllegalArgumentException("validTokens must not be null");
        }
        if (headerName == null || headerName.trim().isEmpty()) {
            throw new IllegalArgumentException("headerName must not be null or blank");
        }
        this.validTokens = Collections.unmodifiableSet(new HashSet<>(validTokens));
        this.headerName = headerName;
    }

    @Override
    public void doFilter(HttpContext context, FilterChain chain) throws Exception {
        String token = context.getRequest().getHeader(headerName);
        if (token == null || !validTokens.contains(token)) {
            ResponseContext response = context.getResponse();
            response.setStatusCode(401);
            response.setHeader("Content-Type", "application/json");
            response.setBody("{\"error\":\"Unauthorized\",\"status\":401}");
            return;
        }
        chain.doFilter(context);
    }
}
