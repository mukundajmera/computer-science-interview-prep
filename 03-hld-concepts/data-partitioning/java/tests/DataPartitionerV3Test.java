import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Tests for the v3-optimized partitioner: salting for hot keys plus the inherited v2 rules. The folder is compiled alone, so v1 is never involved. */
public class DataPartitionerV3Test {
    private static String messageOf(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return expected.getMessage();
        }
        return "no exception";
    }

    @Test
    @DisplayName("v2 rule on v3: hash partition matches the v1 values")
    void inherited_hashMatchesV1() {
        assertEquals(6, new DataPartitioner(8).hashPartition("user-123"));
        assertEquals(7, new DataPartitioner(8).hashPartition("hot"));
        assertEquals(0, new DataPartitioner(1).hashPartition("hot"));
    }

    @Test
    @DisplayName("v2 rule on v3: an unpinned key routes by its hash")
    void inherited_unpinnedRoutesByHash() {
        DataPartitioner partitioner = new DataPartitioner(8);
        assertEquals(7, partitioner.route("hot"));
        assertEquals(0, partitioner.pinnedCount());
    }

    @Test
    @DisplayName("v2 rule on v3: a pinned key routes to its partition and others do not")
    void inherited_pinnedRoutes() {
        DataPartitioner partitioner = new DataPartitioner(8);
        partitioner.pin("hot", 2);
        assertEquals(2, partitioner.route("hot"));
        assertEquals(7, partitioner.hashPartition("hot"));
        assertEquals(6, partitioner.route("user-123"));
        assertEquals(1, partitioner.pinnedCount());
    }

    @Test
    @DisplayName("v2 rule on v3: pin accepts the first and last partition")
    void inherited_pinBounds() {
        DataPartitioner partitioner = new DataPartitioner(8);
        partitioner.pin("a", 0);
        partitioner.pin("b", 7);
        assertEquals(0, partitioner.route("a"));
        assertEquals(7, partitioner.route("b"));
    }

    @Test
    @DisplayName("v2 rule on v3: pinning again moves the key")
    void inherited_repin() {
        DataPartitioner partitioner = new DataPartitioner(8);
        partitioner.pin("hot", 2);
        partitioner.pin("hot", 4);
        assertEquals(4, partitioner.route("hot"));
        assertEquals(1, partitioner.pinnedCount());
    }

    @Test
    @DisplayName("v2 rule on v3: unpin restores the hash route and reports whether it removed a pin")
    void inherited_unpin() {
        DataPartitioner partitioner = new DataPartitioner(8);
        partitioner.pin("hot", 2);
        assertTrue(partitioner.unpin("hot"));
        assertEquals(7, partitioner.route("hot"));
        assertFalse(partitioner.unpin("hot"));
        assertFalse(partitioner.unpin("never-pinned"));
        assertEquals(0, partitioner.pinnedCount());
    }

    @Test
    @DisplayName("v2 rule on v3: an empty key can be pinned")
    void inherited_emptyKey() {
        DataPartitioner partitioner = new DataPartitioner(8);
        partitioner.pin("", 5);
        assertEquals(5, partitioner.route(""));
    }

    @Test
    @DisplayName("v2 rule on v3: pin rejects bad arguments and changes nothing")
    void inherited_pinRejects() {
        DataPartitioner partitioner = new DataPartitioner(8);
        assertThrows(IllegalArgumentException.class, () -> partitioner.pin(null, 1));
        assertThrows(IllegalArgumentException.class, () -> partitioner.pin("k", -1));
        assertThrows(IllegalArgumentException.class, () -> partitioner.pin("k", 8));
        assertEquals(0, partitioner.pinnedCount());
    }

    @Test
    @DisplayName("v2 rule on v3: route and hash reject a null key")
    void inherited_nullKey() {
        DataPartitioner partitioner = new DataPartitioner(8);
        assertThrows(IllegalArgumentException.class, () -> partitioner.route(null));
        assertThrows(IllegalArgumentException.class, () -> partitioner.hashPartition(null));
    }

    @Test
    @DisplayName("v2 rule on v3: the partition count must be positive")
    void inherited_countMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new DataPartitioner(0));
        assertThrows(IllegalArgumentException.class, () -> new DataPartitioner(-1));
        assertEquals("partitionCount must be > 0", messageOf(() -> new DataPartitioner(0)));
    }

    @Test
    @DisplayName("v2 rule on v3: validation messages name the bad argument")
    void inherited_validationMessages() {
        DataPartitioner partitioner = new DataPartitioner(8);
        assertEquals("key must be a string", messageOf(() -> partitioner.pin(null, 1)));
        assertEquals("partition out of range", messageOf(() -> partitioner.pin("k", 8)));
        assertEquals("partition out of range", messageOf(() -> partitioner.pin("k", -1)));
        assertEquals("key must be a string", messageOf(() -> partitioner.route(null)));
        assertEquals("key must be a string", messageOf(() -> partitioner.hashPartition(null)));
    }

    @Test
    @DisplayName("v2 rule on v3: range partition still works")
    void inherited_rangeStillWorks() {
        DataPartitioner partitioner = new DataPartitioner(3);
        List<DataPartitioner.IntRange> ranges = List.of(
            new DataPartitioner.IntRange(0, 99),
            new DataPartitioner.IntRange(100, 399),
            new DataPartitioner.IntRange(400, 999));
        assertEquals(0, partitioner.rangePartition(0, ranges));
        assertEquals(1, partitioner.rangePartition(100, ranges));
        assertEquals(2, partitioner.rangePartition(999, ranges));
        assertThrows(IllegalArgumentException.class, () -> partitioner.rangePartition(50, List.of()));
        assertThrows(IllegalArgumentException.class,
            () -> partitioner.rangePartition(50, List.of(new DataPartitioner.IntRange(5, 1))));
        assertThrows(IllegalArgumentException.class, () -> partitioner.rangePartition(50, List.of(
            new DataPartitioner.IntRange(0, 99), new DataPartitioner.IntRange(99, 199))));
        assertThrows(IllegalArgumentException.class, () -> partitioner.rangePartition(1200, ranges));
        assertEquals(1, partitioner.rangePartition(5, List.of(
            new DataPartitioner.IntRange(1, 1), new DataPartitioner.IntRange(5, 5))));
        assertEquals(0, partitioner.rangePartition(0, List.of(new DataPartitioner.IntRange(0, 0))));
        assertEquals("ranges must not be empty", messageOf(() -> partitioner.rangePartition(1, List.of())));
        assertEquals("ranges must not be empty", messageOf(() -> partitioner.rangePartition(1, null)));
        assertEquals("range boundaries are invalid", messageOf(() -> partitioner.rangePartition(1,
            java.util.Arrays.asList(new DataPartitioner.IntRange(0, 5), null))));
        assertEquals("range boundaries are invalid",
            messageOf(() -> partitioner.rangePartition(3, List.of(new DataPartitioner.IntRange(5, 1)))));
        assertEquals("ranges must be ordered and non-overlapping", messageOf(() -> partitioner.rangePartition(50, List.of(
            new DataPartitioner.IntRange(0, 99), new DataPartitioner.IntRange(99, 199)))));
        assertEquals("value outside configured ranges", messageOf(() -> partitioner.rangePartition(1200, ranges)));
    }

    @Test
    @DisplayName("a hot key spreads its writes over the salted sub-keys")
    void saltedWrites() {
        DataPartitioner partitioner = new DataPartitioner(8);
        partitioner.spread("hot", 4);
        int[] expected = {5, 3, 1, 7, 5, 3};
        for (int n = 0; n < expected.length; n++) {
            assertEquals(expected[n], partitioner.writePartition("hot", n));
        }
        assertEquals(1, partitioner.hotKeyCount());
    }

    @Test
    @DisplayName("a read visits every partition the sub-keys use, sorted and without repeats")
    void reads() {
        DataPartitioner partitioner = new DataPartitioner(8);
        partitioner.spread("hot", 4);
        assertEquals(Arrays.asList(1, 3, 5, 7), partitioner.readPartitions("hot"));
        partitioner.spread("hot", 2);
        assertEquals(Arrays.asList(3, 5), partitioner.readPartitions("hot"));
        DataPartitioner small = new DataPartitioner(2);
        small.spread("hot", 4);
        assertEquals(Arrays.asList(1), small.readPartitions("hot"));
    }

    @Test
    @DisplayName("read partitions are sorted even when the sub-keys hash out of order")
    void readsSortedOutOfOrder() {
        DataPartitioner partitioner = new DataPartitioner(16);
        partitioner.spread("k", 3);
        assertEquals(14, partitioner.writePartition("k", 0));
        assertEquals(8, partitioner.writePartition("k", 1));
        assertEquals(2, partitioner.writePartition("k", 2));
        assertEquals(Arrays.asList(2, 8, 14), partitioner.readPartitions("k"));
        DataPartitioner wide = new DataPartitioner(20);
        wide.spread("k", 3);
        assertEquals(Arrays.asList(8, 10, 18), wide.readPartitions("k"));
    }

    @Test
    @DisplayName("a negative salt wraps around")
    void negativeSalt() {
        DataPartitioner partitioner = new DataPartitioner(8);
        partitioner.spread("hot", 4);
        assertEquals(partitioner.writePartition("hot", 3), partitioner.writePartition("hot", -1));
        assertEquals(partitioner.writePartition("hot", 0), partitioner.writePartition("hot", -4));
        assertEquals(partitioner.writePartition("hot", 1), partitioner.writePartition("hot", Long.MIN_VALUE + 1));
        for (long salt = -20; salt <= 20; salt++) {
            long subKey = ((salt % 4) + 4) % 4;
            assertEquals(partitioner.hashPartition("hot#" + subKey), partitioner.writePartition("hot", salt));
        }
    }

    @Test
    @DisplayName("every write lands on a partition a read visits")
    void writesAreReadable() {
        DataPartitioner partitioner = new DataPartitioner(8);
        partitioner.spread("hot", 4);
        List<Integer> visited = partitioner.readPartitions("hot");
        for (long salt = -10; salt < 30; salt++) {
            assertTrue(visited.contains(partitioner.writePartition("hot", salt)));
        }
    }

    @Test
    @DisplayName("an ordinary key routes the same for every salt and reads one partition")
    void ordinaryKeys() {
        DataPartitioner partitioner = new DataPartitioner(8);
        partitioner.pin("pinned", 2);
        for (long salt : new long[] {0, 1, 99}) {
            assertEquals(6, partitioner.writePartition("user-123", salt));
            assertEquals(2, partitioner.writePartition("pinned", salt));
        }
        assertEquals(Arrays.asList(6), partitioner.readPartitions("user-123"));
        assertEquals(Arrays.asList(2), partitioner.readPartitions("pinned"));
    }

    @Test
    @DisplayName("unspread returns a key to normal routing")
    void unspread() {
        DataPartitioner partitioner = new DataPartitioner(8);
        partitioner.spread("hot", 4);
        assertTrue(partitioner.unspread("hot"));
        assertFalse(partitioner.unspread("hot"));
        assertFalse(partitioner.unspread("never-spread"));
        assertEquals(7, partitioner.writePartition("hot", 1));
        assertEquals(Arrays.asList(7), partitioner.readPartitions("hot"));
        assertEquals(0, partitioner.hotKeyCount());
    }

    @Test
    @DisplayName("respreading replaces the fan-out")
    void respread() {
        DataPartitioner partitioner = new DataPartitioner(8);
        partitioner.spread("hot", 4);
        partitioner.spread("hot", 2);
        assertEquals(1, partitioner.hotKeyCount());
        assertEquals(partitioner.writePartition("hot", 0), partitioner.writePartition("hot", 2));
    }

    @Test
    @DisplayName("a key is pinned or spread, never both")
    void pinnedOrSpread() {
        DataPartitioner partitioner = new DataPartitioner(8);
        partitioner.pin("a", 1);
        assertEquals("key is pinned", messageOf(() -> partitioner.spread("a", 2)));
        partitioner.spread("b", 2);
        assertEquals("key is spread", messageOf(() -> partitioner.pin("b", 1)));
        assertEquals(1, partitioner.pinnedCount());
        assertEquals(1, partitioner.hotKeyCount());
        partitioner.unspread("b");
        partitioner.pin("b", 1);
        assertEquals(2, partitioner.pinnedCount());
    }

    @Test
    @DisplayName("spread and write reject bad arguments and change nothing")
    void spreadRejects() {
        DataPartitioner partitioner = new DataPartitioner(8);
        assertThrows(IllegalArgumentException.class, () -> partitioner.spread(null, 2));
        assertThrows(IllegalArgumentException.class, () -> partitioner.spread("k", 1));
        assertThrows(IllegalArgumentException.class, () -> partitioner.spread("k", 0));
        assertThrows(IllegalArgumentException.class, () -> partitioner.spread("k", -3));
        assertEquals(0, partitioner.hotKeyCount());
        assertEquals("fanout must be at least 2", messageOf(() -> partitioner.spread("k", 1)));
        assertEquals("key must be a string", messageOf(() -> partitioner.spread(null, 2)));
        assertEquals("key must be a string", messageOf(() -> partitioner.writePartition(null, 1)));
        assertEquals("key must be a string", messageOf(() -> partitioner.readPartitions(null)));
    }
}
