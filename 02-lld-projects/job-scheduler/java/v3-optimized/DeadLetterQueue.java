import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Thread-safe dead-letter queue for permanently failed jobs (v3-optimized).
 */
public class DeadLetterQueue {
    public static final class DeadLetterEntry {
        public final String jobId;
        public final String reason;
        public final long failedAtMs;
        public final int attempts;
        public final Object payload;

        public DeadLetterEntry(String jobId, String reason, long failedAtMs, int attempts, Object payload) {
            this.jobId = jobId;
            this.reason = reason;
            this.failedAtMs = failedAtMs;
            this.attempts = attempts;
            this.payload = payload;
        }
    }

    private final int maxSize;
    private final Map<String, DeadLetterEntry> entries = new LinkedHashMap<>();

    public DeadLetterQueue() {
        this(1000);
    }

    public DeadLetterQueue(int maxSize) {
        if (maxSize <= 0) {
            throw new IllegalArgumentException("maxSize must be positive");
        }
        this.maxSize = maxSize;
    }

    public synchronized boolean enqueue(String jobId, String reason, long failedAtMs, int attempts, Object payload) {
        if (!entries.containsKey(jobId) && entries.size() >= maxSize) {
            return false;
        }
        entries.put(jobId, new DeadLetterEntry(jobId, reason, failedAtMs, attempts, payload));
        return true;
    }

    public synchronized DeadLetterEntry get(String jobId) {
        return entries.get(jobId);
    }

    public synchronized List<DeadLetterEntry> listEntries() {
        return new ArrayList<>(entries.values());
    }

    public synchronized List<DeadLetterEntry> drain() {
        List<DeadLetterEntry> drained = new ArrayList<>(entries.values());
        entries.clear();
        return drained;
    }

    public synchronized int size() {
        return entries.size();
    }

    public String describe() {
        return "DeadLetterQueue:size=" + size() + ",maxSize=" + maxSize;
    }
}
