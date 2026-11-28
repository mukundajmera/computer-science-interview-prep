import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v3 CRP-style dynamic weights: the live metric layer for just the changed
 * edges. Penalties and closures live here; the base graph's edges keep
 * their free-flow values, so a traffic update is O(k) in the changed edges
 * with no preprocessing redo (LandmarkRouterV3's landmark lower bounds are
 * computed on the static topology and stay admissible because this overlay
 * may only make edges SLOWER or closed, never faster than free flow).
 */
public class TrafficOverlayV3 {

    // Concurrent like v2's RoadGraphV2: live traffic feeds update the
    // overlay while queries read it.
    private final Map<String, Double> penalties = new ConcurrentHashMap<>(); // edgeId -> multiplier >= 1
    private final Set<String> closed = ConcurrentHashMap.newKeySet();

    /** Slows an edge: travel time *= multiplier (1.0 = free flow). */
    public void setPenalty(String edgeId, double multiplier) {
        if (multiplier < 1.0) {
            throw new IllegalArgumentException("penalty multiplier must be >= 1.0 (overlay may only slow traffic)");
        }
        penalties.put(edgeId, multiplier);
    }

    public void setClosed(String edgeId, boolean isClosed) {
        if (isClosed) {
            closed.add(edgeId);
        } else {
            closed.remove(edgeId);
        }
    }

    public void clear() {
        penalties.clear();
        closed.clear();
    }

    /**
     * The edge's LIVE travel time: base time (including any v2-level block
     * or traffic multiplier) penalized or closed by this overlay. Always
     * >= the free-flow time.
     */
    public double travelTimeSeconds(RoadGraphV2.Edge edge) {
        if (closed.contains(edge.id)) {
            return Double.POSITIVE_INFINITY;
        }
        double base = edge.getTravelTimeSeconds();
        if (Double.isInfinite(base)) {
            return base;
        }
        return base * penalties.getOrDefault(edge.id, 1.0);
    }
}
