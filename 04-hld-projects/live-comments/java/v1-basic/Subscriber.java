import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * A fan-out target with a bounded pending queue (backpressure).
 * When more than maxPending comments queue up, the subscriber is marked
 * lagged and stops receiving pushes; it must catch up via the replay
 * cursor and resubscribe (v2 adds flow-control protocols).
 */
public final class Subscriber {
    public enum Status { ACTIVE, LAGGED }

    public final String subscriberId;
    private final int maxPending;
    private final Deque<Comment> pending = new ArrayDeque<>();
    private Status status = Status.ACTIVE;

    public Subscriber(String subscriberId, int maxPending) {
        if (maxPending <= 0) {
            throw new IllegalArgumentException("maxPending must be positive");
        }
        this.subscriberId = subscriberId;
        this.maxPending = maxPending;
    }

    /** Queue a comment; returns false (and lags the subscriber) on overflow. */
    synchronized boolean offer(Comment comment) {
        if (status == Status.LAGGED) {
            return false;
        }
        if (pending.size() >= maxPending) {
            status = Status.LAGGED;
            pending.clear();  // must re-fetch through the replay path
            return false;
        }
        pending.addLast(comment);
        return true;
    }

    /** Drain everything queued so far. */
    public synchronized List<Comment> poll() {
        List<Comment> drained = new ArrayList<>(pending);
        pending.clear();
        return drained;
    }

    public synchronized Status status() {
        return status;
    }

    /** Rejoin after catching up through the replay path. */
    public synchronized void resume() {
        status = Status.ACTIVE;
    }

    public synchronized int pendingCount() {
        return pending.size();
    }
}
