import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Maps a URL path prefix to a pre-merged filter pipeline and a target
 * {@link BackendHandler}.
 *
 * <p>Unlike v1, the route does not hold a list that the gateway concatenates at
 * request time. The gateway merges the global filters and the route's own
 * filters once, when the route is registered, and the route stores that frozen
 * pipeline. Later global registrations therefore do not change an existing
 * route's behaviour, which makes a route's chain reproducible from the moment
 * it went live.
 *
 * <p>Prefix matching enforces path-segment boundaries so {@code /api/user}
 * does not match {@code /api/users}, while {@code /api/users/42} matches
 * {@code /api/users}.
 *
 * <p>Thread Safety: Immutable after construction; safe to share across threads.
 * Time Complexity: O(P) for prefix matching where P is the prefix length.
 * Space Complexity: O(F) for the merged pipeline of F filters.
 */
public class Route {

    private final String pathPrefix;
    private final List<Filter> pipeline;
    private final List<OrderedFilter> declaredFilters;
    private final BackendHandler handler;

    Route(String pathPrefix, List<OrderedFilter> declaredFilters, List<Filter> mergedPipeline,
          BackendHandler handler) {
        if (pathPrefix == null || pathPrefix.trim().isEmpty()) {
            throw new IllegalArgumentException("pathPrefix must not be null or blank");
        }
        if (handler == null) {
            throw new IllegalArgumentException("BackendHandler must not be null");
        }
        this.pathPrefix = pathPrefix.trim();
        this.declaredFilters = declaredFilters != null
                ? Collections.unmodifiableList(new ArrayList<>(declaredFilters))
                : Collections.emptyList();
        this.pipeline = mergedPipeline != null
                ? Collections.unmodifiableList(new ArrayList<>(mergedPipeline))
                : Collections.emptyList();
        this.handler = handler;
    }

    public String getPathPrefix() {
        return pathPrefix;
    }

    /** @return the merged, ordered pipeline this route executes */
    public List<Filter> getPipeline() {
        return pipeline;
    }

    /** @return only the filters this route declared, in registration order */
    public List<OrderedFilter> getDeclaredFilters() {
        return declaredFilters;
    }

    public BackendHandler getHandler() {
        return handler;
    }

    /**
     * Checks whether {@code path} matches this route's prefix on a path-segment
     * boundary.
     *
     * @param path incoming request path
     * @return {@code true} if the path matches this route
     */
    public boolean matches(String path) {
        if (path == null) {
            return false;
        }
        if (path.equals(pathPrefix)) {
            return true;
        }
        if ("/".equals(pathPrefix)) {
            return path.startsWith("/");
        }
        if (!path.startsWith(pathPrefix)) {
            return false;
        }
        return pathPrefix.endsWith("/") || path.charAt(pathPrefix.length()) == '/';
    }
}
