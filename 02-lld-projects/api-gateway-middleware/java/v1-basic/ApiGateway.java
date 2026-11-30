import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Central API Gateway entry point that matches incoming requests to a
 * {@link Route} by longest path prefix, assembles a per-request
 * {@link FilterChain} from global and route-specific filters, and normalizes
 * uncaught exceptions into structured HTTP 500 responses.
 *
 * <p>Thread Safety: Global filters and routes are stored in
 * {@link CopyOnWriteArrayList} instances, and each request constructs its own
 * {@link HttpContext} and {@link FilterChain}, allowing safe concurrent
 * execution across threads.
 *
 * <p>Time Complexity: O(R * P + F) per request for R routes of max prefix
 * length P and F total filters (excluding filter/backend work).
 * Space Complexity: O(R + F) for gateway configuration plus O(F) per request.
 */
public class ApiGateway {

    private final CopyOnWriteArrayList<Filter> globalFilters = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<Route> routes = new CopyOnWriteArrayList<>();

    public void addFilter(Filter filter) {
        if (filter == null) {
            throw new IllegalArgumentException("Filter must not be null");
        }
        globalFilters.add(filter);
    }

    public void addRoute(Route route) {
        if (route == null) {
            throw new IllegalArgumentException("Route must not be null");
        }
        routes.add(route);
    }

    public void addRoute(String pathPrefix, BackendHandler handler) {
        addRoute(new Route(pathPrefix, handler));
    }

    public void addRoute(String pathPrefix, List<Filter> routeFilters, BackendHandler handler) {
        addRoute(new Route(pathPrefix, routeFilters, handler));
    }

    public List<Filter> getGlobalFilters() {
        return Collections.unmodifiableList(globalFilters);
    }

    public List<Route> getRoutes() {
        return Collections.unmodifiableList(routes);
    }

    /**
     * Routes and executes an incoming {@link RequestContext} through the
     * middleware pipeline.
     *
     * @param request the incoming request
     * @return the final {@link ResponseContext} (404 if unmatched, 500 on
     *         uncaught exception)
     */
    public ResponseContext handle(RequestContext request) {
        if (request == null) {
            throw new IllegalArgumentException("RequestContext must not be null");
        }

        HttpContext context = new HttpContext(request);
        Route matchedRoute = matchRoute(request.getPath());
        if (matchedRoute == null) {
            ResponseContext response = context.getResponse();
            response.setStatusCode(404);
            response.setHeader("Content-Type", "application/json");
            response.setBody(String.format(
                    "{\"error\":\"Not Found\",\"status\":404,\"path\":\"%s\"}",
                    escapeJson(request.getPath())));
            return response;
        }

        List<Filter> pipeline = new ArrayList<>(globalFilters.size() + matchedRoute.getFilters().size());
        pipeline.addAll(globalFilters);
        pipeline.addAll(matchedRoute.getFilters());

        FilterChain chain = new FilterChain(pipeline, matchedRoute.getHandler());
        try {
            chain.doFilter(context);
        } catch (Exception e) {
            ResponseContext response = context.getResponse();
            response.setStatusCode(500);
            response.setHeader("Content-Type", "application/json");
            String message = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            response.setBody(String.format(
                    "{\"error\":\"Internal Server Error\",\"status\":500,\"message\":\"%s\"}",
                    escapeJson(message)));
        }
        return context.getResponse();
    }

    private Route matchRoute(String path) {
        Route bestMatch = null;
        for (Route route : routes) {
            if (route.matches(path)) {
                if (bestMatch == null
                        || route.getPathPrefix().length() > bestMatch.getPathPrefix().length()) {
                    bestMatch = route;
                }
            }
        }
        return bestMatch;
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
