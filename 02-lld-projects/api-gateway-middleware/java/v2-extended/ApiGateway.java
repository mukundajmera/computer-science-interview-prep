import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * API gateway whose filter pipeline is ordered by explicit integers instead of
 * by the order filters happened to be registered in.
 *
 * <p>Global filters are registered once with an order, and each route declares
 * its own ordered filters. When a route is registered the gateway snapshots the
 * global list, merges it with the route's filters through
 * {@link FilterPipeline#merge(List, List)}, and stores the frozen pipeline on
 * the {@link Route}. Requests then execute that stored pipeline, so the chain a
 * route runs never changes underneath it.
 *
 * <p>Thread Safety: Global filters and routes live in
 * {@link CopyOnWriteArrayList} instances and each request builds its own
 * {@link HttpContext} and {@link FilterChain}, so concurrent requests are safe.
 *
 * <p>Time Complexity: O(G log G) per registration for G global filters, and
 * O(R * P + F) per request for R routes of max prefix length P and F filters in
 * the matched route's pipeline (excluding filter and backend work).
 * Space Complexity: O(R * F) to store one merged pipeline per route.
 */
public class ApiGateway {

    private final CopyOnWriteArrayList<OrderedFilter> globalFilters = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<Route> routes = new CopyOnWriteArrayList<>();

    /** Registers a global filter at the given order. */
    public void addGlobalFilter(String name, int order, Filter filter) {
        globalFilters.add(new OrderedFilter(name, order, filter));
    }

    /** Registers a global filter at the given order, with a generated name. */
    public void addGlobalFilter(int order, Filter filter) {
        addGlobalFilter("global@" + order, order, filter);
    }

    /** Registers a global filter that runs first at its order (order 0). */
    public void addGlobalFilter(Filter filter) {
        addGlobalFilter(0, filter);
    }

    /**
     * Registers a route with no filters of its own. The route still receives a
     * snapshot of the current global filters.
     */
    public Route addRoute(String pathPrefix, BackendHandler handler) {
        return addRoute(pathPrefix, Collections.emptyList(), handler);
    }

    /**
     * Registers a route and freezes its merged pipeline immediately.
     *
     * @param pathPrefix    path prefix the route answers for
     * @param routeFilters  ordered filters declared by this route; may be null
     * @param handler       terminal handler
     * @return the registered route, exposing the merged pipeline it will run
     */
    public Route addRoute(String pathPrefix, List<OrderedFilter> routeFilters, BackendHandler handler) {
        List<OrderedFilter> routeCopy = routeFilters != null
                ? Collections.unmodifiableList(new ArrayList<>(routeFilters))
                : Collections.emptyList();
        List<Filter> pipeline = FilterPipeline.merge(globalFilters, routeCopy);
        Route route = new Route(pathPrefix, routeCopy, pipeline, handler);
        routes.add(route);
        return route;
    }

    public List<OrderedFilter> getGlobalFilters() {
        return Collections.unmodifiableList(new ArrayList<>(globalFilters));
    }

    public List<Route> getRoutes() {
        return Collections.unmodifiableList(new ArrayList<>(routes));
    }

    /**
     * Routes and executes an incoming {@link RequestContext} through the matched
     * route's frozen pipeline.
     *
     * @param request the incoming request
     * @return the final {@link ResponseContext} (404 if unmatched, 500 on an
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

        FilterChain chain = new FilterChain(matchedRoute.getPipeline(), matchedRoute.getHandler());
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
