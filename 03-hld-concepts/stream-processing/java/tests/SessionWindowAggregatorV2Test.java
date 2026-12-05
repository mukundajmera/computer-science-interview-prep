import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

public class SessionWindowAggregatorV2Test {

    private static void assertResult(SessionWindowAggregator.SessionResult r, String key, long start, long end, long count, double total) {
        assertEquals(key, r.key);
        assertEquals(start, r.start);
        assertEquals(end, r.end);
        assertEquals(count, r.count);
        assertEquals(total, r.total, 0.0);
    }

    @Test
    public void eventsWithinTheGapFormOneSession() {
        SessionWindowAggregator a = new SessionWindowAggregator(5);
        for (long t : new long[] {1, 3, 7}) {
            assertTrue(a.processEvent("u", t, 10));
        }
        assertTrue(a.advanceWatermark(11).isEmpty());
        List<SessionWindowAggregator.SessionResult> out = a.advanceWatermark(12);
        assertEquals(1, out.size());
        assertResult(out.get(0), "u", 1, 12, 3, 30.0);
        assertEquals(0, a.openSessionCount());
    }

    @Test
    public void anEventExactlyGapLaterStartsANewSession() {
        SessionWindowAggregator a = new SessionWindowAggregator(5);
        a.processEvent("u", 1);
        a.processEvent("u", 6);
        assertEquals(2, a.openSessionCount());
        List<SessionWindowAggregator.SessionResult> out = a.advanceWatermark(100);
        assertEquals(2, out.size());
        assertResult(out.get(0), "u", 1, 6, 1, 1.0);
        assertResult(out.get(1), "u", 6, 11, 1, 1.0);
    }

    @Test
    public void anEventOneBeforeTheGapStillJoins() {
        SessionWindowAggregator a = new SessionWindowAggregator(5);
        a.processEvent("u", 1);
        a.processEvent("u", 5);
        assertEquals(1, a.openSessionCount());
        assertResult(a.advanceWatermark(100).get(0), "u", 1, 10, 2, 2.0);
    }

    @Test
    public void aLateEventBeforeASessionJoinsItAndMovesTheStart() {
        SessionWindowAggregator a = new SessionWindowAggregator(5);
        a.processEvent("u", 10);
        a.processEvent("u", 6);
        assertResult(a.advanceWatermark(100).get(0), "u", 6, 15, 2, 2.0);
        SessionWindowAggregator b = new SessionWindowAggregator(5);
        b.processEvent("u", 10);
        b.processEvent("u", 5);
        assertEquals(2, b.openSessionCount());
    }

    @Test
    public void aBridgingEventMergesTwoSessions() {
        SessionWindowAggregator a = new SessionWindowAggregator(5);
        a.processEvent("u", 1, 1);
        a.processEvent("u", 8, 2);
        assertEquals(2, a.openSessionCount());
        a.processEvent("u", 5, 4);
        assertEquals(1, a.openSessionCount());
        List<SessionWindowAggregator.SessionResult> out = a.advanceWatermark(100);
        assertEquals(1, out.size());
        assertResult(out.get(0), "u", 1, 13, 3, 7.0);
    }

    @Test
    public void keysAreIndependentAndResultsSortedByStartThenKey() {
        SessionWindowAggregator a = new SessionWindowAggregator(5);
        a.processEvent("b", 2);
        a.processEvent("a", 2);
        a.processEvent("a", 20);
        List<SessionWindowAggregator.SessionResult> out = a.advanceWatermark(100);
        assertEquals(3, out.size());
        assertResult(out.get(0), "a", 2, 7, 1, 1.0);
        assertResult(out.get(1), "b", 2, 7, 1, 1.0);
        assertResult(out.get(2), "a", 20, 25, 1, 1.0);
    }

    @Test
    public void watermarkOnlyMovesForwardAndClosedStateIsRemoved() {
        SessionWindowAggregator a = new SessionWindowAggregator(5);
        a.processEvent("u", 1);
        assertEquals(1, a.advanceWatermark(20).size());
        assertTrue(a.advanceWatermark(20).isEmpty());
        assertTrue(a.advanceWatermark(10).isEmpty());
        assertEquals(20L, (long) a.getWatermark());
        assertEquals(0, a.openSessionCount());
    }

    @Test
    public void lateEventsAreDroppedByWatermarkMinusLateness() {
        SessionWindowAggregator a = new SessionWindowAggregator(5, 3);
        a.processEvent("u", 20);
        a.advanceWatermark(30);
        assertFalse(a.processEvent("u", 26));
        assertTrue(a.processEvent("u", 27));
        assertEquals(1, a.openSessionCount());
    }

    @Test
    public void allowedLatenessDelaysClosing() {
        SessionWindowAggregator a = new SessionWindowAggregator(5, 3);
        a.processEvent("u", 1);
        assertTrue(a.advanceWatermark(8).isEmpty());
        assertEquals(1, a.advanceWatermark(9).size());
    }

    @Test
    public void validation() {
        Exception e = assertThrows(IllegalArgumentException.class, () -> new SessionWindowAggregator(0));
        assertEquals("gap must be positive", e.getMessage());
        e = assertThrows(IllegalArgumentException.class, () -> new SessionWindowAggregator(5, -1));
        assertEquals("allowed_lateness must not be negative", e.getMessage());
    }

    @Test
    public void defaultValueIsOne() {
        SessionWindowAggregator a = new SessionWindowAggregator(5);
        a.processEvent("u", 1);
        a.processEvent("u", 2, 2);
        assertResult(a.advanceWatermark(50).get(0), "u", 1, 7, 2, 3.0);
    }

    @Test
    public void fuzzSessionsMatchASortedSweep() {
        Random rng = new Random(5);
        for (int round = 0; round < 40; round++) {
            long gap = 1 + rng.nextInt(6);
            int n = 1 + rng.nextInt(25);
            long[] times = new long[n];
            SessionWindowAggregator a = new SessionWindowAggregator(gap);
            for (int i = 0; i < n; i++) {
                times[i] = rng.nextInt(61);
                a.processEvent("k", times[i]);
            }
            Arrays.sort(times);
            List<long[]> want = new ArrayList<>();
            for (long t : times) {
                if (!want.isEmpty() && t < want.get(want.size() - 1)[1]) {
                    long[] last = want.get(want.size() - 1);
                    last[1] = t + gap;
                    last[2]++;
                } else {
                    want.add(new long[] {t, t + gap, 1});
                }
            }
            List<SessionWindowAggregator.SessionResult> got = a.advanceWatermark(1000000);
            assertEquals(want.size(), got.size());
            for (int i = 0; i < want.size(); i++) {
                assertEquals(want.get(i)[0], got.get(i).start);
                assertEquals(want.get(i)[1], got.get(i).end);
                assertEquals(want.get(i)[2], got.get(i).count);
            }
        }
    }

    @Test
    public void partialCloseKeepsTheOpenSessionAndDoesNotReEmitClosedOnes() {
        SessionWindowAggregator a = new SessionWindowAggregator(5);
        a.processEvent("u", 1);
        a.processEvent("u", 20);
        List<SessionWindowAggregator.SessionResult> first = a.advanceWatermark(10);
        assertEquals(1, first.size());
        assertResult(first.get(0), "u", 1, 6, 1, 1.0);
        assertEquals(1, a.openSessionCount());
        List<SessionWindowAggregator.SessionResult> second = a.advanceWatermark(30);
        assertEquals(1, second.size());
        assertResult(second.get(0), "u", 20, 25, 1, 1.0);
    }

    @Test
    public void sameStartResultsAreOrderedByKey() {
        SessionWindowAggregator a = new SessionWindowAggregator(5);
        a.processEvent("bb", 1);
        a.processEvent("aa", 1);
        List<SessionWindowAggregator.SessionResult> out = a.advanceWatermark(100);
        assertEquals(2, out.size());
        assertResult(out.get(0), "aa", 1, 6, 1, 1.0);
        assertResult(out.get(1), "bb", 1, 6, 1, 1.0);
    }

    @Test
    public void negativeTimestampBeforeAnyWatermarkIsAccepted() {
        SessionWindowAggregator a = new SessionWindowAggregator(5);
        assertTrue(a.processEvent("u", -3));
        assertResult(a.advanceWatermark(100).get(0), "u", -3, 2, 1, 1.0);
    }

    @Test
    public void gapOfOneIsAccepted() {
        SessionWindowAggregator a = new SessionWindowAggregator(1);
        a.processEvent("u", 4);
        assertResult(a.advanceWatermark(5).get(0), "u", 4, 5, 1, 1.0);
    }
}
