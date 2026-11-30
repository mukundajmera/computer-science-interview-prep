import java.util.ArrayList;
import java.util.List;

/**
 * Runnable demo for cascading-failure-defense.md.
 *
 * Each defense the doc describes, as a small deterministic mechanism with
 * logical latencies (never wall time): timeouts with graceful degradation
 * to a cached response, bulkheads isolating per-dependency concurrency,
 * Little's Law capacity math, priority drop queues for load shedding, and
 * a CoDel-style queue-sojourn monitor against bufferbloat.
 */
public class ResilienceDemo {

    public static final String FRESH = "fresh";
    public static final String FALLBACK_CACHE = "fallback-cache";

    /** A served value plus where it came from. */
    public static class ServedResponse {
        public final String value;
        public final String source;

        public ServedResponse(String value, String source) {
            this.value = value;
            this.source = source;
        }

        @Override
        public String toString() {
            return "(\"" + value + "\", \"" + source + "\")";
        }
    }

    /**
     * Timeout + graceful degradation: a call that would exceed its budget
     * is cut short and answered with the stale cached value instead of a
     * hard error.
     */
    public static ServedResponse serveWithTimeout(long latencyMs, long budgetMs,
                                                  String freshValue, String cachedValue) {
        if (latencyMs > budgetMs) {
            return new ServedResponse(cachedValue, FALLBACK_CACHE);
        }
        return new ServedResponse(freshValue, FRESH);
    }

    /** L = lambda * W: concurrency the system must sustain. */
    public static double littlesLawConcurrency(double requestsPerSecond, double latencySeconds) {
        return requestsPerSecond * latencySeconds;
    }

    /**
     * Per-dependency concurrency limiter: one slow dependency can only
     * exhaust its own pool, never a neighbor's.
     */
    public static class Bulkhead {
        private final int maxConcurrent;
        private int inFlight = 0;
        public int rejected = 0;

        public Bulkhead(int maxConcurrent) {
            if (maxConcurrent < 1) {
                throw new IllegalArgumentException("maxConcurrent must be >= 1");
            }
            this.maxConcurrent = maxConcurrent;
        }

        public boolean tryAcquire() {
            if (inFlight >= maxConcurrent) {
                rejected++;
                return false;
            }
            inFlight++;
            return true;
        }

        public void release() {
            if (inFlight > 0) {
                inFlight--;
            }
        }
    }

    /**
     * Load shedding that knows critical from background traffic: when the
     * queue is full, the lowest-priority waiting request is dropped first;
     * a new low-priority request is shed instead of admitted.
     */
    public static class PriorityDropQueue {
        public static class OfferResult {
            public final String decision;
            public final String droppedRequestId;

            public OfferResult(String decision, String droppedRequestId) {
                this.decision = decision;
                this.droppedRequestId = droppedRequestId;
            }

            @Override
            public String toString() {
                return "(" + decision + ", " + droppedRequestId + ")";
            }
        }

        private final int maxSize;
        private final List<Integer> priorities = new ArrayList<>();
        private final List<String> requestIds = new ArrayList<>();

        public PriorityDropQueue(int maxSize) {
            if (maxSize < 1) {
                throw new IllegalArgumentException("maxSize must be >= 1");
            }
            this.maxSize = maxSize;
        }

        public OfferResult offer(String requestId, int priority) {
            if (requestIds.size() < maxSize) {
                priorities.add(priority);
                requestIds.add(requestId);
                return new OfferResult("enqueued", null);
            }
            int lowestIdx = 0;
            for (int i = 1; i < priorities.size(); i++) {
                if (priorities.get(i) < priorities.get(lowestIdx)) {
                    lowestIdx = i;
                }
            }
            if (priority > priorities.get(lowestIdx)) {
                String dropped = requestIds.remove(lowestIdx);
                priorities.remove(lowestIdx);
                priorities.add(priority);
                requestIds.add(requestId);
                return new OfferResult("enqueued", dropped);
            }
            return new OfferResult("shed", requestId);
        }

        public List<String> queuedIds() {
            return new ArrayList<>(requestIds);
        }
    }

    /**
     * Controlled Delay: once the minimum sojourn time over a sliding
     * window stays above target, start dropping to signal backpressure,
     * keeping the queue small and latency low.
     */
    public static class CoDelMonitor {
        private final int targetSojournMs;
        private final int windowSize;
        private final List<Integer> window = new ArrayList<>();

        public CoDelMonitor(int targetSojournMs, int windowSize) {
            if (targetSojournMs < 1 || windowSize < 1) {
                throw new IllegalArgumentException("target and window must be >= 1");
            }
            this.targetSojournMs = targetSojournMs;
            this.windowSize = windowSize;
        }

        public boolean shouldDrop(int sojournMs) {
            window.add(sojournMs);
            if (window.size() > windowSize) {
                window.remove(0);
            }
            if (window.size() < windowSize) {
                return false;
            }
            int min = window.get(0);
            for (int sojourn : window) {
                min = Math.min(min, sojourn);
            }
            return min > targetSojournMs;
        }
    }

    public static void main(String[] args) {
        System.out.println("slow call: " + serveWithTimeout(500, 100, "live recommendations", "yesterday's recommendations"));
        System.out.println("fast call: " + serveWithTimeout(50, 100, "live recommendations", "yesterday's recommendations"));
        System.out.println("Little's Law (100 rps x 50ms): " + littlesLawConcurrency(100, 0.05));

        Bulkhead payments = new Bulkhead(1);
        Bulkhead search = new Bulkhead(1);
        System.out.println("payments acquire 1: " + payments.tryAcquire());
        System.out.println("payments acquire 2 (shed): " + payments.tryAcquire());
        System.out.println("search still served: " + search.tryAcquire());

        PriorityDropQueue queue = new PriorityDropQueue(2);
        System.out.println(queue.offer("sync-job", 1));
        System.out.println(queue.offer("checkout", 9));
        System.out.println(queue.offer("analytics", 1));
        System.out.println(queue.offer("payment", 9) + " queue now: " + queue.queuedIds());

        CoDelMonitor codel = new CoDelMonitor(50, 3);
        List<Boolean> drops = new ArrayList<>();
        for (int sojourn : new int[]{10, 20, 30, 80, 90, 100}) {
            drops.add(codel.shouldDrop(sojourn));
        }
        System.out.println("CoDel drops for sojourns [10,20,30,80,90,100]: " + drops);
    }
}
