import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Response-cache filter: serves a stored response without running the rest of
 * the chain, and stores the response of the requests that do reach the backend.
 *
 * <p>Placement matters. Registered late in the route pipeline, next to the
 * backend, it saves backend work and leaves authentication, rate limiting and
 * the circuit breaker running on every request. Registered first, it would serve
 * a cached body to an unauthenticated caller. The class javadoc says so because
 * the pipeline cannot tell you which you meant.
 *
 * <p>What is cached: only the configured methods (GET by default) and only a
 * 200 response. A cached entry is keyed by method, path and the configured
 * Vary-style headers, so a response negotiated on a header is not reused for a
 * client that asked for something else. On a hit the filter writes the snapshot
 * into the live response and returns without calling
 * {@code chain.doFilter(context)}, which is what short-circuits the backend.
 *
 * <p>Thread Safety: Stateless apart from the cache, which serializes its own
 * reads and writes; one filter instance can serve many routes.
 * Time Complexity: O(V) per request to build the key for V vary headers, plus
 * the cache's O(1) average lookup.
 * Space Complexity: O(V) per request, plus the cache's own bound.
 */
public class CachingFilter implements Filter {

    private final ResponseCache cache;
    private final List<String> varyHeaders;
    private final Set<String> cacheableMethods;
    private final String hitHeader;

    public CachingFilter(ResponseCache cache) {
        this(cache, Collections.<String>emptyList(), Collections.singleton("GET"), "X-Cache");
    }

    public CachingFilter(ResponseCache cache, List<String> varyHeaders,
                         Set<String> cacheableMethods, String hitHeader) {
        if (cache == null) {
            throw new IllegalArgumentException("cache must not be null");
        }
        this.cache = cache;
        this.varyHeaders = varyHeaders != null
                ? Collections.unmodifiableList(new ArrayList<>(varyHeaders))
                : Collections.<String>emptyList();
        Set<String> methods = new HashSet<>();
        if (cacheableMethods != null) {
            for (String method : cacheableMethods) {
                if (method != null && !method.trim().isEmpty()) {
                    methods.add(method.trim().toUpperCase(Locale.ROOT));
                }
            }
        }
        if (methods.isEmpty()) {
            throw new IllegalArgumentException("cacheableMethods must not be empty");
        }
        this.cacheableMethods = Collections.unmodifiableSet(methods);
        this.hitHeader = hitHeader;
    }

    @Override
    public void doFilter(HttpContext context, FilterChain chain) throws Exception {
        RequestContext request = context.getRequest();
        if (!cacheableMethods.contains(request.getMethod())) {
            chain.doFilter(context);
            return;
        }

        CacheKey key = CacheKey.of(request.getMethod(), request.getPath(),
                varyHeaders, request.getHeaders());
        CachedResponse cached = cache.get(key);
        if (cached != null) {
            cached.copyInto(context.getResponse());
            markCacheHit(context, true);
            return;
        }

        chain.doFilter(context);
        ResponseContext response = context.getResponse();
        if (response.getStatusCode() == 200) {
            cache.put(key, response);
        }
        markCacheHit(context, false);
    }

    private void markCacheHit(HttpContext context, boolean hit) {
        context.setAttribute("cache.hit", Boolean.valueOf(hit));
        if (hitHeader != null && !hitHeader.isEmpty()) {
            context.getResponse().setHeader(hitHeader, hit ? "HIT" : "MISS");
        }
    }

    public ResponseCache getCache() {
        return cache;
    }

    public List<String> getVaryHeaders() {
        return varyHeaders;
    }
}
