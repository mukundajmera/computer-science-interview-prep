package v3_optimized;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Consistent point-in-time book state for snapshot+tail recovery
 * (FOLLOW-UPS.md #2): the high-water mark, the seen order ids, and
 * every resting order per symbol (sorted) in price-time order. Resting
 * orders are COPIES without queue links, so mutating a live book never
 * leaks into a snapshot.
 */
public class EngineSnapshot {
    public final long highWater;
    public final Set<String> seenOrderIds;
    public final Map<String, List<Order>> books;

    public EngineSnapshot(long highWater, Set<String> seenOrderIds,
                          Map<String, List<Order>> books) {
        this.highWater = highWater;
        this.seenOrderIds = Collections.unmodifiableSet(seenOrderIds);
        this.books = Collections.unmodifiableMap(new LinkedHashMap<>(books));
    }
}
