import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Tests for the v3-optimized table: compaction that purges old tombstones. */
public class CassandraConceptV3Test {
    private static Map<String, Object> cols(String value) {
        Map<String, Object> map = new HashMap<>();
        map.put("v", value);
        return map;
    }

    private static SimpleCassandraTable tableWithTombstone(long deletedAt) {
        SimpleCassandraTable table = new SimpleCassandraTable();
        table.upsert("user-1", 1L, cols("a"), 10L);
        table.delete("user-1", 1L, deletedAt);
        return table;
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
    @DisplayName("compact drops a tombstone exactly when it is gcGrace old")
    void exactBoundary() {
        SimpleCassandraTable table = tableWithTombstone(20L);
        assertEquals(0, table.compact(69L, 50L));
        assertEquals(1, table.tombstoneCount("user-1"));
        assertEquals(1, table.compact(70L, 50L));
        assertEquals(0, table.tombstoneCount("user-1"));
    }

    @Test
    @DisplayName("compact keeps young tombstones and live rows")
    void keepsYoungAndLive() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        table.upsert("user-1", 1L, cols("live"), 5L);
        table.upsert("user-1", 2L, cols("old"), 5L);
        table.upsert("user-1", 3L, cols("young"), 5L);
        table.delete("user-1", 2L, 10L);
        table.delete("user-1", 3L, 90L);
        assertEquals(1, table.compact(100L, 50L));
        assertEquals(1, table.tombstoneCount("user-1"));
        assertEquals(1, table.queryPartition("user-1").size());
        assertEquals("live", table.get("user-1", 1L).columns.get("v"));
    }

    @Test
    @DisplayName("compact counts tombstones across partitions")
    void acrossPartitions() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        for (String partition : new String[] {"a", "b", "c"}) {
            table.upsert(partition, 1L, cols("1"), 1L);
            table.delete(partition, 1L, 2L);
        }
        table.delete("d", 7L, 2L);
        assertEquals(4, table.compact(1000L, 10L));
        assertEquals(0, table.compact(1000L, 10L));
        for (String partition : new String[] {"a", "b", "c", "d"}) {
            assertEquals(0, table.tombstoneCount(partition));
        }
    }

    @Test
    @DisplayName("zero grace drops every tombstone, a future tombstone stays")
    void zeroGrace() {
        SimpleCassandraTable table = tableWithTombstone(20L);
        assertEquals(0, table.compact(19L, 0L));
        assertEquals(1, table.compact(20L, 0L));
    }

    @Test
    @DisplayName("after a purge a late old write brings the row back")
    void resurrection() {
        SimpleCassandraTable table = tableWithTombstone(20L);
        assertFalse(table.upsert("user-1", 1L, cols("stale"), 15L));
        table.compact(100L, 50L);
        assertTrue(table.upsert("user-1", 1L, cols("stale"), 15L));
        assertEquals("stale", table.get("user-1", 1L).columns.get("v"));
    }

    @Test
    @DisplayName("a tombstone that was kept still hides the late write")
    void keptTombstoneHides() {
        SimpleCassandraTable table = tableWithTombstone(20L);
        table.compact(60L, 50L);
        assertFalse(table.upsert("user-1", 1L, cols("stale"), 15L));
        assertNull(table.get("user-1", 1L));
    }

    @Test
    @DisplayName("the table keeps working after a purge and an emptied partition")
    void worksAfterPurge() {
        SimpleCassandraTable table = tableWithTombstone(20L);
        table.compact(100L, 50L);
        assertEquals(0, table.partitionSize("user-1"));
        assertTrue(table.upsert("user-1", 1L, cols("new"), 200L));
        assertTrue(table.delete("user-1", 1L, 300L));
        assertEquals(1, table.tombstoneCount("user-1"));
    }

    @Test
    @DisplayName("compact rejects negative arguments and changes nothing")
    void compactBadArguments() {
        SimpleCassandraTable table = tableWithTombstone(20L);
        assertThrows(IllegalArgumentException.class, () -> table.compact(-1L, 5L));
        assertThrows(IllegalArgumentException.class, () -> table.compact(5L, -1L));
        assertEquals(1, table.tombstoneCount("user-1"));
    }

    @Test
    @DisplayName("the v2 tombstone and validation rules still hold")
    void v2RulesHold() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        table.upsert("user-1", 1L, cols("a"), 10L);
        assertTrue(table.delete("user-1", 1L, 10L));
        assertNull(table.get("user-1", 1L));
        assertFalse(table.upsert("user-1", 1L, cols("tie"), 10L));
        assertFalse(table.delete("user-1", 2L, 5L));
        table.upsert("user-1", 3L, cols("kept"), 10L);
        assertFalse(table.delete("user-1", 3L, 9L));
        assertEquals("kept", table.get("user-1", 3L).columns.get("v"));
        assertEquals(2, table.tombstoneCount("user-1"));
        assertEquals(1, table.partitionSize("user-1"));
        for (String blank : new String[] {"\u0085", "\u00a0", "\u2003", "\t\n", "\u001c"}) {
            assertThrows(IllegalArgumentException.class, () -> table.upsert(blank, 1L, cols("a"), 1L));
        }
        assertThrows(IllegalArgumentException.class, () -> table.upsert("", 1L, cols("a"), 1L));
        assertThrows(IllegalArgumentException.class, () -> table.upsert("p", 1L, null, 1L));
        assertThrows(IllegalArgumentException.class, () -> table.delete("p", 1L, -1L));
        Map<String, Object> columns = cols("a");
        table.upsert("q", 1L, columns, 1L);
        columns.put("v", "changed");
        assertEquals("a", table.get("q", 1L).columns.get("v"));
    }

    @Test
    @DisplayName("a zero now is allowed and ranges skip tombstones")
    void zeroNowAndRanges() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        table.upsert("p", 1L, cols("1"), 0L);
        table.upsert("p", 2L, cols("2"), 0L);
        table.upsert("p", 3L, cols("3"), 0L);
        table.delete("p", 2L, 0L);
        assertEquals(1, table.compact(0L, 0L));
        assertEquals(2, table.queryRange("p", 1L, 3L).size());
        assertEquals(1, table.queryRange("p", 2L, 3L).size());
        assertEquals(3L, table.queryRange("p", 2L, 3L).get(0).clusteringKey);
        assertEquals(1, table.queryRange("p", 0L, 1L).size());
    }

    @Test
    @DisplayName("validation messages name the bad argument")
    void validationMessages() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        assertEquals("partitionKey must be a non-blank string", messageOf(() -> table.upsert("\u0085", 1L, cols("a"), 1L)));
        assertEquals("partitionKey must be a non-blank string", messageOf(() -> table.delete(null, 1L, 1L)));
        assertEquals("timestamp must not be negative", messageOf(() -> table.upsert("p", 1L, cols("a"), -1L)));
        assertEquals("columns must not be null", messageOf(() -> table.upsert("p", 1L, null, 1L)));
        assertEquals("now and gcGrace must not be negative", messageOf(() -> table.compact(-1L, 0L)));
    }

    @Test
    @DisplayName("v2 rule on v3: upsert and get return the row with its timestamp")
    void inherited_upsertAndGet() {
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
    @DisplayName("v2 rule on v3: stored and returned columns are copies")
    void inherited_columnsAreCopies() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        Map<String, Object> columns = cols("a");
        table.upsert("user-1", 1L, columns, 10L);
        columns.put("v", "changed");
        table.get("user-1", 1L).columns.put("v", "changed too");
        assertEquals("a", table.get("user-1", 1L).columns.get("v"));
    }

    @Test
    @DisplayName("v2 rule on v3: the newer write wins, equal or older writes are rejected")
    void inherited_newerWriteWins() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        table.upsert("user-1", 1L, cols("a"), 10L);
        assertTrue(table.upsert("user-1", 1L, cols("b"), 11L));
        assertFalse(table.upsert("user-1", 1L, cols("c"), 11L));
        assertFalse(table.upsert("user-1", 1L, cols("d"), 5L));
        assertEquals("b", table.get("user-1", 1L).columns.get("v"));
        assertEquals(11L, table.get("user-1", 1L).timestamp);
    }

    @Test
    @DisplayName("v2 rule on v3: a delete hides the row and leaves a tombstone")
    void inherited_deleteLeavesTombstone() {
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
    @DisplayName("v2 rule on v3: a late old write cannot bring back a deleted row, a newer one can")
    void inherited_lateOldWrite() {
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
    @DisplayName("v2 rule on v3: a tombstone wins a timestamp tie")
    void inherited_tombstoneWinsTie() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        table.upsert("user-1", 1L, cols("a"), 10L);
        assertTrue(table.delete("user-1", 1L, 10L));
        assertNull(table.get("user-1", 1L));
    }

    @Test
    @DisplayName("v2 rule on v3: an older delete does not hide a newer row")
    void inherited_olderDelete() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        table.upsert("user-1", 1L, cols("a"), 10L);
        assertFalse(table.delete("user-1", 1L, 9L));
        assertEquals("a", table.get("user-1", 1L).columns.get("v"));
        assertEquals(0, table.tombstoneCount("user-1"));
    }

    @Test
    @DisplayName("v2 rule on v3: deleting a missing row still stores a tombstone")
    void inherited_deleteMissing() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        assertFalse(table.delete("user-1", 1L, 20L));
        assertEquals(1, table.tombstoneCount("user-1"));
        assertFalse(table.upsert("user-1", 1L, cols("old"), 15L));
        assertEquals(0, table.partitionSize("user-1"));
    }

    @Test
    @DisplayName("v2 rule on v3: a newer delete moves the tombstone forward, an older one does not")
    void inherited_tombstoneMovesForward() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        table.upsert("user-1", 1L, cols("a"), 10L);
        assertTrue(table.delete("user-1", 1L, 20L));
        assertFalse(table.delete("user-1", 1L, 30L));
        assertFalse(table.delete("user-1", 1L, 25L));
        assertFalse(table.upsert("user-1", 1L, cols("x"), 29L));
        assertEquals(1, table.tombstoneCount("user-1"));
    }

    @Test
    @DisplayName("v2 rule on v3: rows come back in clustering order and ranges are inclusive")
    void inherited_orderAndRange() {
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
    @DisplayName("v2 rule on v3: partitions are independent")
    void inherited_partitionsIndependent() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        table.upsert("a", 1L, cols("1"), 10L);
        table.upsert("b", 1L, cols("2"), 10L);
        table.delete("a", 1L, 20L);
        assertEquals("2", table.get("b", 1L).columns.get("v"));
        assertEquals(0, table.tombstoneCount("b"));
        assertEquals(0, table.tombstoneCount("missing"));
    }

    @Test
    @DisplayName("v2 rule on v3: negative clustering keys and a zero timestamp are allowed")
    void inherited_negativeClusteringAndZeroTimestamp() {
        SimpleCassandraTable table = new SimpleCassandraTable();
        assertTrue(table.upsert("p", -5L, cols("a"), 0L));
        assertTrue(table.upsert("p", 5L, cols("b"), 0L));
        assertEquals(-5L, table.queryPartition("p").get(0).clusteringKey);
        assertEquals(1, table.queryRange("p", -5L, 0L).size());
    }

    @Test
    @DisplayName("v2 rule on v3: bad arguments are rejected and change nothing")
    void inherited_badArguments() {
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
}
