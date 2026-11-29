/**
 * Target endpoint handler invoked at the end of a {@link FilterChain}.
 *
 * <p>Represents a simulated backend service behind the gateway.
 */
@FunctionalInterface
public interface BackendHandler {

    /**
     * Executes business logic for a routed request and populates the response
     * inside {@code context}.
     *
     * @param context the per-request {@link HttpContext}
     * @throws Exception if backend execution fails
     */
    void execute(HttpContext context) throws Exception;
}
