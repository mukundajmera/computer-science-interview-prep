import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Tests for the v2-extended table. The folder is compiled alone, so v1 is never involved. */
public class CassandraConceptV2Test {
    private static Map<String, Object> cols(String value) {
        Map<String, Object> map = new HashMap<>();
        map.put("v", value);
        return map;
    }


    private static String messageOf(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return expected.getMessage();
        }
        return "no exception";
    }

    @Test
    @DisplayName("upsert and get return the row with its timestamp")
    void upsertAndGet() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        assertTrue(table.upsert("user-1", 1L, cols("a"), 10L));
        SimpleCassandraTable.Row row = table.get("user-1", 1L);
        assertEquals("user-1", row.partitionKey);
        assertEquals(1L, row.clusteringKey);
        assertEquals("a", row.columns.get("v"));
        assertEquals(10L, row.timestamp);
        assertNull(table.get("user-1", 2L));
        assertNull(table.get("user-2", 1L));
    }

    @Test
    @DisplayName("stored and returned columns are copies")
    void columnsAreCopies() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        Map<String, Object> columns = cols("a");
        table.upsert("user-1", 1L, columns, 10L);
        columns.put("v", "changed");
        table.get("user-1", 1L).columns.put("v", "changed too");
        assertEquals("a", table.get("user-1", 1L).columns.get("v"));
    }

    @Test
    @DisplayName("the newer write wins, equal or older writes are rejected")
    void newerWriteWins() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        table.upsert("user-1", 1L, cols("a"), 10L);
        assertTrue(table.upsert("user-1", 1L, cols("b"), 11L));
        assertFalse(table.upsert("user-1", 1L, cols("c"), 11L));
        assertFalse(table.upsert("user-1", 1L, cols("d"), 5L));
        assertEquals("b", table.get("user-1", 1L).columns.get("v"));
        assertEquals(11L, table.get("user-1", 1L).timestamp);
    }

    @Test
    @DisplayName("a delete hides the row and leaves a tombstone")
    void deleteLeavesTombstone() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        table.upsert("user-1", 1L, cols("a"), 10L);
        table.upsert("user-1", 2L, cols("b"), 10L);
        assertTrue(table.delete("user-1", 1L, 20L));
        assertNull(table.get("user-1", 1L));
        List<SimpleCassandraTable.Row> rows = table.queryPartition("user-1");
        assertEquals(1, rows.size());
        assertEquals(2L, rows.get(0).clusteringKey);
        assertEquals(1, table.partitionSize("user-1"));
        assertEquals(1, table.tombstoneCount("user-1"));
    }

    @Test
    @DisplayName("a late old write cannot bring back a deleted row, a newer one can")
    void lateOldWrite() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        table.upsert("user-1", 1L, cols("a"), 10L);
        table.delete("user-1", 1L, 20L);
        assertFalse(table.upsert("user-1", 1L, cols("stale"), 15L));
        assertFalse(table.upsert("user-1", 1L, cols("tie"), 20L));
        assertNull(table.get("user-1", 1L));
        assertTrue(table.upsert("user-1", 1L, cols("new"), 21L));
        assertEquals("new", table.get("user-1", 1L).columns.get("v"));
        assertEquals(0, table.tombstoneCount("user-1"));
    }

    @Test
    @DisplayName("a tombstone wins a timestamp tie")
    void tombstoneWinsTie() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        table.upsert("user-1", 1L, cols("a"), 10L);
        assertTrue(table.delete("user-1", 1L, 10L));
        assertNull(table.get("user-1", 1L));
    }

    @Test
    @DisplayName("an older delete does not hide a newer row")
    void olderDelete() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        table.upsert("user-1", 1L, cols("a"), 10L);
        assertFalse(table.delete("user-1", 1L, 9L));
        assertEquals("a", table.get("user-1", 1L).columns.get("v"));
        assertEquals(0, table.tombstoneCount("user-1"));
    }

    @Test
    @DisplayName("deleting a missing row still stores a tombstone")
    void deleteMissing() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        assertFalse(table.delete("user-1", 1L, 20L));
        assertEquals(1, table.tombstoneCount("user-1"));
        assertFalse(table.upsert("user-1", 1L, cols("old"), 15L));
        assertEquals(0, table.partitionSize("user-1"));
    }

    @Test
    @DisplayName("a newer delete moves the tombstone forward, an older one does not")
    void tombstoneMovesForward() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        table.upsert("user-1", 1L, cols("a"), 10L);
        assertTrue(table.delete("user-1", 1L, 20L));
        assertFalse(table.delete("user-1", 1L, 30L));
        assertFalse(table.delete("user-1", 1L, 25L));
        assertFalse(table.upsert("user-1", 1L, cols("x"), 29L));
        assertEquals(1, table.tombstoneCount("user-1"));
    }

    @Test
    @DisplayName("rows come back in clustering order and ranges are inclusive")
    void orderAndRange() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        for (long key : new long[] {30L, 10L, 20L, 40L}) {
            table.upsert("order-1", key, cols("k"), 1L);
        }
        table.delete("order-1", 20L, 2L);
        List<SimpleCassandraTable.Row> all = table.queryPartition("order-1");
        assertEquals(3, all.size());
        assertEquals(10L, all.get(0).clusteringKey);
        assertEquals(30L, all.get(1).clusteringKey);
        assertEquals(40L, all.get(2).clusteringKey);
        List<SimpleCassandraTable.Row> range = table.queryRange("order-1", 10L, 30L);
        assertEquals(2, range.size());
        assertEquals(30L, range.get(1).clusteringKey);
        assertEquals(0, table.queryRange("order-1", 11L, 29L).size());
        assertEquals(0, table.queryPartition("missing").size());
    }

    @Test
    @DisplayName("partitions are independent")
    void partitionsIndependent() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        table.upsert("a", 1L, cols("1"), 10L);
        table.upsert("b", 1L, cols("2"), 10L);
        table.delete("a", 1L, 20L);
        assertEquals("2", table.get("b", 1L).columns.get("v"));
        assertEquals(0, table.tombstoneCount("b"));
        assertEquals(0, table.tombstoneCount("missing"));
    }

    @Test
    @DisplayName("negative clustering keys and a zero timestamp are allowed")
    void negativeClusteringAndZeroTimestamp() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        assertTrue(table.upsert("p", -5L, cols("a"), 0L));
        assertTrue(table.upsert("p", 5L, cols("b"), 0L));
        assertEquals(-5L, table.queryPartition("p").get(0).clusteringKey);
        assertEquals(1, table.queryRange("p", -5L, 0L).size());
    }

    @Test
    @DisplayName("bad arguments are rejected and change nothing")
    void badArguments() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        String[] badKeys = {null, "", "  ", "\u0085", "\u00a0", "\u2003", "\t\n", "\u001c"};
        for (String key : badKeys) {
            assertThrows(IllegalArgumentException.class, () -> table.upsert(key, 1L, cols("a"), 10L));
            assertThrows(IllegalArgumentException.class, () -> table.delete(key, 1L, 10L));
        }
        assertThrows(IllegalArgumentException.class, () -> table.upsert("p", 1L, cols("a"), -1L));
        assertThrows(IllegalArgumentException.class, () -> table.delete("p", 1L, -1L));
        assertThrows(IllegalArgumentException.class, () -> table.upsert("p", 1L, null, 10L));
        assertEquals(0, table.tombstoneCount("p"));
        assertEquals(0, table.partitionSize("p"));
        assertTrue(table.upsert(" p ", 1L, cols("a"), 10L));
        assertTrue(table.upsert("z", 1L, cols("a"), 0L));
    }

    @Test
    @DisplayName("validation messages name the bad argument")
    void validationMessages() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        assertEquals("partitionKey must be a non-blank string", messageOf(() -> table.upsert("\u0085", 1L, cols("a"), 1L)));
        assertEquals("partitionKey must be a non-blank string", messageOf(() -> table.delete(null, 1L, 1L)));
        assertEquals("timestamp must not be negative", messageOf(() -> table.upsert("p", 1L, cols("a"), -1L)));
        assertEquals("columns must not be null", messageOf(() -> table.upsert("p", 1L, null, 1L)));
    }
}
