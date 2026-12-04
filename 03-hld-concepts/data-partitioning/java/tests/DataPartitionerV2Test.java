import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Tests for the v2-extended partitioner. The folder is compiled alone, so v1 is never involved. */
public class DataPartitionerV2Test {
    private static String messageOf(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return expected.getMessage();
        }
        return "no exception";
    }

    @Test
    @DisplayName("hash partition matches the v1 values")
    void hashMatchesV1() {
        assertEquals(6, new DataPartitioner(8).hashPartition("user-123"));
        assertEquals(7, new DataPartitioner(8).hashPartition("hot"));
        assertEquals(0, new DataPartitioner(1).hashPartition("hot"));
    }

    @Test
    @DisplayName("an unpinned key routes by its hash")
    void unpinnedRoutesByHash() {
        DataPartitioner partitioner = new DataPartitioner(8);
        assertEquals(7, partitioner.route("hot"));
        assertEquals(0, partitioner.pinnedCount());
    }

    @Test
    @DisplayName("a pinned key routes to its partition and others do not")
    void pinnedRoutes() {
        DataPartitioner partitioner = new DataPartitioner(8);
        partitioner.pin("hot", 2);
        assertEquals(2, partitioner.route("hot"));
        assertEquals(7, partitioner.hashPartition("hot"));
        assertEquals(6, partitioner.route("user-123"));
        assertEquals(1, partitioner.pinnedCount());
    }

    @Test
    @DisplayName("pin accepts the first and last partition")
    void pinBounds() {
        DataPartitioner partitioner = new DataPartitioner(8);
        partitioner.pin("a", 0);
        partitioner.pin("b", 7);
        assertEquals(0, partitioner.route("a"));
        assertEquals(7, partitioner.route("b"));
    }

    @Test
    @DisplayName("pinning again moves the key")
    void repin() {
        DataPartitioner partitioner = new DataPartitioner(8);
        partitioner.pin("hot", 2);
        partitioner.pin("hot", 4);
        assertEquals(4, partitioner.route("hot"));
        assertEquals(1, partitioner.pinnedCount());
    }

    @Test
    @DisplayName("unpin restores the hash route and reports whether it removed a pin")
    void unpin() {
        DataPartitioner partitioner = new DataPartitioner(8);
        partitioner.pin("hot", 2);
        assertTrue(partitioner.unpin("hot"));
        assertEquals(7, partitioner.route("hot"));
        assertFalse(partitioner.unpin("hot"));
        assertFalse(partitioner.unpin("never-pinned"));
        assertEquals(0, partitioner.pinnedCount());
    }

    @Test
    @DisplayName("an empty key can be pinned")
    void emptyKey() {
        DataPartitioner partitioner = new DataPartitioner(8);
        partitioner.pin("", 5);
        assertEquals(5, partitioner.route(""));
    }

    @Test
    @DisplayName("pin rejects bad arguments and changes nothing")
    void pinRejects() {
        DataPartitioner partitioner = new DataPartitioner(8);
        assertThrows(IllegalArgumentException.class, () -> partitioner.pin(null, 1));
        assertThrows(IllegalArgumentException.class, () -> partitioner.pin("k", -1));
        assertThrows(IllegalArgumentException.class, () -> partitioner.pin("k", 8));
        assertEquals(0, partitioner.pinnedCount());
    }

    @Test
    @DisplayName("route and hash reject a null key")
    void nullKey() {
        DataPartitioner partitioner = new DataPartitioner(8);
        assertThrows(IllegalArgumentException.class, () -> partitioner.route(null));
        assertThrows(IllegalArgumentException.class, () -> partitioner.hashPartition(null));
    }

    @Test
    @DisplayName("the partition count must be positive")
    void countMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new DataPartitioner(0));
        assertThrows(IllegalArgumentException.class, () -> new DataPartitioner(-1));
        assertEquals("partitionCount must be > 0", messageOf(() -> new DataPartitioner(0)));
    }

    @Test
    @DisplayName("validation messages name the bad argument")
    void validationMessages() {
        DataPartitioner partitioner = new DataPartitioner(8);
        assertEquals("key must be a string", messageOf(() -> partitioner.pin(null, 1)));
        assertEquals("partition out of range", messageOf(() -> partitioner.pin("k", 8)));
        assertEquals("partition out of range", messageOf(() -> partitioner.pin("k", -1)));
        assertEquals("key must be a string", messageOf(() -> partitioner.route(null)));
        assertEquals("key must be a string", messageOf(() -> partitioner.hashPartition(null)));
    }

    @Test
    @DisplayName("range partition still works")
    void rangeStillWorks() {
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
}
