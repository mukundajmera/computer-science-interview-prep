package v1_basic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Arrays;
import java.util.Collections;

public class JobSchedulerTest {

    @Test
    public void testScheduleSimpleJob() {
        JobStore store = new InMemoryJobStore();
        TestClock clock = new TestClock(1000L);
        JobScheduler scheduler = new JobScheduler(store, clock, 10, 1);
        
        Job job = new Job("job1", () -> {}, null, null);
        scheduler.scheduleJob(job);
        
        Job retrieved = scheduler.getJob("job1");
        Assertions.assertNotNull(retrieved);
        Assertions.assertEquals("job1", retrieved.getId());
        Assertions.assertEquals(JobStatus.SCHEDULED, retrieved.getStatus());
    }

    @Test
    public void testScheduleJobWithMissingDependencyThrowsException() {
        JobStore store = new InMemoryJobStore();
        TestClock clock = new TestClock(1000L);
        JobScheduler scheduler = new JobScheduler(store, clock, 10, 1);
        
        Job job = new Job("job2", () -> {}, null, null, Collections.singletonList("non-existent"));
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            scheduler.scheduleJob(job);
        });
    }

    @Test
    public void testCancelJobChangesStatus() {
        JobStore store = new InMemoryJobStore();
        TestClock clock = new TestClock(1000L);
        JobScheduler scheduler = new JobScheduler(store, clock, 10, 1);
        
        Job job = new Job("job3", () -> {}, null, null);
        scheduler.scheduleJob(job);
        
        boolean cancelled = scheduler.cancelJob("job3");
        
        Assertions.assertTrue(cancelled);
        Assertions.assertEquals(JobStatus.CANCELLED, scheduler.getJob("job3").getStatus());
    }
}
