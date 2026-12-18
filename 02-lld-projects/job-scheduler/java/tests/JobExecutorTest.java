package v1_basic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class JobExecutorTest {

    @Test
    public void testSubmitJobAddsToQueue() {
        JobStore store = new InMemoryJobStore();
        TestClock clock = new TestClock(1000L);
        JobExecutor executor = new JobExecutor(store, clock, 10, 1);
        
        Job job = new Job("test-job", () -> {}, null, null);
        job.setStatus(JobStatus.SCHEDULED);
        job.setNextExecutionTime(1000L);
        
        executor.submit(job);
        
        Assertions.assertEquals("JobExecutor: [running=false, queue_size=1]", executor.describe());
    }

    @Test
    public void testSubmitThrowsExceptionWhenQueueFull() {
        JobStore store = new InMemoryJobStore();
        TestClock clock = new TestClock(1000L);
        // Capacity 1
        JobExecutor executor = new JobExecutor(store, clock, 1, 1);
        
        Job job1 = new Job("job1", () -> {}, null, null);
        job1.setStatus(JobStatus.SCHEDULED);
        Job job2 = new Job("job2", () -> {}, null, null);
        job2.setStatus(JobStatus.SCHEDULED);
        
        executor.submit(job1);
        
        Assertions.assertThrows(IllegalStateException.class, () -> {
            executor.submit(job2);
        });
    }

    @Test
    public void testDescribeReturnsCorrectInitialState() {
        JobStore store = new InMemoryJobStore();
        TestClock clock = new TestClock(0L);
        JobExecutor executor = new JobExecutor(store, clock, 50, 2);
        
        String description = executor.describe();
        
        Assertions.assertEquals("JobExecutor: [running=false, queue_size=0]", description);
        Assertions.assertNotNull(description);
        Assertions.assertNotEquals("", description);
    }
}
