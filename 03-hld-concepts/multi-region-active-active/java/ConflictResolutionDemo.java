import java.util.HashMap;
import java.util.Map;

/**
 * Runnable demo for THEORY.md's write-conflict strategies.
 *
 * Side by side, with logical timestamps only:
 * - Last-Writer-Wins registers: highest timestamp survives, which silently
 *   drops data when clocks skew or two regions write concurrently.
 * - CRDT counters (G-Counter and PN-Counter): per-region counts merged by
 *   per-region max, so replicas converge regardless of message order or
 *   duplicate deliveries.
 */
public class ConflictResolutionDemo {

    /** Last-Writer-Wins: the write with the highest timestamp wins. */
    public static class LWWRegister {
        public final String region;
        public String value = null;
        public long timestamp = -1;

        public LWWRegister(String region) {
            this.region = region;
        }

        public void write(String value, long timestamp) {
            if (timestamp > this.timestamp) {
                this.value = value;
                this.timestamp = timestamp;
            }
        }

        public void replicateTo(LWWRegister other) {
            other.write(this.value, this.timestamp);
        }
    }

    /**
     * Grow-only counter CRDT: merge is per-region max - commutative,
     * associative and idempotent, so every replica converges.
     */
    public static class GCounter {
        public final String region;
        public final Map<String, Long> counts = new HashMap<>();

        public GCounter(String region) {
            this.region = region;
            counts.put(region, 0L);
        }

        public void increment(long amount) {
            counts.put(region, counts.getOrDefault(region, 0L) + amount);
        }

        public void merge(GCounter other) {
            for (Map.Entry<String, Long> entry : other.counts.entrySet()) {
                counts.merge(entry.getKey(), entry.getValue(), Math::max);
            }
        }

        public long value() {
            long total = 0;
            for (long count : counts.values()) {
                total += count;
            }
            return total;
        }
    }

    /**
     * Positive-negative counter CRDT: a G-Counter for increments minus
     * a G-Counter for decrements.
     */
    public static class PNCounter {
        public final String region;
        private final GCounter increments;
        private final GCounter decrements;

        public PNCounter(String region) {
            this.region = region;
            this.increments = new GCounter(region);
            this.decrements = new GCounter(region);
        }

        public void increment(long amount) {
            increments.increment(amount);
        }

        public void decrement(long amount) {
            decrements.increment(amount);
        }

        public void merge(PNCounter other) {
            increments.merge(other.increments);
            decrements.merge(other.decrements);
        }

        public long value() {
            return increments.value() - decrements.value();
        }
    }

    public static void main(String[] args) {
        // LWW with skewed clocks: region A runs 50 ms ahead (THEORY.md range).
        LWWRegister regionA = new LWWRegister("A");
        LWWRegister regionB = new LWWRegister("B");
        regionB.write("newer-write", 100);   // written later, true time
        regionA.write("stale-write", 140);   // written earlier, skewed clock
        regionA.replicateTo(regionB);
        System.out.println("LWW after skewed-clock conflict: " + regionB.value);

        // CRDT: both regions count independently, then merge in any order.
        GCounter counterA = new GCounter("A");
        GCounter counterB = new GCounter("B");
        counterA.increment(3);
        counterB.increment(4);
        counterA.merge(counterB);
        counterB.merge(counterA);
        counterA.merge(counterB);  // duplicate delivery is harmless
        System.out.println("G-Counter converged: " + counterA.value() + " " + counterB.value());

        PNCounter pn = new PNCounter("A");
        pn.increment(5);
        pn.decrement(2);
        System.out.println("PN-Counter value: " + pn.value());
    }
}
