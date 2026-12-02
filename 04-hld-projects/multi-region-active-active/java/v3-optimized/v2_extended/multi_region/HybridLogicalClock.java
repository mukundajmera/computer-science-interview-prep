package v2_extended.multi_region;

/**
 * v2 HLC: same algorithm as v1, plus a bounded forward jump.
 *
 * PITFALLS names physical clock drift as the silent-corruption risk of
 * LWW. update() never lets a remote clock pull local physical time more
 * than maxDriftMs ahead of the local physical clock. Scope: the clamp
 * bounds only the local HLC's forward jump. A far-future remote
 * timestamp can still win last-writer-wins on this or any replica; the
 * clamp stops a skewed peer from dragging the LOCAL clock into the far
 * future, it does not by itself prevent the LWW corruption the pitfall
 * describes.
 */
public class HybridLogicalClock {
    private long physicalTime;
    private int logicalCounter;
    private final long maxDriftMs;
    private int driftClampedCount = 0;

    public HybridLogicalClock(long physicalTime, int logicalCounter) {
        this(physicalTime, logicalCounter, 60_000L);
    }

    public HybridLogicalClock(long physicalTime, int logicalCounter, long maxDriftMs) {
        this.physicalTime = physicalTime;
        this.logicalCounter = logicalCounter;
        this.maxDriftMs = maxDriftMs;
    }

    public synchronized void tick(long currentPhysicalTime) {
        if (currentPhysicalTime > physicalTime) {
            physicalTime = currentPhysicalTime;
            logicalCounter = 0;
        } else {
            logicalCounter++;
        }
    }

    public synchronized void update(HybridLogicalClock other, long currentPhysicalTime) {
        // Clamp a remote clock that is implausibly far ahead of the
        // local physical clock instead of adopting it wholesale.
        long otherPhysical = other.physicalTime;
        long ceiling = currentPhysicalTime + maxDriftMs;
        if (otherPhysical > ceiling) {
            otherPhysical = ceiling;
            driftClampedCount++;
        }

        if (currentPhysicalTime > physicalTime && currentPhysicalTime > otherPhysical) {
            physicalTime = currentPhysicalTime;
            logicalCounter = 0;
        } else if (physicalTime == otherPhysical) {
            logicalCounter = Math.max(logicalCounter, other.logicalCounter) + 1;
        } else if (physicalTime > otherPhysical) {
            logicalCounter++;
        } else {
            physicalTime = otherPhysical;
            logicalCounter = other.logicalCounter + 1;
        }
    }

    public long getPhysicalTime() {
        return physicalTime;
    }

    public int getLogicalCounter() {
        return logicalCounter;
    }

    public int getDriftClampedCount() {
        return driftClampedCount;
    }

    public synchronized HybridLogicalClock cloneClock() {
        return new HybridLogicalClock(this.physicalTime, this.logicalCounter, this.maxDriftMs);
    }

    public int compareTo(HybridLogicalClock other) {
        if (this.physicalTime == other.physicalTime) {
            return Integer.compare(this.logicalCounter, other.logicalCounter);
        }
        return Long.compare(this.physicalTime, other.physicalTime);
    }
}
