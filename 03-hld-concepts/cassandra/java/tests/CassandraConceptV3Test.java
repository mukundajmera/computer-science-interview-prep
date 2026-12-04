import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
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
}
