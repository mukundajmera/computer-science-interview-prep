import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tests for CDN v3 Production: the ProductionCDN track. The unmarked
 * CdnTest covers cache-control parsing, no-cache, metrics and wildcard
 * purge happy paths; this marker-named suite pins edge-only metrics,
 * no-store accounting, stale-while-revalidate (including tiered
 * stale-stacking), parsing quirks and purge reporting. Plain main()
 * style to match the unit's existing test framework. Every CDN
 * instance is shut down.
 */
public class ProductionCDNV3Test {

    public static void main(String[] args) throws Exception {
        metricsCountEdgeRequestsOnly();
        noStoreBypassesCacheAndHitMissMetrics();
        noCacheOnFreshEntryRecordsAMiss();
        staleEntryIsServedWhileRevalidating();
        defaultMaxAgeIs3600();
        malformedMaxAgeThrows();
        directiveMatchingIsCaseSensitive();
        maxAgeParsingMatchesSubstrings();
        v3RoutingAddsWestAndAsiaSouth();
        purgeReportsAllNodesEvenWithoutMatches();
        warmCacheWarmsEveryEdgeOnce();
        System.out.println("ProductionCDNV3Test: all tests passed.");
    }

    private static void assertEquals(Object expected, Object actual) {
        if (expected == null && actual == null) return;
        if (expected != null && expected.equals(actual)) return;
        throw new AssertionError("Expected " + expected + " but got " + actual);
    }

    private static void assertTrue(boolean condition, String what) {
        if (!condition) throw new AssertionError("Expected true: " + what);
    }

    private static void assertFalse(boolean condition, String what) {
        if (condition) throw new AssertionError("Expected false: " + what);
    }

    private static Map<String, String> headers(String cc) {
        Map<String, String> h = new HashMap<>();
        h.put("Cache-Control", cc);
        return h;
    }

    static void metricsCountEdgeRequestsOnly() {
        // hits/misses are recorded only on edge nodes (parent != null);
        // shield traffic is invisible to the metrics
        ProductionCDN cdn = new ProductionCDN(url -> "c");
        cdn.fetch("japan", "/a", new HashMap<>());   // asia-east miss (shield miss not counted)
        cdn.fetch("germany", "/a", new HashMap<>()); // eu-west miss (shield hit not counted)
        cdn.fetch("japan", "/a", new HashMap<>());   // asia-east hit
        String m = cdn.getMetrics().toString();
        assertTrue(m.contains("Hits=1"), m);
        assertTrue(m.contains("Misses=2"), m);
        assertEquals(100.0 / 3, cdn.getMetrics().getHitRate());
        cdn.shutdown();
    }

    static void noStoreBypassesCacheAndHitMissMetrics() {
        AtomicInteger calls = new AtomicInteger();
        ProductionCDN cdn = new ProductionCDN(url -> { calls.incrementAndGet(); return "c"; });
        Map<String, String> h = headers("no-store");
        cdn.fetch("japan", "/a", h);
        cdn.fetch("japan", "/a", h);
        assertEquals(2, calls.get()); // never cached
        String m = cdn.getMetrics().toString();
        assertTrue(m.contains("Hits=0"), m);
        assertTrue(m.contains("Misses=0"), m);
        cdn.shutdown();
    }

    static void noCacheOnFreshEntryRecordsAMiss() {
        AtomicInteger calls = new AtomicInteger();
        ProductionCDN cdn = new ProductionCDN(url -> { calls.incrementAndGet(); return "c"; });
        cdn.fetch("japan", "/a", new HashMap<>());
        cdn.fetch("japan", "/a", headers("no-cache"));
        assertEquals(2, calls.get());
        assertTrue(cdn.getMetrics().toString().contains("Misses=2"), cdn.getMetrics().toString());
        cdn.shutdown();
    }

    static void staleEntryIsServedWhileRevalidating() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        ProductionCDN cdn = new ProductionCDN(url -> {
            int n = calls.incrementAndGet();
            return "v" + n;
        });
        Map<String, String> h = headers("max-age=0, stale-while-revalidate=60");
        ProductionCDN.CdnResponse cold = cdn.fetch("japan", "/a", h);
        assertEquals("v1", cold.content);
        assertFalse(cold.cacheHit, "cold fetch is a miss");
        // max-age 0 makes the entry stale immediately; the next fetch
        // serves the stale copy and revalidates in the background
        ProductionCDN.CdnResponse stale = cdn.fetch("japan", "/a", h);
        assertTrue(stale.cacheHit, "stale fetch is a hit");
        assertEquals("asia-east (stale)", stale.source);
        assertEquals("v1", stale.content);
        long deadline = System.currentTimeMillis() + 5000;
        while (calls.get() < 2 && System.currentTimeMillis() < deadline) Thread.sleep(50);
        assertEquals(2, calls.get());
        // stale-stacking: the edge revalidated from the shield's stale
        // copy before the shield refreshed, so the edge still serves v1
        ProductionCDN.CdnResponse stillStale = cdn.fetch("japan", "/a", h);
        assertEquals("v1", stillStale.content);
        // the edge converges to v2 on a later cycle
        String content = null;
        deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            content = cdn.fetch("japan", "/a", h).content;
            if ("v2".equals(content)) break;
            Thread.sleep(50);
        }
        assertEquals("v2", content);
        cdn.shutdown();
    }

    static void defaultMaxAgeIs3600() {
        assertEquals(3600, ProductionCDN.CacheControl.parse(null).maxAgeSeconds);
        assertEquals(3600, ProductionCDN.CacheControl.parse("no-cache").maxAgeSeconds);
    }

    static void malformedMaxAgeThrows() {
        // java parses with Integer.parseInt and throws; python falls
        // back to the default (pinned there, logged finding)
        try {
            ProductionCDN.CacheControl.parse("max-age=abc");
            throw new AssertionError("expected NumberFormatException");
        } catch (NumberFormatException expected) {
            // pinned current behavior
        }
    }

    static void directiveMatchingIsCaseSensitive() {
        // "No-Cache" is NOT honored; real CDNs parse case-insensitively.
        // pinned as current behavior in both languages
        assertFalse(ProductionCDN.CacheControl.parse("No-Cache").noCache, "No-Cache honored");
    }

    static void maxAgeParsingMatchesSubstrings() {
        // current behavior: the split-based parse also fires inside
        // "smax-age="; pinned as observed (python's regex matches too)
        assertEquals(300, ProductionCDN.CacheControl.parse("smax-age=300").maxAgeSeconds);
    }

    static void v3RoutingAddsWestAndAsiaSouth() {
        ProductionCDN cdn = new ProductionCDN(url -> "c");
        assertEquals("us-west", cdn.fetch("west", "/r", new HashMap<>()).servedByEdge);
        assertEquals("asia-south", cdn.fetch("india", "/r", new HashMap<>()).servedByEdge);
        // java v3 does not lowercase the region (python v3 does)
        assertEquals("us-east", cdn.fetch("INDIA", "/r", new HashMap<>()).servedByEdge);
        cdn.shutdown();
    }

    static void purgeReportsAllNodesEvenWithoutMatches() throws Exception {
        ProductionCDN cdn = new ProductionCDN(url -> "c");
        ProductionCDN.PurgeResult result = cdn.purge("/nothing-matches-*").get();
        assertEquals(7, result.nodesAffected); // 6 edges + shield
        assertTrue(cdn.getMetrics().toString().contains("Purges=1"), cdn.getMetrics().toString());
        cdn.shutdown();
    }

    static void warmCacheWarmsEveryEdgeOnce() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        ProductionCDN cdn = new ProductionCDN(url -> { calls.incrementAndGet(); return "c"; });
        cdn.warmCache("/asset.js").get();
        assertEquals(1, calls.get()); // shield fetches once for all edges
        assertTrue(cdn.fetch("japan", "/asset.js", new HashMap<>()).cacheHit, "japan warm");
        assertTrue(cdn.fetch("india", "/asset.js", new HashMap<>()).cacheHit, "india warm");
        cdn.shutdown();
    }
}
