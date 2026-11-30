/**
 * Middleware filter contract in the Chain of Responsibility pipeline.
 *
 * <p>Implementations perform pre-processing before calling
 * {@code chain.doFilter(context)} and post-processing after it returns.
 * Returning without invoking {@code chain.doFilter(context)} short-circuits
 * all remaining filters and the backend handler.
 */
public interface Filter {

    /**
     * Intercepts a request/response pair in the middleware pipeline.
     *
     * @param context the per-request {@link HttpContext}
     * @param chain   the remaining {@link FilterChain}
     * @throws Exception if filter processing fails unexpectedly
     */
    void doFilter(HttpContext context, FilterChain chain) throws Exception;
}
