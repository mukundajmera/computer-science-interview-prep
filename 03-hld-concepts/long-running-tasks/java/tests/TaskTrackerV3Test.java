import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import v3optimized.TaskTracker;
import v3optimized.TaskTracker.TaskContext;
import v3optimized.TaskTracker.TaskInfo;
import v3optimized.TaskTracker.TaskStatus;

public class TaskTrackerV3Test {
    private final AtomicLong now = new AtomicLong(1000L);
    private final TaskTracker t = new TaskTracker(2, now::get);

    @AfterEach
    public void tearDown() {
        t.shutdown();
    }

    private static void await(CountDownLatch latch) throws InterruptedException {
        assertTrue(latch.await(3, TimeUnit.SECONDS));
    }

    private TaskInfo runToEnd(TaskTracker.TaskAction action, int retries) throws InterruptedException {
        CountDownLatch done = new CountDownLatch(1);
        String id = t.submitTask(action, info -> done.countDown(), retries);
        await(done);
        return t.getTaskInfo(id);
    }

    private TaskInfo runToEnd(TaskTracker.TaskAction action) throws InterruptedException {
        return runToEnd(action, 0);
    }

    @Test
    public void successfulTaskCompletesWithItsResult() throws Exception {
        TaskInfo info = runToEnd(ctx -> "out");
        assertEquals(TaskStatus.COMPLETED, info.getStatus());
        assertEquals("out", info.getResult());
        assertEquals(100, info.getProgress());
        assertNull(info.getError());
        assertEquals(1, info.getAttempts());
        assertNotNull(info.getTaskId());
    }

    @Test
    public void failingTaskRecordsTheError() throws Exception {
        TaskInfo info = runToEnd(ctx -> { throw new RuntimeException("boom"); });
        assertEquals(TaskStatus.FAILED, info.getStatus());
        assertEquals("boom", info.getError());
        assertNull(info.getResult());
        assertEquals(1, info.getAttempts());
    }

    @Test
    public void progressIsValidated() {
        TaskInfo info = new TaskInfo("t");
        TaskContext ctx = new TaskContext(info);
        ctx.setProgress(0);
        ctx.setProgress(100);
        assertEquals(100, info.getProgress());
        for (int bad : new int[] {-1, 101}) {
            try {
                ctx.setProgress(bad);
                fail("expected IllegalArgumentException");
            } catch (IllegalArgumentException e) {
                assertEquals(IllegalArgumentException.class, e.getClass());
                assertEquals("Progress must be between 0 and 100", e.getMessage());
            }
        }
        assertEquals(100, info.getProgress());
    }

    @Test
    public void newTaskInfoStartsQueued() {
        TaskInfo info = new TaskInfo("t");
        assertEquals("t", info.getTaskId());
        assertEquals(TaskStatus.QUEUED, info.getStatus());
        assertEquals(0, info.getProgress());
        assertNull(info.getResult());
        assertNull(info.getError());
        assertEquals(0, info.getAttempts());
        assertSame(info, new TaskContext(info).getTaskInfo());
    }

    @Test
    public void unknownTasks() {
        assertNull(t.getTaskInfo("nope"));
        assertFalse(t.cancelTask("nope"));
    }

    @Test
    public void runningTaskCanBeCancelled() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(1);
        String id = t.submitTask(ctx -> {
            started.countDown();
            Thread.sleep(10000);
            return "late";
        }, info -> done.countDown());
        await(started);
        assertEquals(TaskStatus.RUNNING, t.getTaskInfo(id).getStatus());
        assertTrue(t.cancelTask(id));
        assertEquals(TaskStatus.CANCELLED, t.getTaskInfo(id).getStatus());
        await(done);
        TaskInfo info = t.getTaskInfo(id);
        assertEquals(TaskStatus.CANCELLED, info.getStatus());
        assertNull(info.getResult());
        assertFalse(t.cancelTask(id));
    }

    @Test
    public void finishedTasksCannotBeCancelled() throws Exception {
        CountDownLatch done = new CountDownLatch(2);
        // Each action sleeps briefly so the task is still running when submitTask registers its future.
        String ok = t.submitTask(ctx -> { Thread.sleep(100); return "x"; }, info -> done.countDown());
        String bad = t.submitTask(ctx -> { Thread.sleep(100); throw new RuntimeException("x"); }, info -> done.countDown());
        await(done);
        assertFalse(t.cancelTask(ok));
        assertFalse(t.cancelTask(bad));
        assertEquals(TaskStatus.COMPLETED, t.getTaskInfo(ok).getStatus());
        assertEquals(TaskStatus.FAILED, t.getTaskInfo(bad).getStatus());
    }

    @Test
    public void cancellationIsSeenThroughStatusAfterTheInterruptIsSwallowed() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Boolean> seen = new AtomicReference<>();
        String id = t.submitTask(ctx -> {
            started.countDown();
            try {
                Thread.sleep(10000);
            } catch (InterruptedException e) {
                // swallowed on purpose: the interrupt flag is now clear
            }
            seen.set(ctx.isCancelled());
            return "x";
        }, info -> done.countDown());
        await(started);
        t.cancelTask(id);
        await(done);
        assertEquals(Boolean.TRUE, seen.get());
        // The action returned a result, but the task was cancelled, so no result is kept.
        assertEquals(TaskStatus.CANCELLED, t.getTaskInfo(id).getStatus());
        assertNull(t.getTaskInfo(id).getResult());
    }

    @Test
    public void shutdownInterruptsARunningTaskThatIsNotMarkedCancelled() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Boolean> seen = new AtomicReference<>();
        AtomicReference<Boolean> statusWasCancelled = new AtomicReference<>();
        String id = t.submitTask(ctx -> {
            started.countDown();
            while (!Thread.currentThread().isInterrupted()) {
                Thread.yield();
            }
            statusWasCancelled.set(ctx.getTaskInfo().getStatus() == TaskStatus.CANCELLED);
            seen.set(ctx.isCancelled());
            return "x";
        }, info -> done.countDown());
        await(started);
        t.shutdown();
        await(done);
        assertEquals(Boolean.FALSE, statusWasCancelled.get());
        assertEquals(Boolean.TRUE, seen.get());
        assertEquals(TaskStatus.CANCELLED, t.getTaskInfo(id).getStatus());
    }

    @Test
    public void shutdownInterruptsASleepingTaskAndItEndsCancelled() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(1);
        String id = t.submitTask(ctx -> { started.countDown(); Thread.sleep(10000); return "x"; }, info -> done.countDown());
        await(started);
        t.shutdown();
        await(done);
        assertEquals(TaskStatus.CANCELLED, t.getTaskInfo(id).getStatus());
        assertNull(t.getTaskInfo(id).getResult());
        assertNull(t.getTaskInfo(id).getError());
        assertEquals(Long.valueOf(1000L), t.getTaskInfo(id).getFinishedAt());
    }

    @Test
    public void callbackReceivesTheFinishedTaskInfoAndNullCallbackIsFine() throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<TaskInfo> got = new AtomicReference<>();
        String id = t.submitTask(ctx -> "r", info -> { got.set(info); done.countDown(); });
        await(done);
        assertSame(t.getTaskInfo(id), got.get());
        assertEquals(TaskStatus.COMPLETED, got.get().getStatus());
        String id2 = t.submitTask(ctx -> "r", null);
        for (int i = 0; i < 500 && t.getTaskInfo(id2).getStatus() != TaskStatus.COMPLETED; i++) {
            Thread.sleep(10);
        }
        assertEquals(TaskStatus.COMPLETED, t.getTaskInfo(id2).getStatus());
    }

    @Test
    public void taskWithNoRetriesRunsOnce() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        TaskInfo info = runToEnd(ctx -> { calls.incrementAndGet(); throw new RuntimeException("boom"); }, 0);
        assertEquals(1, calls.get());
        assertEquals(1, info.getAttempts());
        assertEquals(TaskStatus.FAILED, info.getStatus());
    }

    @Test
    public void failingTaskIsRetriedUntilItSucceeds() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        List<Integer> progressAtStart = Collections.synchronizedList(new ArrayList<>());
        TaskInfo info = runToEnd(ctx -> {
            progressAtStart.add(ctx.getTaskInfo().getProgress());
            ctx.setProgress(60);
            if (calls.incrementAndGet() < 3) {
                throw new RuntimeException("flaky " + calls.get());
            }
            return "ok";
        }, 2);
        assertEquals(TaskStatus.COMPLETED, info.getStatus());
        assertEquals("ok", info.getResult());
        assertEquals(3, info.getAttempts());
        assertNull(info.getError());
        assertEquals(100, info.getProgress());
        assertEquals(java.util.Arrays.asList(0, 0, 0), progressAtStart);
    }

    @Test
    public void taskFailsWhenTheLastRetryFails() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        TaskInfo info = runToEnd(ctx -> { throw new RuntimeException("boom " + calls.incrementAndGet()); }, 2);
        assertEquals(TaskStatus.FAILED, info.getStatus());
        assertEquals("boom 3", info.getError());
        assertEquals(3, info.getAttempts());
        assertEquals(3, calls.get());
    }

    @Test
    public void cancelledTaskIsNotRetried() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(1);
        AtomicInteger calls = new AtomicInteger();
        String id = t.submitTask(ctx -> {
            calls.incrementAndGet();
            started.countDown();
            Thread.sleep(10000);
            return "x";
        }, info -> done.countDown(), 5);
        await(started);
        t.cancelTask(id);
        await(done);
        assertEquals(1, calls.get());
        assertEquals(1, t.getTaskInfo(id).getAttempts());
        assertEquals(TaskStatus.CANCELLED, t.getTaskInfo(id).getStatus());
    }

    @Test
    public void aTaskCancelledByStatusAloneIsNotRetried() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(1);
        AtomicInteger calls = new AtomicInteger();
        String id = t.submitTask(ctx -> {
            calls.incrementAndGet();
            started.countDown();
            try {
                release.await();
            } catch (InterruptedException e) {
                // swallowed on purpose: only the status says cancelled now
            }
            throw new RuntimeException("late failure");
        }, info -> done.countDown(), 5);
        await(started);
        t.cancelTask(id);
        await(done);
        assertEquals(1, calls.get());
        assertEquals(1, t.getTaskInfo(id).getAttempts());
    }

    @Test
    public void negativeRetriesAreRejected() {
        try {
            t.submitTask(ctx -> "x", null, -1);
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("maxRetries must be >= 0", e.getMessage());
        }
    }

    private TaskInfo info(String id) {
        return t.getTaskInfo(id);
    }

    @Test
    public void finishedTasksAreStampedWithTheClock() throws Exception {
        assertNull(new TaskInfo("t").getFinishedAt());
        now.set(1005L);
        assertEquals(Long.valueOf(1005L), runToEnd(ctx -> "x").getFinishedAt());
        now.set(1007L);
        assertEquals(Long.valueOf(1007L), runToEnd(ctx -> { throw new RuntimeException("x"); }).getFinishedAt());
    }

    @Test
    public void cancelledTaskIsStampedWhenCancelled() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(1);
        String id = t.submitTask(ctx -> { started.countDown(); Thread.sleep(10000); return "x"; }, i -> done.countDown());
        await(started);
        now.set(1003L);
        t.cancelTask(id);
        assertEquals(Long.valueOf(1003L), info(id).getFinishedAt());
        await(done);
    }

    @Test
    public void runningTaskHasNoFinishTimeAndIsNeverPurged() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        String id = t.submitTask(ctx -> { started.countDown(); release.await(); return "x"; }, null);
        await(started);
        now.set(9999L);
        assertNull(info(id).getFinishedAt());
        assertEquals(0, t.purgeFinished(0L));
        assertNotNull(info(id));
        release.countDown();
    }

    @Test
    public void purgeRemovesOnlyTasksFinishedMoreThanTheAgeAgo() throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        String oldId = t.submitTask(ctx -> "old", i -> done.countDown());
        await(done);
        now.set(1060L);
        CountDownLatch done2 = new CountDownLatch(1);
        String newId = t.submitTask(ctx -> "new", i -> done2.countDown());
        await(done2);
        now.set(1100L);
        assertEquals(0, t.purgeFinished(100L));
        now.set(1101L);
        assertEquals(1, t.purgeFinished(100L));
        assertNull(info(oldId));
        assertEquals("new", info(newId).getResult());
        assertEquals(0, t.purgeFinished(100L));
    }

    @Test
    public void purgeRemovesFailedTasksToo() throws Exception {
        TaskInfo failed = runToEnd(ctx -> { throw new RuntimeException("x"); });
        now.set(2000L);
        assertEquals(1, t.purgeFinished(10L));
        assertNull(info(failed.getTaskId()));
    }

    @Test
    public void defaultClockIsTheSystemClock() throws Exception {
        TaskTracker real = new TaskTracker(1);
        try {
            CountDownLatch done = new CountDownLatch(1);
            long before = System.currentTimeMillis();
            String id = real.submitTask(ctx -> "x", i -> done.countDown());
            await(done);
            long after = System.currentTimeMillis();
            long stamp = real.getTaskInfo(id).getFinishedAt();
            assertTrue(stamp >= before && stamp <= after);
        } finally {
            real.shutdown();
        }
    }

    @Test
    public void twoArgSubmitDoesNotRetryAFailingAction() throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        String id = t.submitTask(ctx -> { throw new RuntimeException("once"); }, info -> done.countDown());
        await(done);
        TaskInfo info = t.getTaskInfo(id);
        assertEquals(TaskStatus.FAILED, info.getStatus());
        assertEquals(1, info.getAttempts());
        assertEquals("once", info.getError());
    }
}
