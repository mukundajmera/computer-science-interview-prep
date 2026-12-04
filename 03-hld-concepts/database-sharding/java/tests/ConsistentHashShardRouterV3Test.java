package tests;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import v3_production.ConsistentHashShardRouter;

/**
 * Tests for the v3-production ConsistentHashShardRouter. Plain main() style
 * with explicit AssertionError checks, matching this unit's ShardingTest.
 * All configs keep replicationFactor <= healthy shard count: the java ring
 * walk terminates on wrap, but python's does not (see findings log), so the
 * under-replicated state is not exercised in either language.
 */
public final class ConsistentHashShardRouterV3Test {

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static ConsistentHashShardRouter makeRouter(int replicationFactor) {
        ConsistentHashShardRouter router =
                new ConsistentHashShardRouter(100, replicationFactor);
        router.addShard("shard-a");
        router.addShard("shard-b");
        router.addShard("shard-c");
        return router;
    }

    private static Map<String, Object> entry(String k) {
        Map<String, Object> m = new HashMap<>();
        m.put("k", k);
        return m;
    }

    public static void main(String[] args) {
        routingIsDeterministicAndConsistent();
        addDuplicateAndRemoveUnknownRaise();
        emptyRingErrorsAndReplicationList();
        replicationWritesToDistinctShardsAndReadsFailOver();
        removeShardReturnsItsDataAndMovesMinimum();
        underReplicatedRingStillTerminates();
        System.out.println("ConsistentHashShardRouterV3Test passed");
    }

    private static void routingIsDeterministicAndConsistent() {
        ConsistentHashShardRouter router = makeRouter(1);
        String first = router.getShardForKey("user-123");
        // Hardcoded expectation pins the md5-based hash itself: with the
        // test config (3 shards x 100 vnodes) "user-123" routes to shard-c
        // (byte-identical to the python pin).
        check("shard-c".equals(first), "user-123 should route to shard-c, got " + first);
        check(first.equals(router.getShardForKey("user-123")), "routing should be consistent");
        // A freshly built identical router agrees (md5, no per-process salt).
        check(first.equals(makeRouter(1).getShardForKey("user-123")),
                "routing should be deterministic across instances");
    }

    private static void addDuplicateAndRemoveUnknownRaise() {
        ConsistentHashShardRouter router = makeRouter(1);
        boolean dup = false;
        boolean unknown = false;
        try {
            router.addShard("shard-a");
        } catch (IllegalArgumentException expected) {
            dup = true;
        }
        try {
            router.removeShard("no-such-shard");
        } catch (IllegalArgumentException expected) {
            unknown = true;
        }
        check(dup, "duplicate addShard should raise IllegalArgumentException");
        check(unknown, "removing an unknown shard should raise IllegalArgumentException");
    }

    private static void emptyRingErrorsAndReplicationList() {
        ConsistentHashShardRouter router = new ConsistentHashShardRouter(10, 1);
        boolean routed = false;
        try {
            router.getShardForKey("k");
        } catch (IllegalStateException expected) {
            routed = true;
        }
        check(routed, "empty ring should raise IllegalStateException on routing");
        // Pinned as current behavior: replication lookup on an empty ring
        // returns an empty list instead of raising, and put() then raises.
        check(router.getShardsForReplication("k").isEmpty(),
                "empty ring should yield an empty replication list");
        boolean putRaised = false;
        try {
            router.put("k", entry("k"));
        } catch (IllegalStateException expected) {
            putRaised = true;
        }
        check(putRaised, "put with no healthy shards should raise IllegalStateException");
    }

    private static void replicationWritesToDistinctShardsAndReadsFailOver() {
        ConsistentHashShardRouter router = makeRouter(2);
        router.put("k", entry("k"));
        List<String> replicas = router.getShardsForReplication("k");
        check(replicas.size() == 2, "replication factor 2 should pick 2 shards");
        check(new HashSet<>(replicas).size() == 2, "replicas should be distinct shards");

        // Kill the first replica in line: reads fail over to the second.
        router.markShardUnhealthy(replicas.get(0));
        check("k".equals(router.get("k").get("k")), "read should fail over past the unhealthy replica");
        check(!router.getShardsForReplication("k").contains(replicas.get(0)),
                "unhealthy shard should be skipped for replication");
    }

    private static void underReplicatedRingStillTerminates() {
        // Java-only: with replicationFactor 3, 3 shards and 1 unhealthy, the
        // ring walk cannot fill the factor but must still terminate (the
        // wrap-guard break) and return the 2 healthy replicas. Python's walk
        // has no such guard and would hang, so this is not mirrored there.
        ConsistentHashShardRouter router = makeRouter(3);
        router.markShardUnhealthy("shard-b");
        List<String> replicas = router.getShardsForReplication("key-x");
        check(replicas.size() == 2, "should return the 2 healthy replicas, got " + replicas);
        check(!replicas.contains("shard-b"), "unhealthy shard should be skipped");
    }

    private static void removeShardReturnsItsDataAndMovesMinimum() {
        ConsistentHashShardRouter router = makeRouter(1);
        String[] keys = new String[200];
        for (int i = 0; i < keys.length; i++) {
            keys[i] = "key-" + i;
            router.put(keys[i], entry(keys[i]));
        }

        Map<String, String> before = new HashMap<>();
        int victims = 0;
        for (String key : keys) {
            String shard = router.getShardForKey(key);
            before.put(key, shard);
            if ("shard-b".equals(shard)) {
                victims++;
            }
        }

        Map<String, Map<String, Object>> moved = router.removeShard("shard-b");
        check(moved.size() == victims, "removeShard should return exactly the victim data");
        boolean again = false;
        try {
            router.removeShard("shard-b");
        } catch (IllegalArgumentException expected) {
            again = true;
        }
        check(again, "removing the same shard twice should raise");

        // Keys that were NOT on shard-b keep their shard (minimal movement).
        for (String key : keys) {
            if (!"shard-b".equals(before.get(key))) {
                check(before.get(key).equals(router.getShardForKey(key)),
                        "non-victim key should keep its shard: " + key);
            }
        }
        check(victims > 0 && victims < keys.length,
                "victims should be a proper subset, got " + victims);
    }
}
