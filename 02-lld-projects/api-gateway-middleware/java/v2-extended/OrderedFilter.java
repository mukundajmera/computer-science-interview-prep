/**
 * A {@link Filter} paired with the integer order that decides when it runs in a
 * merged route pipeline.
 *
 * <p>Order is an explicit registration decision, not an insertion accident: the
 * gateway sorts every global and route filter together by {@code order} when a
 * route is registered. Lower numbers run earlier (they are closer to the
 * client); higher numbers run later (closer to the backend).
 *
 * <p>Thread Safety: Immutable; safe to share across threads.
 * Time Complexity: O(1) for every accessor.
 * Space Complexity: O(1).
 */
public final class OrderedFilter {

    private final String name;
    private final int order;
    private final Filter filter;

    public OrderedFilter(String name, int order, Filter filter) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Filter name must not be null or blank");
        }
        if (filter == null) {
            throw new IllegalArgumentException("Filter must not be null");
        }
        this.name = name.trim();
        this.order = order;
        this.filter = filter;
    }

    public OrderedFilter(int order, Filter filter) {
        this("filter@" + order, order, filter);
    }

    public String getName() {
        return name;
    }

    public int getOrder() {
        return order;
    }

    public Filter getFilter() {
        return filter;
    }

    @Override
    public String toString() {
        return name + "(" + order + ")";
    }
}
