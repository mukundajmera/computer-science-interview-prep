/**
 * RetryPolicy interface for job-scheduler (v2-extended).
 */
public interface RetryPolicy {
    boolean shouldRetry(int attempt);

    long nextDelayMs(int attempt);

    default String describe() {
        return "RetryPolicy:" + getClass().getSimpleName();
    }
}
