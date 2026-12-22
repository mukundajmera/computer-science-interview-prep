import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

public class SimpleCassandraTableTest {

    @Test
    public void testUpsertAndGetNormalCase() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        Map<String, Object> columns = new HashMap<>();
        columns.put("key", "value");
        
        boolean upserted = table.upsert("p1", 100L, columns, 1000L);
        Assertions.assertTrue(upserted);
        
        SimpleCassandraTable.Row row = table.get("p1", 100L);
        Assertions.assertNotNull(row);
        Assertions.assertEquals("p1", row.partitionKey);
        Assertions.assertEquals(100L, row.clusteringKey);
        Assertions.assertEquals("value", row.columns.get("key"));
    }

    @Test
    public void testUpsertWithInvalidInputsThrowsException() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        Map<String, Object> columns = new HashMap<>();
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            table.upsert("  ", 1L, columns, 10L);
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            table.upsert("p1", 1L, null, 10L);
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            table.upsert("p1", 1L, columns, -1L);
        });
    }

    @Test
    public void testDeleteAndTombstoneCount() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        Map<String, Object> columns = new HashMap<>();
        columns.put("a", 1);
        
        table.upsert("p1", 1L, columns, 10L);
        boolean deleted = table.delete("p1", 1L, 20L);
        
        Assertions.assertTrue(deleted);
        Assertions.assertEquals(1, table.tombstoneCount("p1"));
        Assertions.assertNull(table.get("p1", 1L));
        
        int purged = table.compact(100L, 50L);
        Assertions.assertEquals(1, purged);
        Assertions.assertEquals(0, table.tombstoneCount("p1"));
    }
}
