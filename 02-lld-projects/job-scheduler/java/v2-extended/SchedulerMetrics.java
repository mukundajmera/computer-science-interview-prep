import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * SchedulerMetrics for job-scheduler (v2-extended).
 */
public class SchedulerMetrics {
    private final AtomicInteger submitted = new AtomicInteger();
    private final AtomicInteger succeeded = new AtomicInteger();
    private final AtomicInteger failed = new AtomicInteger();
    private final AtomicInteger retried = new AtomicInteger();
    private final AtomicInteger cancelled = new AtomicInteger();

    public void recordSubmitted() {
        submitted.incrementAndGet();
    }

    public void recordSucceeded() {
        succeeded.incrementAndGet();
    }

    public void recordFailed() {
        failed.incrementAndGet();
    }

    public void recordRetried() {
        retried.incrementAndGet();
    }

    public void recordCancelled() {
        cancelled.incrementAndGet();
    }

    public Map<String, Integer> snapshot() {
        Map<String, Integer> snap = new LinkedHashMap<>();
        snap.put("submitted", submitted.get());
        snap.put("succeeded", succeeded.get());
        snap.put("failed", failed.get());
        snap.put("retried", retried.get());
        snap.put("cancelled", cancelled.get());
        return Collections.unmodifiableMap(snap);
    }

    public String describe() {
        Map<String, Integer> snap = snapshot();
        return "SchedulerMetrics:submitted=" + snap.get("submitted")
                + ",succeeded=" + snap.get("succeeded")
                + ",failed=" + snap.get("failed")
                + ",retried=" + snap.get("retried")
                + ",cancelled=" + snap.get("cancelled");
    }
}
