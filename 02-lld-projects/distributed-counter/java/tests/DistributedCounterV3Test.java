import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

// Tests for the distributed-counter v3-optimized track (LongAdder facade and the striped Counter).
public class DistributedCounterV3Test {

    private static void runThreads(int threads, Runnable body) throws InterruptedException {
        Thread[] ts = new Thread[threads];
        for (int i = 0; i < threads; i++) {
            ts[i] = new Thread(body);
            ts[i].start();
        }
        for (Thread t : ts) {
            t.join();
        }
    }

    @Test
    public void testFacadeStartsAtZeroAndCounts() {
        DistributedCounter c = new DistributedCounter();
        assertEquals(0L, c.get());
        c.increment();
        c.increment(9L);
        assertEquals(10L, c.get());
    }

    @Test
    public void testFacadeExactAfterThreadsFinish() throws Exception {
        DistributedCounter c = new DistributedCounter();
        runThreads(16, () -> { for (int i = 0; i < 2000; i++) c.increment(); });
        assertEquals(32000L, c.get());
    }

    @Test
    public void testFacadeAcceptsNegativeAmounts() {
        // Pinned as current behavior: v3 has no negative-update check (v2 throws IllegalArgumentException).
        DistributedCounter c = new DistributedCounter();
        c.increment(10L);
        c.increment(-4L);
        assertEquals(6L, c.get());
    }

    @Test
    public void testFacadeOverflowWraps() {
        // Pinned as current behavior: LongAdder wraps silently where v2 throws ArithmeticException.
        DistributedCounter c = new DistributedCounter();
        c.increment(Long.MAX_VALUE);
        c.increment(1L);
        assertEquals(Long.MIN_VALUE, c.get());
    }

    @Test
    public void testStripedCounterStartsAtZero() {
        assertEquals(0L, new Counter().get());
    }

    @Test
    public void testStripedCounterSingleThreadUsesBase() {
        Counter c = new Counter();
        for (int i = 0; i < 100; i++) {
            c.increment(5L);
        }
        assertEquals(500L, c.get());
        assertNull(c.cells);
        assertEquals(500L, c.base);
    }

    @Test
    public void testStripedCounterExactUnderContention() throws Exception {
        Counter c = new Counter();
        runThreads(16, () -> { for (int i = 0; i < 5000; i++) c.increment(); });
        assertEquals(80000L, c.get());
    }

    @Test
    public void testStripedCounterWithAmountsIsExactUnderContention() throws Exception {
        Counter c = new Counter();
        runThreads(8, () -> { for (int i = 0; i < 2000; i++) c.increment(7L); });
        assertEquals(8L * 2000L * 7L, c.get());
    }

    @Test
    public void testStripedCounterAcceptsNegativeAmounts() {
        // Pinned as current behavior: no negative check in v3 Counter either.
        Counter c = new Counter();
        c.increment(3L);
        c.increment(-5L);
        assertEquals(-2L, c.get());
    }

    @Test
    public void testStripedCounterCellsStayAPowerOfTwoWhenPresent() throws Exception {
        Counter c = new Counter();
        runThreads(16, () -> { for (int i = 0; i < 5000; i++) c.increment(); });
        if (c.cells != null) {
            int n = c.cells.length;
            assertEquals(0, n & (n - 1));
        }
        assertEquals(80000L, c.get());
    }
}
