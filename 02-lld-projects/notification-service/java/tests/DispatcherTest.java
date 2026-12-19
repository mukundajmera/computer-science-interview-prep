import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class DispatcherTest {

    @Test
    public void testEnqueueAndPollNotification() {
        Dispatcher dispatcher = new Dispatcher(10, 3);
        Notification notification = new Notification("user1", "hello", "EMAIL", 1);
        
        dispatcher.enqueue(notification);
        
        Assertions.assertFalse(dispatcher.isQueueEmpty(), "Queue should not be empty after enqueue");
        Notification polled = dispatcher.pollQueue();
        Assertions.assertEquals("user1", polled.getUserId());
        Assertions.assertEquals("hello", polled.getMessage());
    }

    @Test
    public void testProcessOneWithEmptyQueueReturnsFalse() {
        Dispatcher dispatcher = new Dispatcher(10, 3);
        
        boolean result = dispatcher.processOne();
        
        Assertions.assertFalse(result, "Processing an empty queue should return false");
    }

    @Test
    public void testDispatchBasedOnPreferenceEnqueuesNotifications() {
        Dispatcher dispatcher = new Dispatcher(10, 3);
        // Default preference for unknown user is EMAIL
        boolean enqueued = dispatcher.dispatchBasedOnPreference("unknown_user", "msg", "ALERT", 1);
        
        Assertions.assertTrue(enqueued, "Should enqueue notification based on default preference");
        Notification n = dispatcher.peekQueue();
        Assertions.assertNotNull(n);
        Assertions.assertEquals("EMAIL", n.getChannelType());
    }
}
