import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Maps a URL path prefix to route-specific middleware filters and a target
 * {@link BackendHandler}.
 *
 * <p>Prefix matching enforces path-segment boundaries so {@code /api/user}
 * does not match {@code /api/users}, while {@code /api/users/42} matches
 * {@code /api/users}.
 *
 * <p>Time Complexity: O(P) for prefix matching where P is the prefix length.
 * Space Complexity: O(F) where F is the number of route-specific filters.
 */
public class Route {

    private final String pathPrefix;
    private final List<Filter> filters;
    private final BackendHandler handler;

    public Route(String pathPrefix, BackendHandler handler) {
        this(pathPrefix, Collections.emptyList(), handler);
    }

    public Route(String pathPrefix, List<Filter> filters, BackendHandler handler) {
        if (pathPrefix == null || pathPrefix.trim().isEmpty()) {
            throw new IllegalArgumentException("pathPrefix must not be null or blank");
        }
        if (handler == null) {
            throw new IllegalArgumentException("BackendHandler must not be null");
        }
        this.pathPrefix = pathPrefix;
        this.filters = filters != null
                ? Collections.unmodifiableList(new ArrayList<>(filters))
                : Collections.emptyList();
        this.handler = handler;
    }

    public String getPathPrefix() {
        return pathPrefix;
    }

    public List<Filter> getFilters() {
        return filters;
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
