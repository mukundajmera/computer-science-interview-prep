import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

public class JobSchedulerV2Test {
    @Test
    void triggersComputeNextFireTimes() {
        OneTimeTrigger oneTime = new OneTimeTrigger(1000L);
        assertEquals(1000L, oneTime.nextFireTime(999L));
        assertNull(oneTime.nextFireTime(1000L));
        assertFalse(oneTime.isRecurring());

        FixedIntervalTrigger interval = new FixedIntervalTrigger(100L, 50L);
        assertEquals(100L, interval.nextFireTime(0L));
        assertEquals(150L, interval.nextFireTime(100L));
        assertEquals(150L, interval.nextFireTime(125L));
        assertTrue(interval.isRecurring());
    }

    @Test
    void exponentialBackoffCapsDelays() {
        ExponentialBackoffPolicy policy = new ExponentialBackoffPolicy(2, 100L, 2.0, 250L);
        assertTrue(policy.shouldRetry(1));
        assertTrue(policy.shouldRetry(2));
        assertFalse(policy.shouldRetry(3));
        assertEquals(100L, policy.nextDelayMs(1));
        assertEquals(200L, policy.nextDelayMs(2));
        assertEquals(250L, policy.nextDelayMs(3));
    }

    @Test
    void priorityQueueOrdersByPriorityAndEnforcesCapacity() {
        PriorityJobQueue<String> queue = new PriorityJobQueue<>(2);
        assertTrue(queue.push("low", 100L, 1, "low"));
        assertTrue(queue.push("high", 100L, 10, "high"));
        assertFalse(queue.push("overflow", 100L, 5, "overflow"));

        assertEquals("high", queue.popDue(100L).jobId);
        assertEquals("low", queue.popDue(100L).jobId);
    }

    @Test
    void schedulerHandlesRetriesRecurringAndCancellation() {
        JobScheduler scheduler = new JobScheduler(2, 100, new ExponentialBackoffPolicy());
        try {
            AtomicInteger attempts = new AtomicInteger(0);
            Runnable flaky = () -> {
                if (attempts.incrementAndGet() == 1) {
                    throw new RuntimeException("transient");
                }
            };
            RetryPolicy policy = new ExponentialBackoffPolicy(2, 50L, 2.0, 500L);
            assertTrue(scheduler.schedule("flaky", flaky, new OneTimeTrigger(100L), 0, policy, 0L));
            assertEquals(1, scheduler.runDue(100L));
            assertEquals("RETRYING", scheduler.getStatus("flaky"));

            assertEquals(1, scheduler.runDue(150L));
            assertEquals("SUCCEEDED", scheduler.getStatus("flaky"));

            List<Integer> ticks = new ArrayList<>();
            scheduler.schedule("tick", () -> ticks.add(1), new FixedIntervalTrigger(100L, 50L), 0, null, 0L);
            scheduler.runDue(100L);
            scheduler.runDue(150L);
            assertEquals(2, ticks.size());
            assertTrue(scheduler.cancel("tick"));
            assertEquals("CANCELLED", scheduler.getStatus("tick"));

            Map<String, Integer> snap = scheduler.getMetrics().snapshot();
            assertEquals(2, snap.get("submitted"));
            assertEquals(1, snap.get("retried"));
            assertEquals(3, snap.get("succeeded"));
            assertEquals(1, snap.get("cancelled"));
        } finally {
            scheduler.stop();
        }
    }
}
