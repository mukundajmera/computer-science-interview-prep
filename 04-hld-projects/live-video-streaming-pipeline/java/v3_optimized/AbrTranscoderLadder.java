package v3_optimized;

import java.util.List;

/**
 * v2 parity alias: node failover with time-aligned keyframes. Carries no
 * new state, so behavior is identical to the merged v2 class.
 */
public class AbrTranscoderLadder extends v2_extended.AbrTranscoderLadder {
    public AbrTranscoderLadder(List<String> nodes) {
        super(nodes);
    }

    public AbrTranscoderLadder() {
        super();
    }
}
