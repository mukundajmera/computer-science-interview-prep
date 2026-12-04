package tests;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import v2_realistic.RangeShardRouter;

/**
 * Tests for the v2-realistic RangeShardRouter. Plain main() style with
 * explicit AssertionError checks, matching this unit's ShardingTest.
 */
public final class RangeShardRouterV2Test {

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static RangeShardRouter makeRouter() {
        RangeShardRouter router = new RangeShardRouter();
        router.addShard("shard_1", 0, 1000);
        router.addShard("shard_2", 1000, 2000);
        router.addShard("shard_3", 2000, 3000);
        return router;
    }

    private static Map<String, Object> entry(int k) {
        Map<String, Object> m = new HashMap<>();
        m.put("k", k);
        return m;
    }

    public static void main(String[] args) {
        rangeBoundariesAreStartInclusiveEndExclusive();
        uncoveredKeyRaises();
        putToUnhealthyShardRaisesButGetStillReads();
        rangeQuerySpansShardsAndIncludesUnhealthy();
        markUnknownShardIsSilentNoop();
        System.out.println("RangeShardRouterV2Test passed");
    }

    private static void rangeBoundariesAreStartInclusiveEndExclusive() {
        RangeShardRouter router = makeRouter();
        check("shard_1".equals(router.routeToShard(0).shardId), "0 should route to shard_1");
        check("shard_1".equals(router.routeToShard(999).shardId), "999 should route to shard_1");
        check("shard_2".equals(router.routeToShard(1000).shardId), "1000 should route to shard_2");
        check("shard_3".equals(router.routeToShard(2999).shardId), "2999 should route to shard_3");
    }

    private static void uncoveredKeyRaises() {
        RangeShardRouter router = makeRouter();
        boolean high = false;
        boolean low = false;
        try {
            router.routeToShard(3000);
        } catch (IllegalArgumentException expected) {
            high = true;
        }
        try {
            router.routeToShard(-1);
        } catch (IllegalArgumentException expected) {
            low = true;
        }
        check(high, "uncovered high key should raise IllegalArgumentException");
        check(low, "uncovered low key should raise IllegalArgumentException");
    }

    private static void putToUnhealthyShardRaisesButGetStillReads() {
        // Pinned as current behavior: put() is health-gated, get() is not.
        RangeShardRouter router = makeRouter();
        router.put(500, entry(500));
        router.markShardUnhealthy("shard_1");
        boolean thrown = false;
        try {
            router.put(501, entry(501));
        } catch (RuntimeException expected) {
            thrown = true;
        }
        check(thrown, "put to an unhealthy shard should raise RuntimeException");
        check(Integer.valueOf(500).equals(router.get(500).get("k")),
                "get should still read from an unhealthy shard");
        // Note: java has no markShardHealthy (python has both); an unhealthy
        // shard stays down here. See findings log.
    }

    private static void rangeQuerySpansShardsAndIncludesUnhealthy() {
        RangeShardRouter router = makeRouter();
        router.put(500, entry(500));
        router.put(1500, entry(1500));
        router.put(2500, entry(2500));
        router.markShardUnhealthy("shard_2");

        List<Map<String, Object>> results = router.rangeQuery(400, 2600);
        check(results.size() == 3, "range query should span all three shards, got " + results.size());

        // Query range boundaries are also start-inclusive, end-exclusive.
        check(router.rangeQuery(1500, 1501).size() == 1, "[1500,1501) should match one item");
        check(router.rangeQuery(1000, 1001).isEmpty(), "[1000,1001) should match nothing");
    }

    private static void markUnknownShardIsSilentNoop() {
        RangeShardRouter router = makeRouter();
        router.markShardUnhealthy("no-such-shard");
        router.put(500, entry(500));
        check(Integer.valueOf(500).equals(router.get(500).get("k")),
                "unknown-shard marks should not affect routing");
    }
}
