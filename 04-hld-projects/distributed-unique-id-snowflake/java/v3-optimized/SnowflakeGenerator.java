package v3_optimized;

/**
 * v3-optimized Snowflake ID generator.
 *
 * Everything v2 does (configurable backwards-clock policy, dynamic
 * worker-ID leasing, timestamp-overflow guard) is preserved. The v3
 * changes are the production concerns the docs still name:
 *
 * 1. Clock-drift observability (PITFALLS.md #1): every backwards jump is
 *    counted and measured - driftStats() reports tolerated waits, thrown
 *    rejections, the largest jump seen and the total drift absorbed - so
 *    an operator can alarm on a sick clock BEFORE a jump exceeds the WAIT
 *    tolerance and starts failing requests.
 *
 * 2. String serialization at the API boundary (PITFALLS.md #4,
 *    FOLLOW-UPS.md #2): see SnowflakeIdApi - 64-bit IDs leave the
 *    service as strings, never raw JSON numbers, so JavaScript clients
 *    lose no precision above 2^53-1.
 *
 * 3. Lease TTL + fencing for worker IDs (FOLLOW-UPS.md #3): see
 *    WorkerIdLeasePool - leases expire without a heartbeat, expired IDs
 *    are reclaimed for replacement nodes, and a fencing token rejects
 *    any stale holder that tries to act after losing its lease.
 */
public class SnowflakeGenerator {

    public enum BackwardsClockPolicy { THROW, WAIT }

    // 41 bits for timestamp, 10 bits for workerId, 12 bits for sequence
    private static final long WORKER_ID_BITS = 10L;
    private static final long SEQUENCE_BITS = 12L;

    private static final long MAX_WORKER_ID = -1L ^ (-1L << WORKER_ID_BITS);
    private static final long SEQUENCE_MASK = -1L ^ (-1L << SEQUENCE_BITS);
    private static final long MAX_TIMESTAMP_DELTA = (1L << 41) - 1L;

    private static final long WORKER_ID_SHIFT = SEQUENCE_BITS;
    private static final long TIMESTAMP_LEFT_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS;

    private final long workerId;
    private final long epoch;
    private final Clock clock;
    private final BackwardsClockPolicy backwardsPolicy;
    private final long maxWaitMillis;

    private long sequence = 0L;
    private long lastTimestamp = -1L;

    // v3 item 1: clock-drift observability.
    private long backwardsJumps = 0;
    private long toleratedWaits = 0;
    private long thrownRejections = 0;
    private long maxBackwardsMs = 0;
    private long totalBackwardsMs = 0;

    public SnowflakeGenerator(long workerId, long epoch, Clock clock) {
        this(workerId, epoch, clock, BackwardsClockPolicy.THROW, 10L);
    }

    public SnowflakeGenerator(long workerId, long epoch, Clock clock,
                              BackwardsClockPolicy backwardsPolicy, long maxWaitMillis) {
        if (workerId > MAX_WORKER_ID || workerId < 0) {
            throw new IllegalArgumentException(
                    "worker Id can't be greater than " + MAX_WORKER_ID + " or less than 0");
        }
        if (backwardsPolicy == null) {
            throw new IllegalArgumentException("backwardsPolicy can't be null");
        }
        if (maxWaitMillis < 0) {
            throw new IllegalArgumentException("maxWaitMillis can't be less than 0");
        }
        this.workerId = workerId;
        this.epoch = epoch;
        this.clock = clock;
        this.backwardsPolicy = backwardsPolicy;
        this.maxWaitMillis = maxWaitMillis;
    }

    public synchronized long nextId() {
        long timestamp = clock.currentTimeMillis();

        if (timestamp < lastTimestamp) {
            long backwardsMs = lastTimestamp - timestamp;
            backwardsJumps++;
            maxBackwardsMs = Math.max(maxBackwardsMs, backwardsMs);
            totalBackwardsMs += backwardsMs;
            // Improvement #1: tolerate small NTP corrections under WAIT.
            // A jump is counted as tolerated only after the catch-up
            // actually succeeds; a beyond-tolerance jump that raises is a
            // thrown rejection (the case operators alarm on).
            if (backwardsPolicy == BackwardsClockPolicy.WAIT) {
                try {
                    timestamp = waitForCatchup(lastTimestamp);
                } catch (ClockMovedBackwardsException e) {
                    thrownRejections++;
                    throw e;
                }
                toleratedWaits++;
            } else {
                thrownRejections++;
                throw new ClockMovedBackwardsException(
                        "Clock moved backwards. Refusing to generate id for "
                                + (lastTimestamp - timestamp) + " milliseconds");
            }
        }

        if (lastTimestamp == timestamp) {
            sequence = (sequence + 1) & SEQUENCE_MASK;
            if (sequence == 0) {
                timestamp = waitNextMillis(lastTimestamp);
            }
        } else {
            sequence = 0;
        }

        // Improvement #3: fail loudly at the 69-year boundary instead of
        // emitting negative or colliding IDs.
        long delta = timestamp - epoch;
        if (delta < 0 || delta > MAX_TIMESTAMP_DELTA) {
            throw new TimestampOverflowException(
                    "Timestamp delta " + delta + "ms does not fit the 41-bit field; "
                            + "migrate the epoch or ID format");
        }

        lastTimestamp = timestamp;

        return (delta << TIMESTAMP_LEFT_SHIFT)
                | (workerId << WORKER_ID_SHIFT)
                | sequence;
    }

    private long waitForCatchup(long targetTimestamp) {
        long timestamp = clock.currentTimeMillis();
        if (targetTimestamp - timestamp > maxWaitMillis) {
            throw new ClockMovedBackwardsException(
                    "Clock moved backwards by " + (targetTimestamp - timestamp)
                            + "ms, beyond the tolerated " + maxWaitMillis + "ms");
        }
        while (timestamp < targetTimestamp) {
            timestamp = clock.currentTimeMillis();
        }
        return timestamp;
    }

    private long waitNextMillis(long targetTimestamp) {
        long timestamp = clock.currentTimeMillis();
        while (timestamp <= targetTimestamp) {
            timestamp = clock.currentTimeMillis();
        }
        return timestamp;
    }

    /** v3 item 1: a snapshot of the backwards-clock jumps this worker has
     * seen (counts, largest jump, total drift absorbed). Operators alarm
     * on these before a jump exceeds the WAIT tolerance. */
    public synchronized java.util.Map<String, Long> driftStats() {
        java.util.Map<String, Long> stats = new java.util.LinkedHashMap<>();
        stats.put("backwards_jumps", backwardsJumps);
        stats.put("tolerated_waits", toleratedWaits);
        stats.put("thrown_rejections", thrownRejections);
        stats.put("max_backwards_ms", maxBackwardsMs);
        stats.put("total_backwards_ms", totalBackwardsMs);
        return stats;
    }
}
