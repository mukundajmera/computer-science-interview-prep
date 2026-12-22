import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;

public class PersistentDlqTest {

    @Test
    public void testAddAndGetItems() {
        PersistentDlq dlq = new PersistentDlq(7);
        Subscriber sub = new Subscriber("id", "http://test.com", "secret", ".*");
        Event event = new Event("topic", Map.of("key", "value"));
        WebhookTask task = new WebhookTask(event, sub, null);

        dlq.add(task);
        List<WebhookTask> items = dlq.getItems();

        Assertions.assertEquals(1, items.size());
        Assertions.assertEquals(task, items.get(0));
        Assertions.assertEquals(7, dlq.getRetentionDays());
    }

    @Test
    public void testClearDlq() {
        PersistentDlq dlq = new PersistentDlq(30);
        Subscriber sub = new Subscriber("id", "http://test.com", "secret", ".*");
        Event event = new Event("topic", Map.of("a", "b"));
        WebhookTask task = new WebhookTask(event, sub, null);

        dlq.add(task);
        dlq.clear();

        Assertions.assertEquals(0, dlq.getItems().size());
    }

    @Test
    public void testEmptyDlqReturnsEmptyList() {
        PersistentDlq dlq = new PersistentDlq(1);
        
        List<WebhookTask> items = dlq.getItems();
        
        Assertions.assertNotNull(items);
        Assertions.assertEquals(0, items.size());
    }
}
