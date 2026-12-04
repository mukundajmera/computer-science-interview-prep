import dcache.v2.PartitionedCacheService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Tests for the v2-scaled PartitionedCacheService contract. The v2 track
 * defines the interface, not a concrete cache, so these tests pin the
 * contract through a recording fake. MembershipService and RingSnapshot are
 * package-private in dcache.v2, so their surfaces are pinned reflectively.
 */
public class PartitionedCacheServiceV2Test {

    static class RecordingPartitionedCache implements PartitionedCacheService {
        public final List<String> replicated = new ArrayList<>();
        public final List<String> rebalanced = new ArrayList<>();

        @Override
        public String resolveNodeForKey(String key) {
            return "node-" + key.length();
        }

        @Override
        public void replicateWrite(String key, String value, long ttlSeconds) {
            replicated.add(key + "=" + value + ":" + ttlSeconds);
        }

        @Override
        public void rebalanceRange(String tokenRange, String targetNodeId) {
            rebalanced.add(tokenRange + "->" + targetNodeId);
        }
    }

    @Test
    public void testResolveNodeForKeyIsDeterministic() {
        RecordingPartitionedCache cache = new RecordingPartitionedCache();
        assertEquals("node-4", cache.resolveNodeForKey("key1"));
        assertEquals("node-4", cache.resolveNodeForKey("key1"));
        assertEquals("node-10", cache.resolveNodeForKey("longer-key"));
    }

    @Test
    public void testReplicateWriteRecordsKeyValueAndTtl() {
        RecordingPartitionedCache cache = new RecordingPartitionedCache();
        cache.replicateWrite("key2", "val2", 120L);
        assertEquals(List.of("key2=val2:120"), cache.replicated);
    }

    @Test
    public void testRebalanceRangeRecordsRangeAndTarget() {
        RecordingPartitionedCache cache = new RecordingPartitionedCache();
        cache.rebalanceRange("0-100", "node-2");
        assertEquals(List.of("0-100->node-2"), cache.rebalanced);
    }

    @Test
    public void testRecordingFakeRoutesByKeyLength() {
        // Documents call usage of the recording fake: routing depends only on
        // key length, so an empty key routes to "node-0".
        RecordingPartitionedCache cache = new RecordingPartitionedCache();
        assertEquals("node-0", cache.resolveNodeForKey(""));
    }

    @Test
    public void testMembershipServiceDeclaresOnlyCurrentRing() throws Exception {
        // Pins the package-private MembershipService surface reflectively:
        // exactly one method, currentRing, whose return type is RingSnapshot.
        Class<?> membership = Class.forName("dcache.v2.MembershipService");
        assertEquals(1, membership.getDeclaredMethods().length);
        java.lang.reflect.Method currentRing = membership.getDeclaredMethods()[0];
        assertEquals("currentRing", currentRing.getName());
        assertEquals(Class.forName("dcache.v2.RingSnapshot"), currentRing.getReturnType());
    }

    @Test
    public void testRingSnapshotIsAnImmutableValue() throws Exception {
        // Pins the package-private RingSnapshot shape: a final class whose
        // fields are all final.
        Class<?> snapshot = Class.forName("dcache.v2.RingSnapshot");
        assertTrue(Modifier.isFinal(snapshot.getModifiers()));
        Set<String> fieldNames = new HashSet<>();
        for (Field field : snapshot.getDeclaredFields()) {
            fieldNames.add(field.getName());
            assertTrue(Modifier.isFinal(field.getModifiers()), field.getName());
        }
        assertEquals(Set.of("version", "serializedAssignments"), fieldNames);
    }
}
