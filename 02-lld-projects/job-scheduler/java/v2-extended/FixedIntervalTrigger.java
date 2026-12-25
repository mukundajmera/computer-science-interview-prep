/**
 * FixedIntervalTrigger for job-scheduler (v2-extended).
 */
public class FixedIntervalTrigger implements Trigger {
    private final long startAtMs;
    private final long intervalMs;

    public FixedIntervalTrigger(long startAtMs, long intervalMs) {
        if (startAtMs < 0) {
            throw new IllegalArgumentException("startAtMs must be non-negative");
        }
        if (intervalMs <= 0) {
            throw new IllegalArgumentException("intervalMs must be positive");
        }
        this.startAtMs = startAtMs;
        this.intervalMs = intervalMs;
    }

    @Override
    public Long nextFireTime(long afterMs) {
        if (afterMs < startAtMs) {
            return startAtMs;
        }
        long elapsed = afterMs - startAtMs;
        long steps = (elapsed / intervalMs) + 1;
        return startAtMs + steps * intervalMs;
    }

    @Override
    public boolean isRecurring() {
        return true;
    }

    @Override
    public String describe() {
        return "FixedIntervalTrigger:start=" + startAtMs + ",interval=" + intervalMs;
    }
}
