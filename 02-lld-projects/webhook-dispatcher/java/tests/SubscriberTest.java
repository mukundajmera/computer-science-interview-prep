import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.regex.Pattern;

public class SubscriberTest {

    @Test
    public void testSubscriberInitialization() {
        Subscriber sub = new Subscriber("sub-1", "https://api.example.com/hook", "secret123", "order\\..*");
        
        Assertions.assertEquals("sub-1", sub.getId());
        Assertions.assertEquals("https://api.example.com/hook", sub.getEndpoint());
        Assertions.assertEquals("api.example.com", sub.getHost());
        Assertions.assertEquals("order\\..*", sub.getTopicRegex().pattern());
    }

    @Test
    public void testSubscriberWithEmptyEndpoint() {
        // Edge case: endpoint is just a string that isn't a valid URI
        Subscriber sub = new Subscriber("sub-2", "invalid-endpoint", "secret", ".*");
        
        Assertions.assertEquals("invalid-endpoint", sub.getHost());
        Assertions.assertEquals("invalid-endpoint", sub.getEndpoint());
    }

    @Test
    public void testSubscriberTopicRegexMatching() {
        Subscriber sub = new Subscriber("sub-3", "http://localhost", "secret", "user\\.created");
        Pattern pattern = sub.getTopicRegex();
        
        Assertions.assertTrue(pattern.matcher("user.created").matches());
        Assertions.assertFalse(pattern.matcher("user.deleted").matches());
        Assertions.assertFalse(pattern.matcher("order.created").matches());
    }
}
