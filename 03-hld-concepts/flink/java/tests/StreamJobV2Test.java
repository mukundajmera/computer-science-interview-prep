import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import v2extended.StreamJobSkeleton;
import v2extended.StreamJobSkeleton.Event;
import v2extended.StreamJobSkeleton.JobConfig;
import v2extended.StreamJobSkeleton.StreamResult;

/** Tests for the v2 stream job: event-time lateness. */
public class StreamJobV2Test {
    final StreamJobSkeleton job = new StreamJobSkeleton();
    final List<String> calls = new ArrayList<>();
    final List<Instant> callTimes = new ArrayList<>();
    final List<String> out = new ArrayList<>();
    final StreamJobSkeleton.Operator<String, String> op = (value, time) -> {
        calls.add(value);
        callTimes.add(time);
        return "out-" + value;
    };
    final StreamJobSkeleton.Sink<String> sink = out::add;

    static <T> StreamJobSkeleton.Source<T> source(List<T> items) {
        final int[] index = {0};
        return () -> index[0] < items.size() ? items.get(index[0]++) : null;
    }

    static JobConfig config(long lateness) {
        return new JobConfig("job", 1000L, lateness);
    }

    static List<Event<String>> events(long... times) {
        List<Event<String>> list = new ArrayList<>();
        for (long t : times) list.add(new Event<>("e" + t, t));
        return list;
    }

    static List<String> values(List<Event<String>> list) {
        List<String> names = new ArrayList<>();
        for (Event<String> e : list) names.add(e.value);
        return names;
    }

    StreamResult<String> runEvents(long lateness, long... times) {
        return job.runStream(source(events(times)), op, sink, config(lateness));
    }

    @Test
    public void v1RunHandlesOneRecordPerCall() {
        StreamJobSkeleton.Source<String> src = source(Arrays.asList("1", "2"));
        Instant before = Instant.now();
        job.run(src, op, sink);
        assertFalse(callTimes.get(0).isBefore(before));
        assertFalse(callTimes.get(0).isAfter(Instant.now()));
        assertEquals(Arrays.asList("out-1"), out);
        job.run(src, op, sink);
        job.run(src, op, sink);
        assertEquals(Arrays.asList("out-1", "out-2"), out);
    }

    @Test
    public void jobConfigKeepsItsValues() {
        JobConfig c = new JobConfig("name", 1000L, 500L);
        assertEquals("name", c.jobName());
        assertEquals(1000L, c.checkpointIntervalMs());
        assertEquals(500L, c.allowedLatenessMs());
        try {
            new JobConfig(null, 1L, 1L);
            fail("expected NullPointerException");
        } catch (NullPointerException expected) {
            assertEquals("jobName", expected.getMessage());
        }
    }

    @Test
    public void eventKeepsItsValues() {
        Event<String> e = new Event<>("v", 5L);
        assertEquals("v", e.value);
        assertEquals(5L, e.eventTimeMs);
    }

    @Test
    public void everyOnTimeEventIsProcessedInOrder() {
        StreamResult<String> result = runEvents(100, 1000, 1050, 1100);
        assertEquals(Arrays.asList("out-e1000", "out-e1050", "out-e1100"), out);
        assertEquals(3, result.processed);
        assertTrue(result.late.isEmpty());
    }

    @Test
    public void theOperatorGetsTheEventTimeAsAnInstant() {
        runEvents(100, 1500, 86400000);
        assertEquals(Instant.parse("1970-01-01T00:00:01.500Z"), callTimes.get(0));
        assertEquals(Instant.parse("1970-01-02T00:00:00Z"), callTimes.get(1));
    }

    @Test
    public void anEventOlderThanTheAllowedLatenessIsLate() {
        StreamResult<String> result = runEvents(100, 1000, 899);
        assertEquals(Arrays.asList("out-e1000"), out);
        assertEquals(1, result.processed);
        assertEquals(Arrays.asList("e899"), values(result.late));
    }

    @Test
    public void anEventExactlyAtTheLimitIsOnTime() {
        StreamResult<String> result = runEvents(100, 1000, 900);
        assertEquals(Arrays.asList("out-e1000", "out-e900"), out);
        assertTrue(result.late.isEmpty());
    }

    @Test
    public void lateEventsNeverReachTheOperatorOrTheSink() {
        runEvents(100, 1000, 100, 200);
        assertEquals(Arrays.asList("e1000"), calls);
        assertEquals(Arrays.asList("out-e1000"), out);
    }

    @Test
    public void anOlderButOnTimeEventDoesNotLowerTheLimit() {
        StreamResult<String> result = runEvents(100, 1000, 950, 899);
        assertEquals(Arrays.asList("out-e1000", "out-e950"), out);
        assertEquals(Arrays.asList("e899"), values(result.late));
    }

    @Test
    public void aNewerEventRaisesTheLimit() {
        StreamResult<String> result = runEvents(100, 1000, 2000, 1899, 1900);
        assertEquals(Arrays.asList("out-e1000", "out-e2000", "out-e1900"), out);
        assertEquals(Arrays.asList("e1899"), values(result.late));
    }

    @Test
    public void aLateEventDoesNotMoveTheLimit() {
        StreamResult<String> result = runEvents(100, 1000, 800, 850, 899, 900);
        assertEquals(Arrays.asList("out-e1000", "out-e900"), out);
        assertEquals(Arrays.asList("e800", "e850", "e899"), values(result.late));
    }

    @Test
    public void zeroLatenessDropsAnythingOlderThanTheNewest() {
        StreamResult<String> result = runEvents(0, 10, 10, 9, 11, 10);
        assertEquals(Arrays.asList("out-e10", "out-e10", "out-e11"), out);
        assertEquals(Arrays.asList("e9", "e10"), values(result.late));
    }

    @Test
    public void theFirstEventIsNeverLate() {
        StreamResult<String> result = runEvents(100, -500, -700);
        assertEquals(Arrays.asList("out-e-500"), out);
        assertEquals(Arrays.asList("e-700"), values(result.late));
    }

    @Test
    public void anEmptySourceGivesAnEmptyResult() {
        StreamResult<String> result = runEvents(100);
        assertEquals(0, result.processed);
        assertTrue(result.late.isEmpty());
        assertTrue(out.isEmpty());
    }

    @Test
    public void lateEventsKeepTheirArrivalOrder() {
        StreamResult<String> result = runEvents(100, 1000, 700, 600, 800, 500);
        assertEquals(Arrays.asList("e700", "e600", "e800", "e500"), values(result.late));
    }

    @Test
    public void operatorErrorsReachTheCaller() {
        for (RuntimeException error : new RuntimeException[] {new IllegalStateException("boom"), new IllegalArgumentException("bad")}) {
            StreamJobSkeleton.Operator<String, String> failing = (value, time) -> {
                throw error;
            };
            try {
                job.runStream(source(events(1)), failing, sink, config(100));
                fail("expected the operator error");
            } catch (RuntimeException caught) {
                assertSame(error, caught);
            }
        }
    }
}
