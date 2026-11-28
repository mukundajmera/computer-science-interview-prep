import v3_optimized.CdnSimulator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * v3 test suite (main-style, like the v1/v2 tests): every v2 scenario
 * re-run against the v3 module (parity), plus tests for each v3
 * optimization: chunked large-object caching (PITFALLS #5), tombstone
 * purge with async reclaim (PITFALLS #8) and Origin Shield failover
 * (FOLLOW-UPS baseline #2).
 */
public class CdnSimulatorV3Test {

    private static class FakeClock implements java.util.function.LongSupplier {
        long now = 1_000_000L;
        public long getAsLong() { return now; }
        void advance(long millis) { now += millis; }
    }

    public static void main(String[] args) {
        // v2 parity
        testNormalHit();
        testThunderingHerdCoalescing();
        testRandomQueryBustersShareOneCacheEntry();
        testAllParamsStrippedWithoutWhitelist();
        testWhitelistedParamsDistinguishEntriesSorted();
        testCustomerIdSeparatesCacheKeys();
        testTtlExpiryTriggersRevalidation();
        testStaleOnErrorServesExpiredEntry();
        testBeyondStaleWindowPropagatesOriginError();
        testOriginErrorWithoutEntryPropagates();
        testOriginErrorReleasesInFlightMarker();
        testLruEvictionBoundsCacheSize();
        testFreshHitRefreshesLruRecency();
        testInvalidPolicyValuesRejected();
        // v3 item 1: chunked range caching
        testRangeFetchPullsOnlyCoveringChunks();
        testCachedChunksAreReusedAcrossRanges();
        testPartialChunkBoundariesAssembleExactly();
        testMissingObjectRangeReturnsNull();
        testInvalidRangesRejected();
        testShieldCoalescesChunkFillsAcrossEdges();
        // v3 item 1 hardening
        testCoalescedChunkFallsBackToOriginBytes();
        testRangeStartingPastEofReturnsNull();
        testRangeAssemblyStopsAtEof();
        // v3 item 2: tombstone purge
        testPurgeBlocksReadsImmediately();
        testPurgeInvalidatesShieldCopies();
        testPurgeStormOnUncachedPathsLeavesNoTombstones();
        testDrainDropsTombstoneWhosePayloadWasEvicted();
        testTombstonedEntryIsNeverServedStale();
        testPayloadStaysResidentUntilReclaimDrains();
        testPurgeAlsoTombstonesChunkEntries();
        testRevalidationClearsTheTombstone();
        // v3 item 3: shield failover
        testPrimaryErrorFailsOverToSecondary();
        testHealthyPrimaryNeverTouchesSecondary();
        testAllShieldsDownFallsBackToStale();
        testAllShieldsDownWithoutEntryPropagates();
        testFetchBatchFailsOverToSecondary();
        testFetchBatchAllShieldsDownPropagates();
        System.out.println("All Java CDN V3 tests passed!");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new RuntimeException(message);
        }
    }

    private static CdnSimulator.EdgeNode build(CdnSimulator.CustomerOrigin origin,
                                               CdnSimulator.OriginShield shield,
                                               long ttlMillis, long staleWindowMillis,
                                               int maxEntries,
                                               java.util.function.LongSupplier clock) {
        return new CdnSimulator.EdgeNode(shield, ttlMillis, staleWindowMillis, maxEntries, clock);
    }

    private static CdnSimulator.EdgeNode buildChunked(CdnSimulator.CustomerOrigin origin,
                                                      CdnSimulator.OriginShield shield,
                                                      int chunkSize) {
        List<CdnSimulator.OriginShield> chain = new ArrayList<>();
        chain.add(shield);
        return new CdnSimulator.EdgeNode(chain, 60000L, 300000L, 10000,
                System::currentTimeMillis, chunkSize);
    }

    // --- v2 parity -----------------------------------------------------------

    private static void testNormalHit() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/images/logo.png", "binary_data_123");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = new CdnSimulator.EdgeNode(shield);

        String result1 = edge.fetch("/images/logo.png");
        check("binary_data_123".equals(result1), "parity: first fetch returns origin data");
        check(origin.fetchCount == 1, "parity: one origin fetch");

        String result2 = edge.fetch("/images/logo.png");
        check("binary_data_123".equals(result2), "parity: second fetch returns cached data");
        check(edge.cacheHitCount == 1, "parity: one edge cache hit");
        check(origin.fetchCount == 1, "parity: origin not hit again");
    }

    private static void testThunderingHerdCoalescing() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/videos/viral.mp4", "video_data_999");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = new CdnSimulator.EdgeNode(shield);

        List<String> results = new ArrayList<>();
        edge.fetchBatch("/videos/viral.mp4", 10000, results, "default", new ArrayList<>());

        check(results.size() == 10000, "parity: all 10000 results");
        for (String res : results) {
            check("video_data_999".equals(res), "parity: every result is the video data");
        }
        check(origin.fetchCount == 1, "parity: herd coalesced to one origin fetch");
        check(shield.fetchCount == 10000, "parity: shield saw every request");
    }

    private static void testRandomQueryBustersShareOneCacheEntry() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/a", "data-a");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = new CdnSimulator.EdgeNode(shield);

        check("data-a".equals(edge.fetch("/a?cb=123")), "parity: first buster fetch");
        check("data-a".equals(edge.fetch("/a?cb=456")), "parity: second buster fetch");
        check(origin.fetchCount == 1, "parity: buster did not bypass the cache");
        check(edge.cacheHitCount == 1, "parity: second fetch was an edge hit");
    }

    private static void testAllParamsStrippedWithoutWhitelist() {
        String key1 = CdnSimulator.normalizeKey("/a?x=1&y=2", "default", new ArrayList<>());
        String key2 = CdnSimulator.normalizeKey("/a", "default", new ArrayList<>());
        check(key1.equals(key2), "parity: all params stripped");
        check("default:/a".equals(key1), "parity: normalized key shape");
    }

    private static void testWhitelistedParamsDistinguishEntriesSorted() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/a?v=1", "data-v1");
        origin.put("/a?v=2", "data-v2");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = new CdnSimulator.EdgeNode(shield);
        List<String> allowed = Arrays.asList("v");

        check("data-v1".equals(edge.fetch("/a?v=1&cb=x", "default", allowed)), "parity: v1 entry");
        check("data-v2".equals(edge.fetch("/a?v=2&cb=y", "default", allowed)), "parity: v2 entry");
        check(origin.fetchCount == 2, "parity: distinct whitelisted keys");
        check("data-v1".equals(edge.fetch("/a?cb=z&v=1", "default", allowed)), "parity: sorted params");
        check(origin.fetchCount == 2, "parity: sorted-variant was an edge hit");
    }

    private static void testCustomerIdSeparatesCacheKeys() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/a", "data-a");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = new CdnSimulator.EdgeNode(shield);

        edge.fetch("/a", "cust-1", new ArrayList<>());
        edge.fetch("/a", "cust-2", new ArrayList<>());
        check(origin.fetchCount == 1, "parity: shared shield protected the origin");
        check(shield.fetchCount == 2, "parity: two shield fills");
        check(edge.containsKey("cust-1:/a"), "parity: cust-1 entry present");
        check(edge.containsKey("cust-2:/a"), "parity: cust-2 entry present");
    }

    private static void testTtlExpiryTriggersRevalidation() {
        FakeClock clock = new FakeClock();
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/a", "data-a");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = build(origin, shield, 10000L, 100000L, 1000, clock);

        edge.fetch("/a");
        check(origin.fetchCount == 1, "parity: one origin fetch");
        clock.advance(11000L);
        edge.fetch("/a");
        check(edge.staleServedCount == 0, "parity: revalidation via shield cache, no stale");
    }

    private static void testStaleOnErrorServesExpiredEntry() {
        FakeClock clock = new FakeClock();
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/a", "data-a");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = build(origin, shield, 10000L, 100000L, 1000, clock);

        edge.fetch("/a");
        shield.clearCache();
        origin.fail = true;
        clock.advance(11000L);
        check("data-a".equals(edge.fetch("/a")), "parity: stale served on origin error");
        check(edge.staleServedCount == 1, "parity: stale counted");
    }

    private static void testBeyondStaleWindowPropagatesOriginError() {
        FakeClock clock = new FakeClock();
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/a", "data-a");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = build(origin, shield, 10000L, 100000L, 1000, clock);

        edge.fetch("/a");
        shield.clearCache();
        origin.fail = true;
        clock.advance(111000L);
        expectOriginError(() -> edge.fetch("/a"));
    }

    private static void testOriginErrorWithoutEntryPropagates() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = new CdnSimulator.EdgeNode(shield);
        origin.fail = true;
        expectOriginError(() -> edge.fetch("/missing"));
    }

    private static void testOriginErrorReleasesInFlightMarker() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/a", "data-a");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);

        origin.fail = true;
        expectOriginError(() -> shield.fetch("/a"));
        origin.fail = false;
        check("data-a".equals(shield.fetch("/a")), "parity: in-flight marker released");
    }

    private static void testLruEvictionBoundsCacheSize() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = build(origin, shield, 60000L, 300000L, 2, System::currentTimeMillis);
        for (String name : Arrays.asList("/a", "/b", "/c")) {
            origin.put(name, "data" + name);
            edge.fetch(name);
        }

        check(edge.cacheSize() == 2, "parity: cache bounded at 2");
        check(!edge.containsKey("default:/a"), "parity: oldest evicted");
        edge.fetch("/a");
        check(shield.fetchCount == 4, "parity: eviction forced a shield round-trip");
        check(origin.fetchCount == 3, "parity: shield cache still protects the origin");
    }

    private static void testFreshHitRefreshesLruRecency() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = build(origin, shield, 60000L, 300000L, 2, System::currentTimeMillis);
        origin.put("/a", "data/a");
        origin.put("/b", "data/b");
        edge.fetch("/a");
        edge.fetch("/b");
        edge.fetch("/a"); // hit: /a becomes most-recently-used
        origin.put("/c", "data/c");
        edge.fetch("/c");

        check(edge.containsKey("default:/a"), "parity: /a survives");
        check(!edge.containsKey("default:/b"), "parity: /b evicted instead");
    }

    private static void testInvalidPolicyValuesRejected() {
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(new CdnSimulator.CustomerOrigin());
        expectIllegalArgument(() -> new CdnSimulator.EdgeNode(shield, -1L, 300000L, 1000, System::currentTimeMillis));
        expectIllegalArgument(() -> new CdnSimulator.EdgeNode(shield, 60000L, -1L, 1000, System::currentTimeMillis));
        expectIllegalArgument(() -> new CdnSimulator.EdgeNode(shield, 60000L, 300000L, 0, System::currentTimeMillis));
        List<CdnSimulator.OriginShield> chain = new ArrayList<>();
        chain.add(shield);
        expectIllegalArgument(() -> new CdnSimulator.EdgeNode(chain, 60000L, 300000L, 1000, System::currentTimeMillis, 0));
        expectIllegalArgument(() -> new CdnSimulator.EdgeNode(new ArrayList<>(), 60000L, 300000L, 1000, System::currentTimeMillis, 4));
    }

    // --- v3 item 1: chunked range caching -----------------------------------

    private static void testRangeFetchPullsOnlyCoveringChunks() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/video", "0123456789AB"); // 12 bytes = 3 chunks of 4
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = buildChunked(origin, shield, 4);

        check("2345".equals(edge.fetchRange("/video", 2, 5)), "chunked: range [2,5]");
        check(origin.rangeFetchCount == 2, "chunked: only chunks 0 and 1 fetched, got " + origin.rangeFetchCount);
        check(origin.fetchCount == 0, "chunked: no monolithic fetch");
    }

    private static void testCachedChunksAreReusedAcrossRanges() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/video", "0123456789AB");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = buildChunked(origin, shield, 4);

        edge.fetchRange("/video", 2, 5); // chunks 0, 1
        check("0123456789AB".equals(edge.fetchRange("/video", 0, 11)), "chunked: full range");
        check(origin.rangeFetchCount == 3, "chunked: only chunk 2 was new");
    }

    private static void testPartialChunkBoundariesAssembleExactly() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/video", "0123456789AB");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = buildChunked(origin, shield, 4);

        check("123456789".equals(edge.fetchRange("/video", 1, 9)), "chunked: partial boundaries");
        check("5".equals(edge.fetchRange("/video", 5, 5)), "chunked: single byte");
    }

    private static void testMissingObjectRangeReturnsNull() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = buildChunked(origin, shield, 4);

        check(edge.fetchRange("/missing", 0, 3) == null, "chunked: missing object returns null");
    }

    private static void testInvalidRangesRejected() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/video", "0123456789AB");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = buildChunked(origin, shield, 4);

        expectIllegalArgument(() -> edge.fetchRange("/video", -1, 3));
        expectIllegalArgument(() -> edge.fetchRange("/video", 5, 3));
    }

    private static void testShieldCoalescesChunkFillsAcrossEdges() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/video", "0123456789AB");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edgeA = buildChunked(origin, shield, 4);
        CdnSimulator.EdgeNode edgeB = buildChunked(origin, shield, 4);

        edgeA.fetchRange("/video", 0, 3);
        edgeB.fetchRange("/video", 0, 3);
        check(origin.rangeFetchCount == 1, "chunked: shared shield coalesced the chunk fill");
    }

    // --- v3 item 2: tombstone purge ------------------------------------------

    private static void testPurgeBlocksReadsImmediately() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/a", "data-a");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = new CdnSimulator.EdgeNode(shield);
        edge.fetch("/a");

        edge.purge("/a?cb=2", "default", new ArrayList<>()); // same normalized entry
        edge.fetch("/a");
        // The purged entry was not served, and purge also invalidated
        // the shield's copy, so the revalidation went all the way to
        // the origin instead of refilling from pre-purge shield bytes.
        check(shield.fetchCount == 2, "tombstone: revalidated through the shield");
        check(origin.fetchCount == 2, "tombstone: origin revalidated after shield invalidation");
        check(edge.cacheHitCount == 0, "tombstone: neither fetch was an edge hit");
    }

    private static void testPurgeInvalidatesShieldCopies() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/video", "0123456789AB");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = buildChunked(origin, shield, 4);
        edge.fetch("/video");
        edge.fetchRange("/video", 0, 11);

        edge.purge("/video", "default", new ArrayList<>());

        // The next fetch revalidates from the origin, not the shield.
        int before = origin.fetchCount;
        edge.fetch("/video");
        check(origin.fetchCount == before + 1, "purge: shield copy invalidated, origin revalidated");
    }

    private static void testPurgeStormOnUncachedPathsLeavesNoTombstones() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = new CdnSimulator.EdgeNode(shield);
        for (int i = 0; i < 6; i++) {
            edge.purge("/never-cached-" + i, "default", new ArrayList<>());
        }
        // Nothing was resident, so nothing was tombstoned: a purge
        // storm against uncached paths cannot grow memory.
        check(!edge.isTombstoned("default:/never-cached-0"), "purge storm: no tombstone for uncached path");
        check(edge.drainReclaims().isEmpty(), "purge storm: nothing to reclaim");
    }

    private static void testDrainDropsTombstoneWhosePayloadWasEvicted() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/a", "data-a");
        origin.put("/b", "data-b");
        origin.put("/c", "data-c");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = build(origin, shield, 60000L, 300000L, 2,
                System::currentTimeMillis);
        edge.fetch("/a");
        edge.purge("/a", "default", new ArrayList<>());
        check(edge.isTombstoned("default:/a"), "tombstone: stamped for resident payload");

        // LRU-evict the tombstoned payload with newer entries.
        edge.fetch("/b");
        edge.fetch("/c");
        check(!edge.containsKey("default:/a"), "tombstone: payload evicted");

        // Drain drops the orphaned tombstone instead of leaking it.
        check(edge.drainReclaims().isEmpty(), "drain: evicted payload not reclaimed");
        check(!edge.isTombstoned("default:/a"), "drain: orphaned tombstone dropped");
    }

    private static void testCoalescedChunkFallsBackToOriginBytes() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/w", "0123456789AB");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = buildChunked(origin, shield, 4);
        // Another request is mid-fetch on chunk 0: the shield answers
        // with its COALESCED marker.
        shield.markChunkInFlight("/w", 0);

        // The edge must fall back to a direct origin range fetch and
        // return real bytes, never the marker.
        check("0123".equals(edge.fetchRange("/w", 0, 3)),
                "coalesced chunk: fallback returned origin bytes");
        check(origin.rangeFetchCount == 1, "coalesced chunk: one direct origin range fetch");
        check(edge.containsKey("default:/w#chunk-0"), "coalesced chunk: fallback bytes cached at the edge");
    }

    private static void testRangeStartingPastEofReturnsNull() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/v", "AB");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = buildChunked(origin, shield, 2);
        check(edge.fetchRange("/v", 2, 3) == null, "past EOF: null like a missing object");
        // The past-EOF chunk was not cached as an empty string.
        check(!edge.containsKey("default:/v#chunk-1"), "past EOF: empty chunk not cached");
    }

    private static void testRangeAssemblyStopsAtEof() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/v", "AB");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = buildChunked(origin, shield, 2);
        // The range extends past the object: the existing bytes are
        // returned, and the empty past-EOF chunk is skipped.
        check("AB".equals(edge.fetchRange("/v", 0, 3)), "past EOF: assembly stops at the object end");
        check("AB".equals(edge.fetchRange("/v", 0, 1)), "past EOF: edge hit on chunk 0");
        check(origin.rangeFetchCount == 2, "past EOF: chunks 0 and 1 only");
    }

    private static void testTombstonedEntryIsNeverServedStale() {
        FakeClock clock = new FakeClock();
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/a", "data-a");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = build(origin, shield, 10000L, 100000L, 1000, clock);
        edge.fetch("/a");

        edge.purge("/a", "default", new ArrayList<>());
        shield.clearCache();
        origin.fail = true;
        // Inside the stale window, but a purge means the content must
        // go away: stale-on-error must not resurrect it.
        expectOriginError(() -> edge.fetch("/a"));
    }

    private static void testPayloadStaysResidentUntilReclaimDrains() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/a", "data-a");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = new CdnSimulator.EdgeNode(shield);
        edge.fetch("/a");

        edge.purge("/a", "default", new ArrayList<>());
        // Logical delete is instant; the payload is still resident.
        check(edge.containsKey("default:/a"), "tombstone: payload still resident");
        check(edge.isTombstoned("default:/a"), "tombstone: tombstone recorded");

        List<String> reclaimed = edge.drainReclaims();
        check(reclaimed.size() == 1 && "default:/a".equals(reclaimed.get(0)),
                "tombstone: one key reclaimed");
        check(!edge.containsKey("default:/a"), "tombstone: payload reclaimed");
    }

    private static void testPurgeAlsoTombstonesChunkEntries() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/video", "0123456789AB");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = buildChunked(origin, shield, 4);
        edge.fetchRange("/video", 0, 11);
        check(origin.rangeFetchCount == 3, "tombstone: three chunks filled");

        edge.purge("/video", "default", new ArrayList<>());
        shield.clearCache();
        edge.fetchRange("/video", 0, 11);
        // No chunk was served from the edge after the purge: all three
        // were re-fetched through the shield.
        check(origin.rangeFetchCount == 6, "tombstone: chunks re-fetched after purge");
    }

    private static void testRevalidationClearsTheTombstone() {
        CdnSimulator.CustomerOrigin origin = new CdnSimulator.CustomerOrigin();
        origin.put("/a", "data-a");
        CdnSimulator.OriginShield shield = new CdnSimulator.OriginShield(origin);
        CdnSimulator.EdgeNode edge = new CdnSimulator.EdgeNode(shield);
        edge.fetch("/a");
        edge.purge("/a", "default", new ArrayList<>());

        edge.fetch("/a"); // revalidates and stores fresh
        check(!edge.isTombstoned("default:/a"), "tombstone: cleared by revalidation");
        edge.fetch("/a"); // now a plain edge hit again
        check(edge.cacheHitCount == 1, "tombstone: one edge hit after revalidation");
    }

    // --- v3 item 3: shield failover ------------------------------------------

    private static List<CdnSimulator.OriginShield> chainOf(CdnSimulator.OriginShield... shields) {
        return new ArrayList<>(Arrays.asList(shields));
    }

    private static void testPrimaryErrorFailsOverToSecondary() {
        CdnSimulator.CustomerOrigin originA = new CdnSimulator.CustomerOrigin();
        CdnSimulator.CustomerOrigin originB = new CdnSimulator.CustomerOrigin();
        originB.put("/a", "data-from-b");
        CdnSimulator.OriginShield shieldA = new CdnSimulator.OriginShield(originA);
        CdnSimulator.OriginShield shieldB = new CdnSimulator.OriginShield(originB);
        CdnSimulator.EdgeNode edge = new CdnSimulator.EdgeNode(
                chainOf(shieldA, shieldB), 60000L, 300000L, 10000, System::currentTimeMillis, 4);
        originA.fail = true;

        check("data-from-b".equals(edge.fetch("/a")), "failover: secondary served");
        check(edge.failoverCount == 1, "failover: counted");
        check(originB.fetchCount == 1, "failover: secondary origin used");
    }

    private static void testHealthyPrimaryNeverTouchesSecondary() {
        CdnSimulator.CustomerOrigin originA = new CdnSimulator.CustomerOrigin();
        CdnSimulator.CustomerOrigin originB = new CdnSimulator.CustomerOrigin();
        originA.put("/a", "data-a");
        CdnSimulator.OriginShield shieldA = new CdnSimulator.OriginShield(originA);
        CdnSimulator.OriginShield shieldB = new CdnSimulator.OriginShield(originB);
        CdnSimulator.EdgeNode edge = new CdnSimulator.EdgeNode(
                chainOf(shieldA, shieldB), 60000L, 300000L, 10000, System::currentTimeMillis, 4);

        check("data-a".equals(edge.fetch("/a")), "failover: primary served");
        check(edge.failoverCount == 0, "failover: no failover");
        check(originB.fetchCount == 0, "failover: secondary untouched");
    }

    private static void testAllShieldsDownFallsBackToStale() {
        FakeClock clock = new FakeClock();
        CdnSimulator.CustomerOrigin originA = new CdnSimulator.CustomerOrigin();
        CdnSimulator.CustomerOrigin originB = new CdnSimulator.CustomerOrigin();
        originA.put("/a", "data-a");
        CdnSimulator.OriginShield shieldA = new CdnSimulator.OriginShield(originA);
        CdnSimulator.OriginShield shieldB = new CdnSimulator.OriginShield(originB);
        CdnSimulator.EdgeNode edge = new CdnSimulator.EdgeNode(
                chainOf(shieldA, shieldB), 10000L, 100000L, 10000, clock, 4);

        edge.fetch("/a");
        originA.fail = true;
        originB.fail = true;
        // Force both shields' revalidations to reach their (failed)
        // origins instead of serving from their own caches.
        shieldA.clearCache();
        shieldB.clearCache();
        clock.advance(11000L); // past ttl, inside the stale window
        check("data-a".equals(edge.fetch("/a")), "failover: stale served after chain exhausted");
        check(edge.staleServedCount == 1, "failover: stale counted");
    }

    private static void testAllShieldsDownWithoutEntryPropagates() {
        CdnSimulator.CustomerOrigin originA = new CdnSimulator.CustomerOrigin();
        CdnSimulator.CustomerOrigin originB = new CdnSimulator.CustomerOrigin();
        CdnSimulator.OriginShield shieldA = new CdnSimulator.OriginShield(originA);
        CdnSimulator.OriginShield shieldB = new CdnSimulator.OriginShield(originB);
        CdnSimulator.EdgeNode edge = new CdnSimulator.EdgeNode(
                chainOf(shieldA, shieldB), 60000L, 300000L, 10000, System::currentTimeMillis, 4);
        originA.fail = true;
        originB.fail = true;
        expectOriginError(() -> edge.fetch("/missing"));
    }

    private static void testFetchBatchFailsOverToSecondary() {
        CdnSimulator.CustomerOrigin originA = new CdnSimulator.CustomerOrigin();
        CdnSimulator.CustomerOrigin originB = new CdnSimulator.CustomerOrigin();
        originB.put("/a", "data-from-b");
        CdnSimulator.OriginShield shieldA = new CdnSimulator.OriginShield(originA);
        CdnSimulator.OriginShield shieldB = new CdnSimulator.OriginShield(originB);
        CdnSimulator.EdgeNode edge = new CdnSimulator.EdgeNode(
                chainOf(shieldA, shieldB), 60000L, 300000L, 10000, System::currentTimeMillis, 4);
        originA.fail = true;

        List<String> results = new ArrayList<>();
        edge.fetchBatch("/a", 3, results, "default", new ArrayList<>());
        // The batch path fails over through the same chain as fetch:
        // the secondary origin served all three responses.
        check(results.size() == 3 && "data-from-b".equals(results.get(0))
                && "data-from-b".equals(results.get(2)), "batch failover: secondary served all responses");
        check(edge.failoverCount == 1, "batch failover: counted");
        check(originB.fetchCount == 1, "batch failover: one origin fetch");
    }

    private static void testFetchBatchAllShieldsDownPropagates() {
        CdnSimulator.CustomerOrigin originA = new CdnSimulator.CustomerOrigin();
        CdnSimulator.CustomerOrigin originB = new CdnSimulator.CustomerOrigin();
        CdnSimulator.OriginShield shieldA = new CdnSimulator.OriginShield(originA);
        CdnSimulator.OriginShield shieldB = new CdnSimulator.OriginShield(originB);
        CdnSimulator.EdgeNode edge = new CdnSimulator.EdgeNode(
                chainOf(shieldA, shieldB), 60000L, 300000L, 10000, System::currentTimeMillis, 4);
        originA.fail = true;
        originB.fail = true;
        expectOriginError(() -> edge.fetchBatch("/missing", 2, new ArrayList<>(),
                "default", new ArrayList<>()));
    }

    // --- harness ---------------------------------------------------------------

    private static void expectOriginError(Runnable action) {
        try {
            action.run();
        } catch (CdnSimulator.OriginError expected) {
            return;
        }
        throw new RuntimeException("Expected OriginError");
    }

    private static void expectIllegalArgument(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new RuntimeException("Expected IllegalArgumentException");
    }
}
