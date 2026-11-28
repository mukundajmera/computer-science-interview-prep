package v3_optimized;

import java.util.concurrent.atomic.AtomicLong;

public class Sequencer {
    private final AtomicLong sequence;

    public Sequencer() {
        this(0);
    }

    public Sequencer(long seed) {
        this.sequence = new AtomicLong(seed);
    }

    public long next() {
        return sequence.incrementAndGet();
    }

    // -- v3 additions (standby/snapshot support; next() parity unchanged) --

    /** The last handed-out sequence number (0 before the first). */
    public long current() {
        return sequence.get();
    }

    /**
     * Move the sequence forward (never backward) - used when a standby
     * absorbs a stream or a snapshot restores state.
     */
    public void advanceTo(long value) {
        sequence.accumulateAndGet(value, Math::max);
    }
}
