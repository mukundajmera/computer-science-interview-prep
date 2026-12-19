import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class RetryPolicyTest {

    @Test
    public void testExecuteSuccessOnFirstAttempt() {
        RetryPolicy policy = new RetryPolicy(3, 10, 100, 2.0);
        Message msg = new Message("m1", "payload");
        
        boolean result = policy.execute(() -> {}, msg);
        
        Assertions.assertTrue(result);
        Assertions.assertEquals(0, policy.getDeadLetterQueue().size());
    }

    @Test
    public void testExecuteFailsAndAddsToDeadLetterQueue() {
        RetryPolicy policy = new RetryPolicy(0, 10, 100, 2.0);
        Message msg = new Message("m2", "payload");
        
        boolean result = policy.execute(() -> {
            throw new RuntimeException("Fail");
        }, msg);
        
        Assertions.assertFalse(result);
        List<Message> dlq = policy.getDeadLetterQueue();
        Assertions.assertEquals(1, dlq.size());
        Assertions.assertEquals("m2", dlq.get(0).getId());
    }

    @Test
    public void testExecuteBoundaryMaxRetries() {
        // Test that it retries exactly maxRetries times
        RetryPolicy policy = new RetryPolicy(1, 1, 1, 1.0);
        Message msg = new Message("m3", "payload");
        
        // Using a counter to verify execution count
        int[] counter = {0};
        boolean result = policy.execute(() -> {
            counter[0]++;
            throw new RuntimeException("Fail");
        }, msg);
        
        // Initial attempt + 1 retry = 2 total executions
        Assertions.assertFalse(result);
        Assertions.assertEquals(2, counter[0]);
        Assertions.assertEquals(1, policy.getDeadLetterQueue().size());
    }
}
