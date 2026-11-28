package v3_optimized;

/**
 * Primary/standby sequencer pair (FOLLOW-UPS.md #3: "What happens if
 * the Sequencer goes down?").
 *
 * The primary hands out numbers from the seed. The standby starts
 * fenced: standbyNext() throws until failover() promotes it.
 * failover(highWater) permanently fences the primary and resumes the
 * standby at highWater + 1, so the combined stream (what the primary
 * emitted up to the crash, then what the promoted standby emits) is
 * gapless and duplicate-free relative to the applied high-water mark.
 * failovers are counted. This models the Raft-leader-election answer
 * the doc asks for, single-process and deterministic.
 */
public class FailoverSequencer {
    /** Thrown when a fenced sequencer side is asked for a number. */
    public static class SequencerFencedException extends RuntimeException {
        public SequencerFencedException(String message) {
            super(message);
        }
    }

    private final Sequencer primary;
    private final Sequencer standby;
    private boolean primaryFenced = false;
    private boolean standbyPromoted = false;
    private long failovers = 0;

    public FailoverSequencer(long seed) {
        this.primary = new Sequencer(seed);
        this.standby = new Sequencer(seed);
    }

    public synchronized long primaryNext() {
        if (primaryFenced) {
            throw new SequencerFencedException("primary is fenced after failover");
        }
        return primary.next();
    }

    public synchronized long standbyNext() {
        if (!standbyPromoted) {
            throw new SequencerFencedException("standby is fenced until promotion");
        }
        return standby.next();
    }

    /** Fence the primary, promote the standby at highWater + 1. */
    public synchronized void failover(long highWater) {
        if (primaryFenced) {
            throw new SequencerFencedException("failover already happened");
        }
        primaryFenced = true;
        standbyPromoted = true;
        standby.advanceTo(highWater);
        failovers++;
    }

    public synchronized long getFailovers() {
        return failovers;
    }
}
