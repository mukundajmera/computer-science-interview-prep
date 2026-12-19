import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class NotificationTest {

    @Test
    public void testNotificationInitialization() {
        Notification n = new Notification("user1", "Hello", "EMAIL", 1);
        Assertions.assertEquals("user1", n.getUserId());
        Assertions.assertEquals("Hello", n.getMessage());
        Assertions.assertEquals("EMAIL", n.getChannelType());
        Assertions.assertEquals(1, n.getPriority());
    }

    @Test
    public void testNotificationAttemptsAndRetryTime() {
        Notification n = new Notification("user1", "Msg", "SMS", 0);
        Assertions.assertEquals(0, n.getAttempts());
        n.incrementAttempts();
        Assertions.assertEquals(1, n.getAttempts());
        n.setNextRetryTime(5000L);
        Assertions.assertEquals(5000L, n.getNextRetryTime());
    }

    @Test
    public void testNotificationComparison() {
        Notification n1 = new Notification("u1", "m1", "EMAIL", 1);
        Notification n2 = new Notification("u2", "m2", "EMAIL", 2);
        
        // n1 priority 1 < n2 priority 2
        Assertions.assertTrue(n1.compareTo(n2) < 0);
        
        // Same priority, compareTo should be based on timestamp (nanoTime)
        Notification n3 = new Notification("u3", "m3", "EMAIL", 1);
        Assertions.assertTrue(n1.compareTo(n3) < 0);
    }
}
