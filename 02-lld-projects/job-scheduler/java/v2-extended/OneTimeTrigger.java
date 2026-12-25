/**
 * OneTimeTrigger for job-scheduler (v2-extended).
 */
public class OneTimeTrigger implements Trigger {
    private final long fireAtMs;

    public OneTimeTrigger(long fireAtMs) {
        if (fireAtMs < 0) {
            throw new IllegalArgumentException("fireAtMs must be non-negative");
        }
        this.fireAtMs = fireAtMs;
    }

    @Override
    public Long nextFireTime(long afterMs) {
        return afterMs < fireAtMs ? fireAtMs : null;
    }

    @Override
    public boolean isRecurring() {
        return false;
    }

    @Override
    public String describe() {
        return "OneTimeTrigger:fireAtMs=" + fireAtMs;
    }
}
