package collab.v3;

import java.util.Collections;
import java.util.Map;

/** Per-node operation sequence watermark; dominates when >= in all dimensions. */
public final class StateVector {
    public final Map<String, Integer> vector;  // node_id -> max operation sequence

    public StateVector(Map<String, Integer> vector) {
        this.vector = Collections.unmodifiableMap(vector);
    }

    public boolean dominates(StateVector other) {
        for (Map.Entry<String, Integer> e : other.vector.entrySet()) {
            if (vector.getOrDefault(e.getKey(), 0) < e.getValue()) return false;
        }
        return true;
    }
}
