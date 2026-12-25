import java.util.HashMap;
import java.util.Map;

/**
 * Thread-safe store preventing duplicate execution of the same job run (v3-optimized).
 */
public class IdempotencyStore {
    private static final class ExecutionRecord {
        final String executionKey;
        boolean completed;
        Object result;
        final long createdAtMs;

        ExecutionRecord(String executionKey, long createdAtMs) {
            this.executionKey = executionKey;
            this.createdAtMs = createdAtMs;
        }
    }

    private final Map<String, ExecutionRecord> records = new HashMap<>();

    public synchronized boolean tryAcquire(String executionKey, long nowMs) {
        if (records.containsKey(executionKey)) {
            return false;
        }
        records.put(executionKey, new ExecutionRecord(executionKey, nowMs));
        return true;
    }

    public synchronized void markCompleted(String executionKey, Object result) {
        ExecutionRecord record = records.computeIfAbsent(executionKey, k -> new ExecutionRecord(k, 0L));
        record.completed = true;
        record.result = result;
    }

    public synchronized boolean isCompleted(String executionKey) {
        ExecutionRecord record = records.get(executionKey);
        return record != null && record.completed;
    }

    public synchronized Object getResult(String executionKey) {
        ExecutionRecord record = records.get(executionKey);
        return (record != null && record.completed) ? record.result : null;
    }

    public synchronized int size() {
        return records.size();
    }

    public String describe() {
        return "IdempotencyStore:entries=" + size();
    }
}
