import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Tests for the resilience demo (mirrors test_resilience_demo.py). */
public class ResilienceDemoTest {

    @Test
    public void timeoutDegradesToCacheNotError() {
        // Over budget: stale cached answer, not a hard 500.
        ResilienceDemo.ServedResponse slow = ResilienceDemo.serveWithTimeout(500, 100, "live", "stale");
        assertEquals("stale", slow.value);
        assertEquals(ResilienceDemo.FALLBACK_CACHE, slow.source);
        // Within budget: the fresh value; exactly at budget is on time.
        assertEquals(ResilienceDemo.FRESH, ResilienceDemo.serveWithTimeout(50, 100, "live", "stale").source);
        assertEquals(ResilienceDemo.FRESH, ResilienceDemo.serveWithTimeout(100, 100, "live", "stale").source);
    }

    @Test
    public void bulkheadIsolationAndLittlesLaw() {
        ResilienceDemo.Bulkhead payments = new ResilienceDemo.Bulkhead(1);
        ResilienceDemo.Bulkhead search = new ResilienceDemo.Bulkhead(1);
        assertTrue(payments.tryAcquire());
        // The slow payments dependency exhausts only its own pool...
        assertFalse(payments.tryAcquire());
        assertEquals(1, payments.rejected);
        // ...while search keeps serving.
        assertTrue(search.tryAcquire());
        payments.release();
        assertTrue(payments.tryAcquire());
        // Little's Law: 100 rps at 50ms latency needs 5 in-flight slots.
        assertEquals(5.0, ResilienceDemo.littlesLawConcurrency(100, 0.05), 0.0001);
    }

    @Test
    public void prioritySheddingAndCoDel() {
        ResilienceDemo.PriorityDropQueue queue = new ResilienceDemo.PriorityDropQueue(2);
        assertEquals("enqueued", queue.offer("sync-job", 1).decision);
        assertEquals("enqueued", queue.offer("checkout", 9).decision);
        // Full: a new low-priority request is shed...
        ResilienceDemo.PriorityDropQueue.OfferResult shed = queue.offer("analytics", 1);
        assertEquals("shed", shed.decision);
        assertEquals("analytics", shed.droppedRequestId);
        // ...but a critical one evicts the lowest-priority waiter.
        ResilienceDemo.PriorityDropQueue.OfferResult evict = queue.offer("payment", 9);
        assertEquals("enqueued", evict.decision);
        assertEquals("sync-job", evict.droppedRequestId);
        assertEquals(Arrays.asList("checkout", "payment"), queue.queuedIds());

        ResilienceDemo.CoDelMonitor codel = new ResilienceDemo.CoDelMonitor(50, 3);
        assertFalse(codel.shouldDrop(10));
        assertFalse(codel.shouldDrop(20));
        assertFalse(codel.shouldDrop(30));
        // Delay climbs; only once the whole window sits above target, drop.
        assertFalse(codel.shouldDrop(80));
        assertFalse(codel.shouldDrop(90));
        assertTrue(codel.shouldDrop(100));
    }
}
