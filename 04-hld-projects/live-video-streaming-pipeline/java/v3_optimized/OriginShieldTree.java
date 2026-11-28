package v3_optimized;

import java.util.function.Function;

/**
 * v2 parity alias: singleflight collapsing, LRU-bounded tiers and origin
 * metrics. Carries no new state, so behavior is identical to the merged
 * v2 class.
 */
public class OriginShieldTree extends v2_extended.OriginShieldTree {
    public OriginShieldTree() {
        super();
    }

    public OriginShieldTree(int maxTierEntries) {
        super(maxTierEntries);
    }

    public OriginShieldTree(int maxTierEntries, Function<String, String> originLoader) {
        super(maxTierEntries, originLoader);
    }
}
