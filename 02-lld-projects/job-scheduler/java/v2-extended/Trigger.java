/**
 * Trigger interface for job-scheduler (v2-extended).
 */
public interface Trigger {
    /**
     * Return the next fire timestamp in epoch ms strictly after afterMs, or null.
     */
    Long nextFireTime(long afterMs);

    /**
     * Return true if this trigger can fire more than once.
     */
    boolean isRecurring();

    default String describe() {
        return "Trigger:" + getClass().getSimpleName();
    }
}
