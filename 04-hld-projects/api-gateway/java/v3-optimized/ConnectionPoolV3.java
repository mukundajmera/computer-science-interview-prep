package v3_optimized;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * v3 item 2 (PITFALLS): fixed-size pool of reusable downstream connections.
 * Connections are opaque ids; the point under test is the bounding and
 * reuse discipline. Acquiring past the bound throws instead of opening a
 * fresh connection, which is what exhausts ephemeral ports.
 */
public class ConnectionPoolV3 {

    public static class PoolExhaustedException extends RuntimeException {
        public PoolExhaustedException(String message) {
            super(message);
        }
    }

    private final int maxConnections;
    private final Deque<Integer> idle = new ArrayDeque<>();
    private int nextId = 0;
    private int checkedOut = 0;

    public ConnectionPoolV3(int maxConnections) {
        if (maxConnections < 1) {
            throw new IllegalArgumentException("maxConnections must be >= 1");
        }
        this.maxConnections = maxConnections;
    }

    public int acquire() {
        if (!idle.isEmpty()) {
            checkedOut++;
            return idle.pop();
        }
        if (checkedOut >= maxConnections) {
            throw new PoolExhaustedException("connection pool exhausted");
        }
        checkedOut++;
        nextId++;
        return nextId;
    }

    public void release(int connectionId) {
        checkedOut--;
        idle.push(connectionId);
    }

    public int getCheckedOut() {
        return checkedOut;
    }

    public int getCapacity() {
        return maxConnections;
    }
}
