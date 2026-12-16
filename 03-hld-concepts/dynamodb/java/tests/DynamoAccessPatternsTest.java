import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.HashMap;
import java.util.Map;

public class DynamoAccessPatternsTest {

    @Test
    public void testMessageKeyGenerationNormalCase() {
        DynamoAccessPatterns patterns = new DynamoAccessPatterns();
        DynamoAccessPatterns.Key key = patterns.messageKey("123", 456L);
        
        Assertions.assertEquals("CHAT#123", key.partitionKey());
        Assertions.assertEquals("MSG#00000000000000000456", key.sortKey());
    }

    @Test
    public void testUserPreferenceKeyWithEmptyUserId() {
        DynamoAccessPatterns patterns = new DynamoAccessPatterns();
        DynamoAccessPatterns.Key key = patterns.userPreferenceKey("");
        
        Assertions.assertEquals("USER#", key.partitionKey());
        Assertions.assertNull(key.sortKey());
    }

    @Test
    public void testBuildItemRejectsNullKey() {
        DynamoAccessPatterns patterns = new DynamoAccessPatterns();
        Map<String, String> attributes = new HashMap<>();
        attributes.put("test", "value");

        Assertions.assertThrows(NullPointerException.class, () -> {
            patterns.buildItem(null, attributes);
        });
    }
}
