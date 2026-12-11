import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Merges a route's global filters and its own route filters into the single
 * ordered list the {@link FilterChain} executes.
 *
 * <p>The merge is a stable sort with two explicit tie-breakers, applied in this
 * order:
 * <ol>
 *   <li>Lower {@link OrderedFilter#getOrder() order} first.</li>
 *   <li>At the same order, a global filter runs before a route filter, so a
 *       global cross-cutting filter such as logging or authentication can be
 *       placed ahead of route-specific work without picking a lower number
 *       than every route.</li>
 *   <li>At the same order and the same origin, the registration order is kept,
 *       so two filters registered in a known sequence always run in that
 *       sequence.</li>
 * </ol>
 *
 * <p>The candidate list is built route-filters-first, so rule 2 is decided by
 * the comparator rather than by the order the entries were appended: dropping
 * the origin tie-breaker visibly reorders a tied global and route filter.
 *
 * <p>Thread Safety: Stateless; the returned list is a fresh unmodifiable copy.
 * Time Complexity: O((G + R) log(G + R)) for G global and R route filters.
 * Space Complexity: O(G + R).
 */
public final class FilterPipeline {

    private FilterPipeline() {
    }

    /**
     * Merges the global and route filters into one ordered list.
     *
     * @param globalFilters global filters snapshotted when the route is
     *                      registered; may be null
     * @param routeFilters  filters declared by the route itself; may be null
     * @return an unmodifiable list of plain {@link Filter} instances in
     *         execution order
     */
    public static List<Filter> merge(List<OrderedFilter> globalFilters, List<OrderedFilter> routeFilters) {
        List<Entry> entries = new ArrayList<>();
        int index = 0;
        // Route entries are added first on purpose: the origin tie-breaker, not
        // the insertion order, is what puts a global filter ahead of a route
        // filter that share an order, so a test that drops that tie-breaker
        // fails instead of quietly passing on list order.
        if (routeFilters != null) {
            for (OrderedFilter ordered : routeFilters) {
                entries.add(new Entry(ordered, 1, index++));
            }
        }
        if (globalFilters != null) {
            for (OrderedFilter ordered : globalFilters) {
                entries.add(new Entry(ordered, 0, index++));
            }
        }

        entries.sort(Comparator
                .comparingInt((Entry entry) -> entry.ordered.getOrder())
                .thenComparingInt(entry -> entry.origin)
                .thenComparingInt(entry -> entry.index));

        List<Filter> pipeline = new ArrayList<>(entries.size());
        for (Entry entry : entries) {
            pipeline.add(entry.ordered.getFilter());
        }
        return Collections.unmodifiableList(pipeline);
    }

    private static final class Entry {
        private final OrderedFilter ordered;
        private final int origin;
        private final int index;

        private Entry(OrderedFilter ordered, int origin, int index) {
            this.ordered = ordered;
            this.origin = origin;
            this.index = index;
        }
    }
}
