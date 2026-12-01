import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.LongSupplier;

/**
 * Middleware filter that logs incoming requests during pre-processing and
 * outgoing response status and elapsed latency during post-processing.
 *
 * <p>Uses an injectable millisecond clock so latency measurements are
 * deterministic in tests. Entries are retained in a thread-safe list for
 * inspection by callers and tests.
 *
 * <p>Thread Safety: Backed by {@link CopyOnWriteArrayList}.
 * Time Complexity: O(1) for pre/post work; O(L) copy cost on writes where L is
 * total logged entries (acceptable for v1-basic bounded simulation).
 * Space Complexity: O(L) for retained log entries.
 */
public class LoggingFilter implements Filter {

    private final LongSupplier clock;
    private final CopyOnWriteArrayList<String> entries;

    public LoggingFilter() {
        this(System::currentTimeMillis);
    }

    public LoggingFilter(LongSupplier clock) {
        if (clock == null) {
            throw new IllegalArgumentException("clock must not be null");
        }
        this.clock = clock;
        this.entries = new CopyOnWriteArrayList<>();
    }

    @Override
    public void doFilter(HttpContext context, FilterChain chain) throws Exception {
        RequestContext request = context.getRequest();
        long startMs = clock.getAsLong();
        entries.add(String.format("REQUEST %s %s", request.getMethod(), request.getPath()));

        try {
            chain.doFilter(context);
            long elapsedMs = Math.max(0L, clock.getAsLong() - startMs);
            entries.add(String.format("RESPONSE %s %s -> %d (%dms)",
                    request.getMethod(), request.getPath(),
                    context.getResponse().getStatusCode(), elapsedMs));
        } catch (Exception e) {
            long elapsedMs = Math.max(0L, clock.getAsLong() - startMs);
            entries.add(String.format("RESPONSE %s %s -> ERROR %s (%dms)",
                    request.getMethod(), request.getPath(),
                    e.getClass().getSimpleName(), elapsedMs));
            throw e;
        }
    }

    public List<String> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    public void clear() {
        entries.clear();
    }
}
