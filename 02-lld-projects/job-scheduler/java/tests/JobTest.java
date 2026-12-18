package v1_basic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Arrays;
import java.util.List;

public class JobTest {

    @Test
    public void testJobInitializationAndGetters() {
        Runnable action = () -> System.out.println("Test");
        RetryPolicy policy = new RetryPolicy(3, 500, 1.5);
        List<String> deps = Arrays.asList("dep1", "dep2");
        
        Job job = new Job("test-job", action, "* * * * *", policy, deps);
        
        Assertions.assertEquals("test-job", job.getId());
        Assertions.assertEquals(action, job.getAction());
        Assertions.assertEquals("* * * * *", job.getCronExpression());
        Assertions.assertEquals(3, job.getRetryPolicy().getMaxRetries());
        Assertions.assertEquals(2, job.getDependencies().size());
    }

    @Test
    public void testDefaultConstructorAndEdgeCases() {
        Job job = new Job();
        
        Assertions.assertEquals("job", job.getId());
        Assertions.assertNotNull(job.getAction());
        Assertions.assertNull(job.getCronExpression());
        Assertions.assertNotNull(job.getRetryPolicy());
        Assertions.assertEquals(0, job.getRetryPolicy().getMaxRetries());
        Assertions.assertEquals(0, job.getDependencies().size());
        Assertions.assertEquals(JobStatus.CREATED, job.getStatus());
    }

    @Test
    public void testBackoffCalculation() {
        RetryPolicy policy = new RetryPolicy(5, 1000, 2.0);
        Job job = new Job("backoff-job", () -> {}, null, policy);
        
        // Initial state
        Assertions.assertEquals(0, job.getBackoffDelayMs());
        
        // After 1 failure (retryCount = 1)
        job.incrementRetryCount();
        // Delay = 1000 * 2^(1-1) = 1000
        Assertions.assertEquals(1000, job.getBackoffDelayMs());
        
        // After 2 failures (retryCount = 2)
        job.incrementRetryCount();
        // Delay = 1000 * 2^(2-1) = 2000
        Assertions.assertEquals(2000, job.getBackoffDelayMs());
    }
}
