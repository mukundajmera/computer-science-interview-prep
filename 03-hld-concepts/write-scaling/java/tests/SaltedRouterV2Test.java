import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

public class SaltedRouterV2Test {
    private static List<Integer> routes(SaltedRouter r, String key, int n) {
        Integer[] out = new Integer[n];
        for (int i = 0; i < n; i++) {
            out[i] = r.route(key);
        }
        return List.of(out);
    }

    @Test
    public void fnv1aMatchesKnownValuesAndUsesUtf8Bytes() {
        assertEquals(2166136261L, SaltedRouter.fnv1a(""));
        assertEquals(3826002220L, SaltedRouter.fnv1a("a"));
        assertEquals(3876335077L, SaltedRouter.fnv1a("b"));
        assertEquals(513665217L, SaltedRouter.fnv1a("\u00e9"));
    }

    @Test
    public void coldKeyAlwaysGoesToItsBasePartition() {
        SaltedRouter r = new SaltedRouter(8, 2, 3);
        assertEquals(List.of(2, 2), routes(r, "k", 2));
        assertFalse(r.isHot("k"));
        assertEquals(List.of(2), r.readPartitions("k"));
    }

    @Test
    public void keyTurnsHotAfterTheThresholdAndSaltsRotate() {
        SaltedRouter r = new SaltedRouter(8, 2, 3);
        assertEquals(List.of(2, 2, 1, 6, 3, 1), routes(r, "k", 6));
        assertTrue(r.isHot("k"));
    }

    @Test
    public void hotKeyReadsVisitTheBaseAndEverySaltedPartitionSorted() {
        SaltedRouter r = new SaltedRouter(8, 2, 3);
        routes(r, "k", 3);
        assertEquals(List.of(1, 2, 3, 6), r.readPartitions("k"));
    }

    @Test
    public void readPartitionsHaveNoDuplicatesWhenSaltsCollide() {
        SaltedRouter r = new SaltedRouter(3, 2, 2);
        assertEquals(List.of(0, 0, 2, 0, 2, 0), routes(r, "k", 6));
        assertEquals(List.of(0, 2), r.readPartitions("k"));
    }

    @Test
    public void otherKeysAreCountedSeparately() {
        SaltedRouter r = new SaltedRouter(8, 2, 3);
        routes(r, "k", 5);
        assertTrue(r.isHot("k"));
        assertFalse(r.isHot("a"));
        assertEquals(4, r.route("a"));
        assertEquals(List.of(4), r.readPartitions("a"));
    }

    @Test
    public void readPartitionsForAnUnseenKeyDoesNotCountAsAWrite() {
        SaltedRouter r = new SaltedRouter(8, 1, 2);
        assertEquals(List.of(5), r.readPartitions("b"));
        assertFalse(r.isHot("b"));
        assertEquals(5, r.route("b"));
        assertFalse(r.isHot("b"));
    }

    @Test
    public void thresholdOfOneMakesTheSecondWriteSalted() {
        SaltedRouter r = new SaltedRouter(8, 1, 2);
        assertEquals(List.of(2, 1, 6), routes(r, "k", 3));
    }

    @Test
    public void validation() {
        Exception e = assertThrows(IllegalArgumentException.class, () -> new SaltedRouter(0, 1, 2));
        assertEquals("partitions must be positive", e.getMessage());
        e = assertThrows(IllegalArgumentException.class, () -> new SaltedRouter(1, 0, 2));
        assertEquals("hot_threshold must be positive", e.getMessage());
        e = assertThrows(IllegalArgumentException.class, () -> new SaltedRouter(1, 1, 1));
        assertEquals("salt_count must be at least 2", e.getMessage());
        assertEquals(0, new SaltedRouter(1, 1, 2).route("x"));
    }

    @Test
    public void readPartitionsAreSortedWhenHashOrderIsNot() {
        SaltedRouter r = new SaltedRouter(100, 1, 2);
        routes(r, "k", 2);
        assertEquals(List.of(10, 74, 93), r.readPartitions("k"));
        r = new SaltedRouter(32, 1, 3);
        routes(r, "k", 2);
        assertEquals(List.of(1, 10, 14, 27), r.readPartitions("k"));
    }
}
