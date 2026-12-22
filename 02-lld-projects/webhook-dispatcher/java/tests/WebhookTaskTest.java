import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Map;

public class WebhookTaskTest {

    @Test
    public void testTaskInitialization() {
        Event event = new Event("test.topic", Map.of("key", "value"));
        Subscriber sub = new Subscriber("sub1", "http://localhost", "secret", ".*");
        WebhookDispatcher dispatcher = new WebhookDispatcher(null, 1, 1, null);
        
        WebhookTask task = new WebhookTask(event, sub, dispatcher);
        
        Assertions.assertEquals(event, task.getEvent());
        Assertions.assertEquals(sub, task.getSubscriber());
        Assertions.assertEquals(0, task.getAttempt());
    }

    @Test
    public void testAttemptManagement() {
        Event event = new Event("t", Map.of());
        Subscriber sub = new Subscriber("s", "u", "s", ".*");
        WebhookDispatcher dispatcher = new WebhookDispatcher(null, 1, 1, null);
        WebhookTask task = new WebhookTask(event, sub, dispatcher);
        
        task.setAttempt(3);
        Assertions.assertEquals(3, task.getAttempt());
        
        task.resetAttempt();
        Assertions.assertEquals(0, task.getAttempt());
    }

    @Test
    public void testInvalidHmacGenerationThrowsException() {
        // Passing an invalid algorithm name or null secret would trigger issues, 
        // but since we must use existing methods, we verify the static signature logic.
        // Testing that an empty secret or null data might cause issues if not handled.
        Assertions.assertThrows(Exception.class, () -> {
            WebhookTask.generateHmacSha256(null, "data", "123");
        });
    }
}
