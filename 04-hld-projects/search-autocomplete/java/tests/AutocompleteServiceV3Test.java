import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class AutocompleteServiceV3Test {

    // Fixed timestamps keep the sliding-window math deterministic.
    // bucketSeconds=60, windowBuckets=5 -> window covers buckets
    // (now/60 - 4) .. (now/60). 0 is bucket 0; 1000 is bucket 16;
    // 1301 is bucket 21, whose window starts at bucket 17.
    private static final long T_OLD = 0L;
    private static final long T_NOW = 1000L;
    private static final long T_EXPIRED = 1301L;

    private Set<String> profanityBlacklist;

    @BeforeEach
    public void setUp() {
        profanityBlacklist = new HashSet<>(Arrays.asList("badword", "profane"));
    }

    // ------------------------------------------------------------------
    // v1/v2 parity tests: same scenarios as AutocompleteServiceV2Test,
    // run against v3.
    // ------------------------------------------------------------------

    @Test
    public void testTop5SuggestionsRankedByFrequency() {
        AutocompleteServiceV3 service = new AutocompleteServiceV3(profanityBlacklist);
        QueryAggregatorV3 aggregator = new QueryAggregatorV3(60L, 5);

        aggregator.addQuery("apple", T_NOW);
        aggregator.addQuery("apple", T_NOW);
        aggregator.addQuery("apple", T_NOW); // 3

        aggregator.addQuery("app", T_NOW);
        aggregator.addQuery("app", T_NOW);
        aggregator.addQuery("app", T_NOW);
        aggregator.addQuery("app", T_NOW); // 4

        aggregator.addQuery("application", T_NOW);
        aggregator.addQuery("application", T_NOW); // 2

        aggregator.addQuery("append", T_NOW); // 1
        aggregator.addQuery("appreciate", T_NOW); // 1
        aggregator.addQuery("apply", T_NOW); // 1
        aggregator.addQuery("apt", T_NOW); // 1 (different prefix)

        service.rebuildTrie(aggregator.getAggregatedFrequencies());

        List<String> suggestions = service.getSuggestions("app");
        assertEquals(5, suggestions.size());
        assertEquals("app", suggestions.get(0));
        assertEquals("apple", suggestions.get(1));
        assertEquals("application", suggestions.get(2));
    }

    @Test
    public void testPrefixLengthCapping() {
        AutocompleteServiceV3 service = new AutocompleteServiceV3(profanityBlacklist);
        Map<String, Long> frequencies = new HashMap<>();

        String longPrefix = "a".repeat(50);
        String veryLongQuery = "a".repeat(60);
        frequencies.put(veryLongQuery, 10L);

        service.rebuildTrie(frequencies);

        List<String> suggestions = service.getSuggestions(longPrefix);
        assertEquals(1, suggestions.size());
        assertEquals(veryLongQuery, suggestions.get(0));

        List<String> suggestionsOverLimit = service.getSuggestions("a".repeat(70));
        assertEquals(1, suggestionsOverLimit.size());
        assertEquals(veryLongQuery, suggestionsOverLimit.get(0));
    }

    @Test
    public void testProfanityBlacklistFiltering() {
        AutocompleteServiceV3 service = new AutocompleteServiceV3(profanityBlacklist);
        Map<String, Long> frequencies = new HashMap<>();

        frequencies.put("goodword", 10L);
        frequencies.put("badword", 20L);
        frequencies.put("profane language", 5L);
        frequencies.put("proper language", 15L);

        service.rebuildTrie(frequencies);

        List<String> suggestions = service.getSuggestions("pro");
        assertEquals(1, suggestions.size());
        assertEquals("proper language", suggestions.get(0));

        List<String> badSuggestions = service.getSuggestions("bad");
        assertEquals(0, badSuggestions.size());
    }

    @Test
    public void testBatchFrequencyAggregationSwap() {
        AutocompleteServiceV3 service = new AutocompleteServiceV3(profanityBlacklist);

        Map<String, Long> freq1 = new HashMap<>();
        freq1.put("test", 10L);
        service.rebuildTrie(freq1);

        assertEquals(1, service.getSuggestions("te").size());
        assertEquals("test", service.getSuggestions("te").get(0));

        Map<String, Long> freq2 = new HashMap<>();
        freq2.put("tester", 20L);
        service.rebuildTrie(freq2); // Atomic swap

        List<String> suggestions = service.getSuggestions("te");
        assertEquals(1, suggestions.size());
        assertEquals("tester", suggestions.get(0));
    }

    @Test
    public void testEmptyAndUnknownPrefixHandling() {
        AutocompleteServiceV3 service = new AutocompleteServiceV3(profanityBlacklist);
        Map<String, Long> frequencies = new HashMap<>();
        frequencies.put("hello", 10L);
        service.rebuildTrie(frequencies);

        assertTrue(service.getSuggestions("").isEmpty());
        assertTrue(service.getSuggestions(null).isEmpty());
        assertTrue(service.getSuggestions("unknown").isEmpty());
    }

    @Test
    public void testTrendingQueryOvertakesBatchLeader() {
        AutocompleteServiceV3 service = new AutocompleteServiceV3(profanityBlacklist);
        QueryAggregatorV3 aggregator = service.getAggregator();

        for (int i = 0; i < 20; i++) {
            aggregator.addQuery("apple", T_OLD);
        }
        for (int i = 0; i < 5; i++) {
            aggregator.addQuery("applestore", T_OLD);
        }
        for (int i = 0; i < 3; i++) {
            aggregator.addQuery("applestore", T_NOW);
        }

        service.rebuildTrie(aggregator.getAggregatedFrequencies());

        // Batch view: apple 20 beats applestore 8.
        List<String> plain = service.getSuggestions("app");
        assertEquals("apple", plain.get(0));

        // Blended at T_NOW: apple = 20 + 50*0 = 20;
        // applestore = 8 + 50*3 = 158 -> trending spike wins.
        List<String> blended = service.getBlendedSuggestions("app", T_NOW, null);
        assertEquals("applestore", blended.get(0));
        assertEquals("apple", blended.get(1));
    }

    @Test
    public void testTrendingWindowExpiresOldQueries() {
        AutocompleteServiceV3 service = new AutocompleteServiceV3(profanityBlacklist);
        QueryAggregatorV3 aggregator = service.getAggregator();

        for (int i = 0; i < 10; i++) {
            aggregator.addQuery("zoo", T_OLD);
        }
        for (int i = 0; i < 3; i++) {
            aggregator.addQuery("zoom call", T_NOW);
        }

        service.rebuildTrie(aggregator.getAggregatedFrequencies());

        // Inside the window: zoom call = 3 + 50*3 = 153 beats zoo = 10.
        List<String> spiking = service.getBlendedSuggestions("zo", T_NOW, null);
        assertEquals("zoom call", spiking.get(0));

        // One bucket past the window: recent count is 0, batch order returns.
        List<String> settled = service.getBlendedSuggestions("zo", T_EXPIRED, null);
        assertEquals("zoo", settled.get(0));
    }

    @Test
    public void testBlendedMatchesPlainWhenNothingTrending() {
        AutocompleteServiceV3 service = new AutocompleteServiceV3(profanityBlacklist);
        QueryAggregatorV3 aggregator = service.getAggregator();

        for (int i = 0; i < 3; i++) {
            aggregator.addQuery("apple", T_OLD);
        }
        for (int i = 0; i < 4; i++) {
            aggregator.addQuery("app", T_OLD);
        }
        for (int i = 0; i < 2; i++) {
            aggregator.addQuery("application", T_OLD);
        }

        service.rebuildTrie(aggregator.getAggregatedFrequencies());

        // All counts are far outside the window, so blending changes nothing.
        List<String> plain = service.getSuggestions("app");
        List<String> blended = service.getBlendedSuggestions("app", T_EXPIRED, null);
        assertEquals(plain.size(), blended.size());
        assertEquals(plain.get(0), blended.get(0));
        assertEquals(plain.get(1), blended.get(1));
        assertEquals(plain.get(2), blended.get(2));
    }

    @Test
    public void testTrendingCandidatesSkipProfanity() {
        AutocompleteServiceV3 service = new AutocompleteServiceV3(profanityBlacklist);
        // Aggregator does not filter at write time (same as v1); the read
        // path must still keep profane trending queries out.
        service.getAggregator().addQuery("badword deals", T_NOW);

        service.rebuildTrie(service.getAggregator().getAggregatedFrequencies());

        assertTrue(service.getBlendedSuggestions("bad", T_NOW, null).isEmpty());
    }

    @Test
    public void testPersonalHistoryBoostsOwnQueries() {
        AutocompleteServiceV3 service = new AutocompleteServiceV3(profanityBlacklist);
        QueryAggregatorV3 aggregator = service.getAggregator();

        for (int i = 0; i < 20; i++) {
            aggregator.addQuery("apple", T_OLD);
        }
        for (int i = 0; i < 3; i++) {
            service.recordUserQuery("u1", "apple pie", T_OLD);
        }

        service.rebuildTrie(aggregator.getAggregatedFrequencies());

        // For u1: apple pie = 3 + 10*3 = 33 beats apple = 20.
        List<String> blended = service.getBlendedSuggestions("app", T_EXPIRED, "u1");
        assertEquals("apple pie", blended.get(0));
    }

    @Test
    public void testPersonalBoostNotSharedBetweenUsers() {
        AutocompleteServiceV3 service = new AutocompleteServiceV3(profanityBlacklist);
        QueryAggregatorV3 aggregator = service.getAggregator();

        for (int i = 0; i < 20; i++) {
            aggregator.addQuery("apple", T_OLD);
        }
        for (int i = 0; i < 3; i++) {
            service.recordUserQuery("u1", "apple pie", T_OLD);
        }

        service.rebuildTrie(aggregator.getAggregatedFrequencies());

        // u2 gets no personal boost: apple pie = 3 + 10*0 = 3 loses to apple = 20.
        List<String> blended = service.getBlendedSuggestions("app", T_EXPIRED, "u2");
        assertEquals("apple", blended.get(0));
    }

    @Test
    public void testUserHistoryEvictsOldestBeyondCap() {
        AutocompleteServiceV3 service = new AutocompleteServiceV3(
                profanityBlacklist, 50L, 10L, 3, 60L, 5, 10000, 1000);

        service.recordUserQuery("u1", "xa", T_OLD);
        service.recordUserQuery("u1", "xb", T_OLD);
        service.recordUserQuery("u1", "xc", T_OLD);
        service.recordUserQuery("u1", "xd", T_OLD);

        service.rebuildTrie(service.getAggregator().getAggregatedFrequencies());

        // "xa" was evicted, so it scores batch-only (1) while the capped
        // history still boosts xb/xc/xd to 1 + 10 = 11 each (lexicographic tie).
        List<String> blended = service.getBlendedSuggestions("x", T_EXPIRED, "u1");
        assertEquals(Arrays.asList("xb", "xc", "xd", "xa"), blended);
    }

    @Test
    public void testShardRouterRoutesAndServes() {
        PrefixShardRouterV3 router = new PrefixShardRouterV3(profanityBlacklist);

        router.addQuery("apple", T_OLD);
        router.addQuery("mango", T_OLD);
        router.rebuildAll();

        // Boundaries a,d,g,j,m,p,s,v,y: 'a' -> shard 0 (a-c), 'm' -> shard 4 (m-o).
        assertEquals(0, router.shardIndex("apple"));
        assertEquals(4, router.shardIndex("mango"));

        assertEquals(Collections.singletonList("apple"), router.getSuggestions("app"));
        assertEquals(Collections.singletonList("mango"), router.getSuggestions("man"));
        // Each shard only holds its own range's queries.
        assertTrue(router.getShard(0).getSuggestions("man").isEmpty());
    }

    @Test
    public void testShardRouterCatchAllAndEmptyPrefix() {
        PrefixShardRouterV3 router = new PrefixShardRouterV3(profanityBlacklist);

        // Non-letter prefixes land on the catch-all (last) shard.
        assertEquals(router.shardCount() - 1, router.shardIndex("123abc"));
        router.addQuery("123abc", T_OLD);
        router.rebuildAll();
        assertEquals(Collections.singletonList("123abc"), router.getSuggestions("123"));

        // Empty prefix is a no-op everywhere.
        assertEquals(-1, router.shardIndex(""));
        router.addQuery("", T_OLD);
        assertTrue(router.getSuggestions("").isEmpty());
        assertTrue(router.getBlendedSuggestions("", T_NOW, null).isEmpty());
    }

    // ------------------------------------------------------------------
    // v3-only tests: one or more per improvement.
    // ------------------------------------------------------------------

    // Improvement #1: bounded heavy-hitter memory (Space-Saving).

    @Test
    public void testSummaryExactWithinCapacity() {
        SpaceSavingSummaryV3 summary = new SpaceSavingSummaryV3(4);
        for (int i = 0; i < 5; i++) {
            summary.add("hot");
        }
        summary.add("warm");

        assertEquals(2, summary.size());
        assertEquals(5, summary.estimate("hot"));
        assertEquals(1, summary.estimate("warm"));
        assertEquals(0, summary.getEvictions());
    }

    @Test
    public void testSummaryBoundedAndHeavyHitterSurvives() {
        SpaceSavingSummaryV3 summary = new SpaceSavingSummaryV3(3);
        for (String query : new String[]{"a", "b", "c", "d", "e", "f", "g"}) {
            summary.add(query);  // 7 distinct singles at cap 3 -> 4 evictions
        }
        for (int i = 0; i < 5; i++) {
            summary.add("hot");
        }

        assertEquals(3, summary.size(), "summary stays bounded");
        assertTrue(summary.getEvictions() > 0);
        // "hot" inserted once (at min+1) then incremented 4 more times; its
        // estimate is at least its true count of 5.
        assertTrue(summary.estimate("hot") >= 5);
    }

    @Test
    public void testAggregatorMemoryBoundedUnderSpray() {
        QueryAggregatorV3 aggregator = new QueryAggregatorV3(60L, 5, 4);
        for (int i = 0; i < 50; i++) {
            aggregator.addQuery("spray" + i, T_NOW);
        }

        assertTrue(aggregator.getTotals().size() <= 4);
        assertTrue(aggregator.getBuckets().get(T_NOW / 60).size() <= 4);
        assertTrue(aggregator.getTotalEvictions() > 0);
        assertTrue(aggregator.getBucketEvictions() > 0);
        assertTrue(aggregator.getAggregatedFrequencies().size() <= 4);
        assertTrue(aggregator.getTrendingCounts(T_NOW).size() <= 4);
    }

    @Test
    public void testSpikeStillDetectableWithBoundedTrending() {
        // The interviewer probe (1000x spike in 5 minutes) with a tiny cap:
        // the spiking query is the heavy hitter, so Space-Saving keeps it.
        AutocompleteServiceV3 service = new AutocompleteServiceV3(
                profanityBlacklist, 50L, 10L, 1000, 60L, 5, 3, 1000);
        for (int i = 0; i < 20; i++) {
            service.addQueryLog("apple", T_OLD);
        }
        for (int i = 0; i < 10; i++) {
            service.addQueryLog("applejunk" + i, T_NOW);  // spray
        }
        for (int i = 0; i < 6; i++) {
            service.addQueryLog("applestore", T_NOW);  // the spike
        }

        service.rebuildTrie(service.getAggregator().getAggregatedFrequencies());

        List<String> blended = service.getBlendedSuggestions("app", T_NOW, null);
        assertEquals("applestore", blended.get(0), "heavy hitter keeps its trending boost");
    }

    // Improvement #2: edge-style bounded prefix cache.

    @Test
    public void testCacheHitReplaysIdenticalResults() {
        AutocompleteServiceV3 service = new AutocompleteServiceV3(profanityBlacklist);
        for (int i = 0; i < 4; i++) {
            service.addQueryLog("apple", T_NOW);
        }
        service.rebuildTrie(service.getAggregator().getAggregatedFrequencies());

        List<String> first = service.getBlendedSuggestions("app", T_NOW, null);
        List<String> second = service.getBlendedSuggestions("app", T_NOW, null);

        assertEquals(Collections.singletonList("apple"), first);
        assertEquals(first, second);
        assertEquals(1, service.getCacheMisses());
        assertEquals(1, service.getCacheHits());
    }

    @Test
    public void testCacheInvalidatedByNewWrite() {
        AutocompleteServiceV3 service = new AutocompleteServiceV3(profanityBlacklist);
        for (int i = 0; i < 4; i++) {
            service.addQueryLog("apple", T_OLD);
        }
        service.rebuildTrie(service.getAggregator().getAggregatedFrequencies());

        service.getBlendedSuggestions("app", T_NOW, null);  // miss, cached
        assertEquals(0, service.getCacheHits());

        // Any new logged query conservatively purges cached blends.
        for (int i = 0; i < 3; i++) {
            service.addQueryLog("applestore", T_NOW);
        }

        List<String> blended = service.getBlendedSuggestions("app", T_NOW, null);
        assertEquals(2, service.getCacheMisses());
        assertEquals("applestore", blended.get(0), "no stale reads after a write");
    }

    @Test
    public void testCacheExpiresAtBucketRoll() {
        AutocompleteServiceV3 service = new AutocompleteServiceV3(profanityBlacklist);
        service.addQueryLog("apple", T_NOW);
        service.rebuildTrie(service.getAggregator().getAggregatedFrequencies());

        service.getBlendedSuggestions("app", T_NOW, null);      // miss
        service.getBlendedSuggestions("app", T_NOW + 60, null);  // new bucket

        assertEquals(0, service.getCacheHits());
        assertEquals(2, service.getCacheMisses());
    }

    @Test
    public void testCacheBoundedAndPersonalizedBypass() {
        AutocompleteServiceV3 service = new AutocompleteServiceV3(
                profanityBlacklist, 50L, 10L, 1000, 60L, 5, 10000, 3);
        for (int i = 0; i < 10; i++) {
            service.addQueryLog("query" + i, T_NOW);
        }
        service.rebuildTrie(service.getAggregator().getAggregatedFrequencies());

        for (int i = 0; i < 10; i++) {
            service.getBlendedSuggestions("query" + i, T_NOW, null);
        }
        assertTrue(service.cachedPrefixCount() <= 3);
        assertEquals(0, service.getCacheHits());
        assertEquals(10, service.getCacheMisses());

        // Personalized calls never populate or consult the cache.
        service.getBlendedSuggestions("query1", T_NOW, "u1");
        service.getBlendedSuggestions("query1", T_NOW, "u1");
        assertTrue(service.cachedPrefixCount() <= 3);
        assertEquals(0, service.getCacheHits());
        assertEquals(10, service.getCacheMisses());
    }

    @Test
    public void testCacheInvalidatedOnRebuild() {
        AutocompleteServiceV3 service = new AutocompleteServiceV3(profanityBlacklist);
        service.addQueryLog("apple", T_NOW);
        service.rebuildTrie(service.getAggregator().getAggregatedFrequencies());
        assertEquals(Collections.singletonList("apple"),
                service.getBlendedSuggestions("app", T_NOW, null));

        for (int i = 0; i < 3; i++) {
            service.addQueryLog("app", T_NOW);
        }
        service.rebuildTrie(service.getAggregator().getAggregatedFrequencies());

        List<String> blended = service.getBlendedSuggestions("app", T_NOW, null);
        assertEquals("app", blended.get(0), "rebuilt trie is what the cache serves");
    }

    // Improvement #3: adaptive two-level sharding for skewed prefixes.

    private PrefixShardRouterV3 skewedRouter(int threshold) {
        PrefixShardRouterV3 router = new PrefixShardRouterV3(
                null, profanityBlacklist, threshold, 10000, 1000);
        // Ten distinct 's*' queries with varied second characters -> hot 's' range.
        for (int i = 0; i < 10; i++) {
            char second = (char) ('a' + i);
            for (int j = 0; j < 3; j++) {
                router.addQuery("s" + second + "" + i, T_OLD);
            }
        }
        // A couple of queries elsewhere stay unsplit.
        router.addQuery("mango", T_OLD);
        router.addQuery("mango", T_OLD);
        return router;
    }

    @Test
    public void testShardSplitsOnSkew() {
        PrefixShardRouterV3 router = skewedRouter(5);
        int hotIndex = router.shardIndex("sa0");
        assertFalse(router.isSplit(hotIndex));

        router.rebuildAll();

        assertTrue(router.isSplit(hotIndex), "hot range split at rebuild");
        assertEquals(1, router.getShardSplits());
        assertTrue(router.splitChildCount(hotIndex) >= 10);
        // The 'm' range stayed whole.
        assertFalse(router.isSplit(router.shardIndex("mango")));

        // Every query is findable through the router after the split.
        for (int i = 0; i < 10; i++) {
            char second = (char) ('a' + i);
            String query = "s" + second + "" + i;
            assertEquals(Collections.singletonList(query), router.getSuggestions(query));
        }
        assertEquals(Collections.singletonList("mango"), router.getSuggestions("man"));
    }

    @Test
    public void testSplitPreservesTrendingAndHistory() {
        PrefixShardRouterV3 router = new PrefixShardRouterV3(
                null, profanityBlacklist, 5, 10000, 1000);
        for (int i = 0; i < 6; i++) {
            char second = (char) ('a' + i);
            router.addQuery("s" + second + "" + i, T_OLD);
        }
        for (int i = 0; i < 20; i++) {
            router.addQuery("sapple", T_OLD);
        }
        for (int i = 0; i < 3; i++) {
            router.addQuery("sapplestore", T_NOW);
        }
        router.recordUserQuery("u1", "sapple pie", T_OLD);

        router.rebuildAll();
        int hotIndex = router.shardIndex("sapple");
        assertTrue(router.isSplit(hotIndex));

        // Trending spike survives redistribution.
        List<String> blended = router.getBlendedSuggestions("sap", T_NOW, null);
        assertEquals("sapplestore", blended.get(0));
        // Personal history survives redistribution.
        List<String> personal = router.getBlendedSuggestions("sap", T_EXPIRED, "u1");
        assertTrue(personal.contains("sapple pie"));
    }

    @Test
    public void testNoSplitBelowThreshold() {
        PrefixShardRouterV3 router = new PrefixShardRouterV3(
                null, profanityBlacklist, 100, 10000, 1000);
        router.addQuery("apple", T_OLD);
        router.addQuery("mango", T_OLD);
        router.rebuildAll();

        assertEquals(0, router.getShardSplits());
        assertEquals(Collections.singletonList("apple"), router.getSuggestions("app"));
        assertEquals(Collections.singletonList("mango"), router.getSuggestions("man"));
    }

    @Test
    public void testSingleCharacterQueriesRouteToCatchAllChild() {
        PrefixShardRouterV3 router = new PrefixShardRouterV3(
                null, profanityBlacklist, 5, 10000, 1000);
        for (int i = 0; i < 10; i++) {
            char second = (char) ('a' + i);
            router.addQuery("s" + second + "" + i, T_OLD);
        }
        router.addQuery("s", T_OLD);  // no second character

        router.rebuildAll();
        int hotIndex = router.shardIndex("s");
        assertTrue(router.isSplit(hotIndex));
        assertTrue(router.getSuggestions("s").contains("s"));
    }

    // ------------------------------------------------------------------
    // Round-2 review regressions.
    // ------------------------------------------------------------------

    private PrefixShardRouterV3 abRouter(Integer threshold) {
        PrefixShardRouterV3 router = new PrefixShardRouterV3(
                null, profanityBlacklist, threshold, 10000, 1000);
        String[] queries = {"apple", "amazon", "angry", "a", "banana"};
        int[] counts = {5, 4, 3, 1, 2};
        for (int i = 0; i < queries.length; i++) {
            for (int j = 0; j < counts[i]; j++) {
                router.addQuery(queries[i], T_OLD);
                router.recordUserQuery("u1", queries[i], T_NOW);
            }
        }
        router.rebuildAll();
        for (int i = 0; i < 10; i++) {
            router.addQuery("avocado", T_NOW);  // trending-only spike, after any split
        }
        return router;
    }

    @Test
    public void testOneCharPrefixEquivalentAcrossSplit() {
        // After a shard split, a 1-character prefix must see the union of
        // all second-character children, identical to an unsplit router.
        // Probe data from the round-1 review: apple x5, amazon x4,
        // angry x3, "a" x1, banana x2, threshold 2.
        PrefixShardRouterV3 split = abRouter(2);
        PrefixShardRouterV3 whole = abRouter(null);
        assertTrue(split.isSplit(split.shardIndex("a")));
        assertFalse(whole.isSplit(whole.shardIndex("a")));

        // banana is in the same shard but not under prefix "a"; it must
        // NOT appear (and does not in either router).
        List<String> expectedBatch = Arrays.asList("apple", "amazon", "angry", "a");
        assertEquals(expectedBatch, whole.getSuggestions("a"));
        assertEquals(expectedBatch, split.getSuggestions("a"),
                "1-char prefix must merge every split child, not only the catch-all");

        assertEquals(whole.getBlendedSuggestions("a", T_NOW, null),
                split.getBlendedSuggestions("a", T_NOW, null));
        assertEquals(whole.getBlendedSuggestions("a", T_NOW, "u1"),
                split.getBlendedSuggestions("a", T_NOW, "u1"));
        assertEquals("avocado", split.getBlendedSuggestions("a", T_NOW, null).get(0));
    }

    @Test
    public void testCacheStoreRaceSkipsStaleEntry() {
        // A write landing between the cache tag capture and the store
        // must not be cached as fresh: nothing is stored, the race is
        // counted, and the next read recomputes and caches against the
        // new version.
        class RacingService extends AutocompleteServiceV3 {
            private boolean racing = true;
            RacingService(Set<String> blacklist) {
                super(blacklist);
            }
            @Override
            List<Map.Entry<String, Long>> computeBlended(String cleanPrefix,
                                                         long epochSeconds, String userId) {
                if (racing) {
                    addQueryLog("avocado", T_NOW);  // mid-compute write
                }
                return super.computeBlended(cleanPrefix, epochSeconds, userId);
            }
        }
        RacingService service = new RacingService(profanityBlacklist);
        for (int i = 0; i < 5; i++) {
            service.addQueryLog("apple", T_OLD);
        }
        service.rebuildTrie(service.getAggregator().getAggregatedFrequencies());

        assertEquals(Arrays.asList("apple"),
                service.getBlendedSuggestions("app", T_NOW, null));
        assertEquals(1L, service.getCacheRacesSkipped());
        assertEquals(0, service.cachedPrefixCount(), "racing result must not be stored");

        service.racing = false;
        assertEquals(Arrays.asList("apple"),
                service.getBlendedSuggestions("app", T_NOW, null));
        assertEquals(1, service.cachedPrefixCount(), "clean recompute caches again");
        service.getBlendedSuggestions("app", T_NOW, null);
        assertEquals(1L, service.getCacheHits());
    }
}
