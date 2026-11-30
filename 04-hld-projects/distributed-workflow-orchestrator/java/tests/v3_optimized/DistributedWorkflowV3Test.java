package v3_optimized;

import org.junit.Test;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import v3_optimized.DistributedWorkflowV3.*;
import static org.junit.Assert.*;

public class DistributedWorkflowV3Test {

    private static final RetryPolicy POLICY = new RetryPolicy(4, 1000, 2.0, 5000);

    @Test
    public void backoffDelaysAreExponentialAndCapped() {
        assertEquals(1000, POLICY.delayForAttempt(1));
        assertEquals(2000, POLICY.delayForAttempt(2));
        assertEquals(4000, POLICY.delayForAttempt(3));
        assertEquals(5000, POLICY.delayForAttempt(4)); // capped at maximumIntervalMs
        assertEquals(5000, POLICY.delayForAttempt(10));
    }

    @Test
    public void failedActivityRetriesWithBackoff() {
        EventStore store = new EventStore();
        AtomicLong now = new AtomicLong(10000);
        WorkflowEngine wf = WorkflowEngine.start(store, "wf1", now::get);
        wf.scheduleActivity("t1", "charge_card");
        String outcome = wf.failActivity("t1", POLICY);
        assertEquals("RETRY_AT:12000", outcome); // attempt 1 -> delay(2) = 2000
        assertEquals(1, wf.getActivity("t1").attempts);
        assertEquals("PENDING", wf.getActivity("t1").status);
    }

    @Test
    public void retriesExhaustedFailsTerminally() {
        EventStore store = new EventStore();
        AtomicLong now = new AtomicLong(0);
        WorkflowEngine wf = WorkflowEngine.start(store, "wf1", now::get);
        wf.scheduleActivity("t1", "charge_card");
        assertEquals("RETRY_AT:2000", wf.failActivity("t1", POLICY));   // attempt 1 -> delay(2)=2000
        assertEquals("RETRY_AT:4000", wf.failActivity("t1", POLICY));   // attempt 2 -> delay(3)=4000
        assertEquals("RETRY_AT:5000", wf.failActivity("t1", POLICY));   // attempt 3 -> delay(4) capped
        assertEquals("FAILED", wf.failActivity("t1", POLICY));          // attempt 4 = maxAttempts
        assertEquals("FAILED", wf.getActivity("t1").status);
    }

    @Test
    public void resumeReplaysLogWithoutDuplicates() {
        EventStore store = new EventStore();
        AtomicLong now = new AtomicLong(0);
        WorkflowEngine wf = WorkflowEngine.start(store, "wf1", now::get);
        wf.scheduleActivity("t1", "reserve");
        wf.completeActivity("t1", "ok-1");
        int eventsBeforeCrash = wf.eventCount();
        // "crash": brand-new engine over the same durable store
        WorkflowEngine recovered = WorkflowEngine.resume(store, "wf1", now::get);
        assertEquals("COMPLETED", recovered.getActivity("t1").status);
        assertEquals("ok-1", recovered.getActivity("t1").result);
        // replayed engine re-issues its calls: no duplicate events appended
        recovered.scheduleActivity("t1", "reserve");
        recovered.completeActivity("t1", "DIFFERENT");
        assertEquals(eventsBeforeCrash, recovered.eventCount());
        assertEquals("ok-1", recovered.getActivity("t1").result);
    }

    @Test
    public void completionIsIdempotentAcrossRedelivery() {
        EventStore store = new EventStore();
        AtomicLong now = new AtomicLong(0);
        WorkflowEngine wf = WorkflowEngine.start(store, "wf1", now::get);
        wf.scheduleActivity("t1", "charge_card");
        assertEquals("r1", wf.completeActivity("t1", "r1"));
        assertEquals("r1", wf.completeActivity("t1", "r2")); // redelivery returns original
        assertEquals(3, wf.eventCount()); // start + scheduled + one completion
    }

    @Test
    public void durableTimerSurvivesRestartAndFiresOnce() {
        EventStore store = new EventStore();
        AtomicLong now = new AtomicLong(1000);
        WorkflowEngine wf = WorkflowEngine.start(store, "wf1", now::get);
        wf.startTimer("t-1", 5000);
        WorkflowEngine recovered = WorkflowEngine.resume(store, "wf1", now::get);
        assertTrue(recovered.timerIds().contains("t-1"));
        assertTrue(recovered.pollExpiredTimers(5999).isEmpty());
        List<String> fired = recovered.pollExpiredTimers(6000);
        assertEquals(1, fired.size());
        assertTrue(recovered.pollExpiredTimers(7000).isEmpty()); // no double fire
        // restart again after firing: still no re-fire
        WorkflowEngine recovered2 = WorkflowEngine.resume(store, "wf1", now::get);
        assertTrue(recovered2.pollExpiredTimers(99999).isEmpty());
    }

    @Test
    public void restartedTimerIsNotDoubleScheduled() {
        EventStore store = new EventStore();
        AtomicLong now = new AtomicLong(1000);
        WorkflowEngine wf = WorkflowEngine.start(store, "wf1", now::get);
        long fireAt = wf.startTimer("t-1", 5000);
        WorkflowEngine recovered = WorkflowEngine.resume(store, "wf1", now::get);
        assertEquals(fireAt, recovered.startTimer("t-1", 9999)); // original fire time kept
        assertEquals(1, recovered.timerIds().size());
        assertEquals(2, recovered.eventCount()); // start + one TIMER_STARTED + none extra
    }

    @Test
    public void workflowCompletionIsReplaySafe() {
        EventStore store = new EventStore();
        AtomicLong now = new AtomicLong(0);
        WorkflowEngine wf = WorkflowEngine.start(store, "wf1", now::get);
        wf.completeWorkflow();
        WorkflowEngine recovered = WorkflowEngine.resume(store, "wf1", now::get);
        assertTrue(recovered.isCompleted());
        recovered.completeWorkflow(); // no duplicate event
        assertEquals(2, recovered.eventCount());
    }
}
