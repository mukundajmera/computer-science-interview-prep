import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

// Tests for the distributed-counter v2-extended track (striped cells with per-cell locks).
public class DistributedCounterV2Test {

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
    public void testStartsAtZero() {
        assertEquals(0L, new DistributedCounter().get());
        assertEquals(0L, new Counter(1).get());
    }

    @Test
    public void testIncrementByOneAndByAmount() {
        DistributedCounter c = new DistributedCounter();
        c.increment();
        c.increment(41L);
        assertEquals(42L, c.get());
    }

    @Test
    public void testZeroIncrementIsAllowedAndChangesNothing() {
        DistributedCounter c = new DistributedCounter();
        c.increment(0L);
        assertEquals(0L, c.get());
    }

    @Test
    public void testNegativeIncrementIsRejectedAndLeavesValueUntouched() {
        DistributedCounter c = new DistributedCounter();
        c.increment(5L);
        assertThrows(IllegalArgumentException.class, () -> c.increment(-1L));
        assertEquals(5L, c.get());
    }

    @Test
    public void testOverflowThrowsAndKeepsPreviousValue() {
        Counter c = new Counter(1);
        c.increment(Long.MAX_VALUE);
        assertThrows(ArithmeticException.class, () -> c.increment(1L));
        assertEquals(Long.MAX_VALUE, c.get());
    }

    @Test
    public void testSingleCellCounterIsExactUnderThreads() throws Exception {
        Counter c = new Counter(1);
        runThreads(8, () -> { for (int i = 0; i < 2000; i++) c.increment(); });
        assertEquals(16000L, c.get());
    }

    @Test
    public void testManyCellsSumExactlyAfterThreadsFinish() throws Exception {
        DistributedCounter c = new DistributedCounter(16);
        runThreads(10, () -> { for (int i = 0; i < 1000; i++) c.increment(3L); });
        assertEquals(30000L, c.get());
    }

    @Test
    public void testDefaultAndExplicitCellCountsGiveTheSameTotal() {
        DistributedCounter a = new DistributedCounter();
        DistributedCounter b = new DistributedCounter(7);
        for (int i = 0; i < 100; i++) {
            a.increment(2L);
            b.increment(2L);
        }
        assertEquals(a.get(), b.get());
        assertEquals(200L, a.get());
    }

    @Test
    public void testZeroCellsFailsOnFirstIncrement() {
        // Pinned as current behavior: a zero-cell counter builds, then divides by zero on increment.
        Counter c = new Counter(0);
        assertEquals(0L, c.get());
        assertThrows(ArithmeticException.class, () -> c.increment());
    }

    @Test
    public void testReadsDoNotChangeTheValue() {
        DistributedCounter c = new DistributedCounter();
        c.increment(9L);
        assertEquals(9L, c.get());
        assertEquals(9L, c.get());
    }
}
