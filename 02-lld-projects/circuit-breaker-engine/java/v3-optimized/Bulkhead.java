import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Limits how many calls may be in flight at once.
 *
 * <p>A circuit breaker answers "is this dependency healthy?" after the fact. A
 * bulkhead answers a different question before the fact: "is this caller
 * allowed to take another slot right now?" The point is to stop one slow
 * dependency from consuming every thread the process has. With a breaker alone,
 * a hundred requests arrive, all pass the breaker because it is still CLOSED,
 * and all block on a dependency that has stopped answering. With a bulkhead in
 * front, the hundred-and-first call is rejected in constant time instead.
 *
 * <p>A rejection is not a failure of the dependency: the call never reached it.
 * {@link #rejectedCount()} is therefore counted separately from breaker
 * failures, and a rejection must never move the breaker toward OPEN.
 *
 * <p>Thread Safety: Lock-free. {@link #tryAcquire()} is a compare-and-set loop
 * on the in-flight count, so no thread blocks another.
 * Time Complexity: O(1) amortized per acquire and release.
 * Space Complexity: O(1).
 */
public final class Bulkhead {

    private final int maxConcurrent;
    private final AtomicInteger inFlight = new AtomicInteger();
    private final AtomicLong rejected = new AtomicLong();
    private final AtomicLong admitted = new AtomicLong();

    /**
     * @param maxConcurrent maximum calls allowed in flight, at least 1
     */
    public Bulkhead(int maxConcurrent) {
        if (maxConcurrent < 1) {
            throw new IllegalArgumentException("maxConcurrent must be >= 1");
        }
        this.maxConcurrent = maxConcurrent;
    }

    /**
     * Takes a slot if one is free.
     *
     * @return true when the caller now holds a slot and must call {@link #release()}
     */
    public boolean tryAcquire() {
        while (true) {
            int current = inFlight.get();
            if (current >= maxConcurrent) {
                rejected.incrementAndGet();
                return false;
            }
            if (inFlight.compareAndSet(current, current + 1)) {
                admitted.incrementAndGet();
                return true;
            }
        }
    }

    /** Returns a slot. Safe to call once per successful {@link #tryAcquire()}. */
    public void release() {
        while (true) {
            int current = inFlight.get();
            if (current == 0) {
                throw new IllegalStateException("release without a matching acquire");
            }
            if (inFlight.compareAndSet(current, current - 1)) {
                return;
            }
        }
    }

    /** @return calls currently holding a slot */
    public int inFlight() {
        return inFlight.get();
    }

    /** @return calls admitted since construction */
    public long admittedCount() {
        return admitted.get();
    }

    /** @return calls rejected because every slot was taken */
    public long rejectedCount() {
        return rejected.get();
    }

    public int getMaxConcurrent() {
        return maxConcurrent;
    }
}
