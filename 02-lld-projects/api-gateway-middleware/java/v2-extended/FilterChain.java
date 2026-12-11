import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Stateful per-request Chain of Responsibility engine that executes an ordered
 * sequence of {@link Filter} instances before invoking the terminal
 * {@link BackendHandler}.
 *
 * <p>Because each filter calls {@link #doFilter(HttpContext)} recursively on
 * the same chain instance, pre-processing runs in forward order (0 to F-1) and
 * post-processing runs in reverse order (F-1 down to 0) as the call stack
 * unwinds. A fresh {@code FilterChain} is created per request so the cursor
 * index is never shared across threads.
 *
 * <p>Time Complexity: O(F) dispatch overhead for F filters (excluding filter
 * and handler work).
 * Space Complexity: O(F) call-stack frames and snapshot list.
 */
public class FilterChain {

    private final List<Filter> filters;
    private final BackendHandler target;
    private int index;

    public FilterChain(List<Filter> filters, BackendHandler target) {
        if (target == null) {
            throw new IllegalArgumentException("BackendHandler target must not be null");
        }
        this.filters = filters != null
                ? Collections.unmodifiableList(new ArrayList<>(filters))
                : Collections.emptyList();
        this.target = target;
        this.index = 0;
    }

    /**
     * Advances execution to the next filter in the pipeline, or to the target
     * {@link BackendHandler} once all filters have run their pre-processing.
     *
     * @param context the per-request {@link HttpContext}
     * @throws Exception if any downstream filter or the backend handler throws
     */
    public void doFilter(HttpContext context) throws Exception {
        if (context == null) {
            throw new IllegalArgumentException("HttpContext must not be null");
        }
        if (index < filters.size()) {
            Filter current = filters.get(index++);
            current.doFilter(context, this);
        } else {
            target.execute(context);
        }
    }
}
