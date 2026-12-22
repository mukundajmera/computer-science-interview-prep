package v3optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

public class SimpleDynamoTableTest {

    @Test
    public void testPutAndGetItem() {
        SimpleDynamoTable table = new SimpleDynamoTable();
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("val", 100);
        
        table.putItem("pk1", "sk1", attrs);
        SimpleDynamoTable.Item item = table.getItem("pk1", "sk1");
        
        Assertions.assertNotNull(item);
        Assertions.assertEquals("pk1", item.partitionKey);
        Assertions.assertEquals(100, item.attributes.get("val"));
    }

    @Test
    public void testQueryEmptyTableReturnsEmptyList() {
        SimpleDynamoTable table = new SimpleDynamoTable();
        List<SimpleDynamoTable.Item> results = table.query("nonexistent");
        
        Assertions.assertNotNull(results);
        Assertions.assertEquals(0, results.size());
    }

    @Test
    public void testPutItemIfFailsWhenItemExists() {
        SimpleDynamoTable table = new SimpleDynamoTable();
        Map<String, Object> attrs = new HashMap<>();
        table.putItem("pk", "sk", attrs);
        
        // expected == null means item must not exist
        boolean success = table.putItemIf("pk", "sk", attrs, null);
        
        Assertions.assertFalse(success);
    }
}
