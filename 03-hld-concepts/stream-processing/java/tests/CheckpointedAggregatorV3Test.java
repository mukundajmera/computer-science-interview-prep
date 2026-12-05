import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

public class CheckpointedAggregatorV3Test {

    private static void assertTotal(CheckpointedAggregator.WindowTotal w, long start, long end, long count, double total) {
        assertEquals(start, w.start);
        assertEquals(end, w.end);
        assertEquals(count, w.count);
        assertEquals(total, w.total, 0.0);
    }

    @Test
    public void windowsAreTumblingAndCloseAtEndPlusLateness() {
        CheckpointedAggregator a = new CheckpointedAggregator(10);
        assertEquals("counted", a.processEvent("a", 0, 1));
        assertEquals("counted", a.processEvent("b", 9, 2));
        assertEquals("counted", a.processEvent("c", 10, 4));
        assertTrue(a.advanceWatermark(9).isEmpty());
        List<CheckpointedAggregator.WindowTotal> out = a.advanceWatermark(10);
        assertEquals(1, out.size());
        assertTotal(out.get(0), 0, 10, 2, 3.0);
        out = a.advanceWatermark(20);
        assertEquals(1, out.size());
        assertTotal(out.get(0), 10, 20, 1, 4.0);
        assertEquals(0, a.openWindowCount());
        assertEquals(0, a.trackedIdCount());
    }

    @Test
    public void negativeTimestampsFallInTheWindowBelowZero() {
        CheckpointedAggregator a = new CheckpointedAggregator(10);
        a.processEvent("a", -1, 1);
        assertTotal(a.advanceWatermark(0).get(0), -10, 0, 1, 1.0);
    }

    @Test
    public void duplicateIdsInTheSameWindowAreIgnored() {
        CheckpointedAggregator a = new CheckpointedAggregator(10);
        assertEquals("counted", a.processEvent("a", 1, 5));
        assertEquals("duplicate", a.processEvent("a", 1, 5));
        assertEquals(1, a.trackedIdCount());
        assertTotal(a.advanceWatermark(10).get(0), 0, 10, 1, 5.0);
    }

    @Test
    public void lateEventsAreDroppedAndLatenessDelaysClosing() {
        CheckpointedAggregator a = new CheckpointedAggregator(10, 3);
        a.processEvent("a", 5, 1);
        assertTrue(a.advanceWatermark(12).isEmpty());
        assertEquals("counted", a.processEvent("b", 9, 1));
        assertEquals("late", a.processEvent("c", 8, 1));
        assertTotal(a.advanceWatermark(13).get(0), 0, 10, 2, 2.0);
    }

    @Test
    public void watermarkOnlyMovesForward() {
        CheckpointedAggregator a = new CheckpointedAggregator(10);
        a.processEvent("a", 1, 1);
        assertTrue(a.advanceWatermark(5).isEmpty());
        assertTrue(a.advanceWatermark(5).isEmpty());
        assertTrue(a.advanceWatermark(3).isEmpty());
        assertEquals(5L, (long) a.getWatermark());
    }

    @Test
    public void snapshotIsADeepCopyAndRestoreDoesNotAlias() {
        CheckpointedAggregator a = new CheckpointedAggregator(10);
        a.processEvent("a", 1, 5);
        CheckpointedAggregator.Snapshot snap = a.snapshot();
        a.processEvent("b", 2, 7);
        assertEquals(1, snap.windows.size());
        assertEquals(1.0, snap.windows.get(0L)[0], 0.0);
        assertEquals(5.0, snap.windows.get(0L)[1], 0.0);
        assertEquals(new HashSet<>(Arrays.asList("a")), snap.seen.get(0L));
        assertNull(snap.watermark);
        CheckpointedAggregator b = new CheckpointedAggregator(10);
        b.restore(snap);
        b.processEvent("c", 3, 1);
        assertEquals(1.0, snap.windows.get(0L)[0], 0.0);
        assertEquals(new HashSet<>(Arrays.asList("a")), snap.seen.get(0L));
    }

    @Test
    public void restoreReplacesWatermarkWindowsAndSeenIds() {
        CheckpointedAggregator a = new CheckpointedAggregator(10);
        a.processEvent("a", 1, 5);
        a.advanceWatermark(1);
        CheckpointedAggregator.Snapshot snap = a.snapshot();
        a.processEvent("b", 2, 1);
        a.advanceWatermark(50);
        a.restore(snap);
        assertEquals(1L, (long) a.getWatermark());
        assertEquals(1, a.openWindowCount());
        assertEquals("duplicate", a.processEvent("a", 1, 5));
        assertEquals("counted", a.processEvent("b", 2, 1));
    }

    private static List<CheckpointedAggregator.WindowTotal> runClean(Object[][] events) {
        CheckpointedAggregator c = new CheckpointedAggregator(10);
        for (Object[] e : events) {
            c.processEvent((String) e[0], (int) e[1], (double) e[2]);
        }
        return c.advanceWatermark(100);
    }

    @Test
    public void replayAfterACrashGivesTheSameTotalsAsNoCrash() {
        int[] times = {1, 4, 12, 3, 15, 25, 22, 8, 31};
        Object[][] events = new Object[times.length][];
        for (int i = 0; i < times.length; i++) {
            events[i] = new Object[] {"e" + i, times[i], (double) (i + 1)};
        }
        List<CheckpointedAggregator.WindowTotal> want = runClean(events);

        CheckpointedAggregator crashed = new CheckpointedAggregator(10);
        for (int i = 0; i < 4; i++) {
            crashed.processEvent((String) events[i][0], (int) events[i][1], (double) events[i][2]);
        }
        CheckpointedAggregator.Snapshot snap = crashed.snapshot();
        for (int i = 4; i < 7; i++) {
            crashed.processEvent((String) events[i][0], (int) events[i][1], (double) events[i][2]);
        }
        crashed.restore(snap);
        for (int i = 2; i < events.length; i++) {
            crashed.processEvent((String) events[i][0], (int) events[i][1], (double) events[i][2]);
        }
        List<CheckpointedAggregator.WindowTotal> got = crashed.advanceWatermark(100);
        assertEquals(want.size(), got.size());
        for (int i = 0; i < want.size(); i++) {
            assertTotal(got.get(i), want.get(i).start, want.get(i).end, want.get(i).count, want.get(i).total);
        }
    }

    @Test
    public void validation() {
        Exception e = assertThrows(IllegalArgumentException.class, () -> new CheckpointedAggregator(0));
        assertEquals("window_size must be positive", e.getMessage());
        e = assertThrows(IllegalArgumentException.class, () -> new CheckpointedAggregator(10, -1));
        assertEquals("allowed_lateness must not be negative", e.getMessage());
    }

    @Test
    public void fuzzRandomCrashPointsNeverChangeTheTotals() {
        Random rng = new Random(3);
        for (int round = 0; round < 40; round++) {
            int n = 1 + rng.nextInt(20);
            Object[][] events = new Object[n][];
            for (int i = 0; i < n; i++) {
                events[i] = new Object[] {"e" + i, rng.nextInt(51), (double) (1 + rng.nextInt(9))};
            }
            List<CheckpointedAggregator.WindowTotal> want = runClean(events);
            int k = rng.nextInt(n + 1);
            CheckpointedAggregator r = new CheckpointedAggregator(10);
            for (int i = 0; i < k; i++) {
                r.processEvent((String) events[i][0], (int) events[i][1], (double) events[i][2]);
            }
            CheckpointedAggregator.Snapshot snap = r.snapshot();
            for (int i = k; i < n; i++) {
                r.processEvent((String) events[i][0], (int) events[i][1], (double) events[i][2]);
            }
            r.restore(snap);
            for (int i = rng.nextInt(k + 1); i < n; i++) {
                r.processEvent((String) events[i][0], (int) events[i][1], (double) events[i][2]);
            }
            List<CheckpointedAggregator.WindowTotal> got = r.advanceWatermark(1000);
            assertEquals(want.size(), got.size());
            for (int i = 0; i < want.size(); i++) {
                assertTotal(got.get(i), want.get(i).start, want.get(i).end, want.get(i).count, want.get(i).total);
            }
        }
    }

    @Test
    public void closedWindowsComeOutInStartOrder() {
        CheckpointedAggregator a = new CheckpointedAggregator(10);
        a.processEvent("a", 15, 1);
        a.processEvent("b", 5, 1);
        List<CheckpointedAggregator.WindowTotal> out = a.advanceWatermark(100);
        assertEquals(2, out.size());
        assertTotal(out.get(0), 0, 10, 1, 1.0);
        assertTotal(out.get(1), 10, 20, 1, 1.0);
    }

    @Test
    public void windowSizeOneIsAccepted() {
        CheckpointedAggregator a = new CheckpointedAggregator(1);
        a.processEvent("a", 3, 2);
        assertTotal(a.advanceWatermark(4).get(0), 3, 4, 1, 2.0);
    }

    @Test
    public void knownLimitRestoreRewindsTheWatermarkSoReplayCanDifferFromACleanRun() {
        CheckpointedAggregator clean = new CheckpointedAggregator(10);
        clean.processEvent("e0", 1, 1);
        clean.processEvent("e4", 22, 1);
        clean.advanceWatermark(7);
        assertEquals("late", clean.processEvent("e7", 3, 5));
        assertEquals("counted", clean.processEvent("e7", 9, 2));
        List<CheckpointedAggregator.WindowTotal> want = clean.advanceWatermark(100);
        assertEquals(2, want.size());
        assertTotal(want.get(0), 0, 10, 2, 3.0);
        assertTotal(want.get(1), 20, 30, 1, 1.0);

        CheckpointedAggregator crashed = new CheckpointedAggregator(10);
        crashed.processEvent("e0", 1, 1);
        CheckpointedAggregator.Snapshot snap = crashed.snapshot();
        crashed.processEvent("e4", 22, 1);
        crashed.advanceWatermark(7);
        crashed.restore(snap);
        assertNull(crashed.getWatermark());
        assertEquals("counted", crashed.processEvent("e4", 22, 1));
        assertEquals("counted", crashed.processEvent("e7", 3, 5));
        assertEquals("duplicate", crashed.processEvent("e7", 9, 2));
        List<CheckpointedAggregator.WindowTotal> got = crashed.advanceWatermark(100);
        assertEquals(2, got.size());
        assertTotal(got.get(0), 0, 10, 2, 6.0);
        assertTotal(got.get(1), 20, 30, 1, 1.0);
    }
}
