import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * v3-optimized search-autocomplete service. Built on the merged
 * v2-extended; each improvement is one the project's own docs call for:
 *
 * 1. Bounded memory for the analytics path (the spec's bounded-memory
 *    concern; PITFALLS.md #1's append-only analytics log must not grow
 *    without limit): see QueryAggregatorV3, which replaces v2's exact
 *    per-distinct-query maps with Space-Saving heavy-hitter summaries.
 *
 * 2. Edge-style bounded prefix cache (FOLLOW-UPS.md #3: "Edge Caching
 *    (CDN): Cache popular prefixes at the edge", the 48,000 QPS
 *    bandwidth answer). getBlendedSuggestions() results for
 *    non-personalized calls are cached per prefix in an LRU map bounded
 *    by maxCachedPrefixes. A cached entry is served only while it is
 *    known-fresh: it is tagged with the trie version, the current window
 *    bucket, and the aggregator write version, so any trie rebuild, any
 *    window roll, or ANY new logged query conservatively invalidates it
 *    (the CDN purge-on-change analogue). Personalized calls (userId
 *    set) bypass the cache entirely - they depend on private history.
 *    cacheHits/cacheMisses are counted.
 *
 * 3. Adaptive two-level sharding for skewed prefixes: see
 *    PrefixShardRouterV3 (FOLLOW-UPS.md #2's "uneven distribution"
 *    answer).
 *
 * Thread safety matches v2: the trie root is an AtomicReference swapped
 * on rebuild, the aggregator guards its own maps, user histories lock
 * per user, and the cache is guarded by its own lock.
 */
public class AutocompleteServiceV3 {
    private static final int MAX_PREFIX_LENGTH = 50;
    public static final int TOP_K = 5;

    private final AtomicReference<TrieNodeV3> root;
    private final Set<String> profanityBlacklist;
    private final QueryAggregatorV3 aggregator;
    // Blending weights: score = batchFrequency
    //   + trendingWeight * occurrences inside the recent window
    //   + personalWeight  * occurrences in this user's own history
    private final long trendingWeight;
    private final long personalWeight;
    private final int maxUserQueries;
    private final ConcurrentHashMap<String, LinkedHashMap<String, Long>> userHistories;

    // Improvement #2: edge cache state. Entries are tagged with the trie
    // version, the window bucket and the aggregator write version, and
    // are only served while all three still match.
    private final int maxCachedPrefixes;
    private volatile long trieVersion = 0;
    /** prefix -> [trieVersion, bucket, writeVersion] + results, access-ordered. */
    private final LinkedHashMap<String, CachedBlend> prefixCache = new LinkedHashMap<>(16, 0.75f, true);
    private final Object cacheLock = new Object();
    private long cacheHits = 0;
    private long cacheMisses = 0;
    private long cacheRacesSkipped = 0;

    private static class CachedBlend {
        final long trieVersion;
        final long bucket;
        final long writeVersion;
        final List<Map.Entry<String, Long>> results;

        CachedBlend(long trieVersion, long bucket, long writeVersion,
                    List<Map.Entry<String, Long>> results) {
            this.trieVersion = trieVersion;
            this.bucket = bucket;
            this.writeVersion = writeVersion;
            this.results = results;
        }
    }

    public AutocompleteServiceV3(Set<String> profanityBlacklist) {
        this(profanityBlacklist, 50L, 10L, 1000, 60L, 5, 10000, 1000);
    }

    public AutocompleteServiceV3(Set<String> profanityBlacklist, long trendingWeight,
                                 long personalWeight, int maxUserQueries,
                                 long bucketSeconds, int windowBuckets,
                                 int maxTrackedQueries, int maxCachedPrefixes) {
        if (maxCachedPrefixes < 1) {
            throw new IllegalArgumentException("maxCachedPrefixes must be >= 1");
        }
        this.root = new AtomicReference<>(new TrieNodeV3());
        this.profanityBlacklist = profanityBlacklist != null
                ? new HashSet<>(profanityBlacklist) : new HashSet<>();
        this.aggregator = new QueryAggregatorV3(bucketSeconds, windowBuckets, maxTrackedQueries);
        this.trendingWeight = trendingWeight;
        this.personalWeight = personalWeight;
        this.maxUserQueries = maxUserQueries;
        this.maxCachedPrefixes = maxCachedPrefixes;
        this.userHistories = new ConcurrentHashMap<>();
    }

    public QueryAggregatorV3 getAggregator() {
        return aggregator;
    }

    /** Redistribution hook (PrefixShardRouterV3 splits): live history map. */
    public ConcurrentHashMap<String, LinkedHashMap<String, Long>> getUserHistories() {
        return userHistories;
    }

    /** Log a query globally (batch + trending) and into the user's history. */
    public void recordUserQuery(String userId, String query, long epochSeconds) {
        addQueryLog(query, epochSeconds);
        if (userId == null || userId.isEmpty() || query == null || query.trim().isEmpty()) {
            return;
        }
        String clean = query.toLowerCase();
        if (isProfane(clean)) {
            return;
        }
        LinkedHashMap<String, Long> history =
                userHistories.computeIfAbsent(userId, k -> new LinkedHashMap<>());
        synchronized (history) {
            Long existing = history.get(clean);
            if (existing != null) {
                history.put(clean, existing + 1);
            } else {
                if (history.size() >= maxUserQueries) {
                    Iterator<String> it = history.keySet().iterator();
                    it.next();
                    it.remove();
                }
                history.put(clean, 1L);
            }
        }
    }

    /** Log a query globally (batch + trending), profanity-filtered. */
    public void addQueryLog(String query, long epochSeconds) {
        if (query == null || query.trim().isEmpty()) {
            return;
        }
        String clean = query.toLowerCase();
        if (isProfane(clean)) {
            return;
        }
        aggregator.addQuery(clean, epochSeconds);
    }

    public void rebuildTrie(Map<String, Long> queryFrequencies) {
        TrieNodeV3 newRoot = new TrieNodeV3();
        for (Map.Entry<String, Long> entry : queryFrequencies.entrySet()) {
            String query = entry.getKey().toLowerCase();
            if (isProfane(query)) {
                continue;
            }
            insertQuery(newRoot, query, entry.getValue());
        }

        precomputeTopSuggestions(newRoot, "");

        this.root.set(newRoot);
        // Improvement #2: a new trie invalidates every cached blend.
        trieVersion++;
        synchronized (cacheLock) {
            prefixCache.clear();
        }
    }

    private void insertQuery(TrieNodeV3 node, String query, long frequency) {
        TrieNodeV3 curr = node;
        for (int i = 0; i < query.length(); i++) {
            char c = query.charAt(i);
            curr.getChildren().putIfAbsent(c, new TrieNodeV3());
            curr = curr.getChildren().get(c);
        }
        curr.setTerminal(true);
        curr.setFrequency(frequency);
    }

    private List<TrieNodeV3.Suggestion> precomputeTopSuggestions(TrieNodeV3 node, String prefix) {
        List<TrieNodeV3.Suggestion> allSuggestions = new ArrayList<>();
        if (node.isTerminal()) {
            allSuggestions.add(new TrieNodeV3.Suggestion(prefix, node.getFrequency()));
        }

        for (Map.Entry<Character, TrieNodeV3> entry : node.getChildren().entrySet()) {
            allSuggestions.addAll(precomputeTopSuggestions(entry.getValue(), prefix + entry.getKey()));
        }

        // Same comparator as v2 (frequency only) for byte-parity.
        allSuggestions.sort((a, b) -> Long.compare(b.getFrequency(), a.getFrequency()));

        List<TrieNodeV3.Suggestion> topSuggestions =
                allSuggestions.subList(0, Math.min(TOP_K, allSuggestions.size()));
        node.setTopSuggestions(new ArrayList<>(topSuggestions));

        return topSuggestions;
    }

    private boolean isProfane(String query) {
        for (String word : query.split("\\s+")) {
            if (profanityBlacklist.contains(word)) {
                return true;
            }
        }
        return false;
    }

    /** Batch-only suggestions, identical in behavior to v1/v2. */
    public List<String> getSuggestions(String prefix) {
        if (prefix == null || prefix.isEmpty()) {
            return Collections.emptyList();
        }

        String cleanPrefix = prefix.toLowerCase();
        if (cleanPrefix.length() > MAX_PREFIX_LENGTH) {
            cleanPrefix = cleanPrefix.substring(0, MAX_PREFIX_LENGTH);
        }

        List<String> results = new ArrayList<>();
        for (TrieNodeV3.Suggestion suggestion : suggestionsScored(cleanPrefix)) {
            results.add(suggestion.getQuery());
        }
        return results;
    }

    /**
     * Batch-only scored suggestions; the router merges these across split
     * children for 1-character prefixes.
     */
    public List<TrieNodeV3.Suggestion> suggestionsScored(String cleanPrefix) {
        TrieNodeV3 curr = root.get();
        for (int i = 0; i < cleanPrefix.length(); i++) {
            char c = cleanPrefix.charAt(i);
            curr = curr.getChildren().get(c);
            if (curr == null) {
                return Collections.emptyList();
            }
        }
        return new ArrayList<>(curr.getTopSuggestions());
    }

    /**
     * Global Trie merged with the trending fast-path and user history,
     * with improvement #2's edge cache on the non-personalized path.
     *
     * A cached result is served only while its (trie version, window
     * bucket, aggregator write version) tag still matches, so a rebuild,
     * a window roll, or any newly logged query forces a recompute - the
     * cache absorbs read sprays of a popular prefix between writes, the
     * exact 48k-QPS shape FOLLOW-UPS.md #3 describes.
     */
    public List<String> getBlendedSuggestions(String prefix, long epochSeconds, String userId) {
        List<String> results = new ArrayList<>();
        for (Map.Entry<String, Long> pair : getBlendedScored(prefix, epochSeconds, userId)) {
            results.add(pair.getKey());
        }
        return results;
    }

    /**
     * Scored variant of the blend: (query, blended score) pairs. The
     * router merges these across split children for 1-character prefixes;
     * caching is identical to getBlendedSuggestions.
     */
    public List<Map.Entry<String, Long>> getBlendedScored(String prefix, long epochSeconds,
                                                          String userId) {
        if (prefix == null || prefix.isEmpty()) {
            return Collections.emptyList();
        }

        String cleanPrefix = prefix.toLowerCase();
        if (cleanPrefix.length() > MAX_PREFIX_LENGTH) {
            cleanPrefix = cleanPrefix.substring(0, MAX_PREFIX_LENGTH);
        }

        if (userId == null) {
            long bucket = epochSeconds / aggregator.getBucketSeconds();
            // Capture the freshness tag BEFORE computing: a write or
            // rebuild landing mid-compute must not be stored as fresh
            // (round-2 review fix - cache-aside store race).
            long tagTrieVersion = trieVersion;
            long tagWriteVersion = aggregator.getWriteVersion();
            synchronized (cacheLock) {
                CachedBlend entry = prefixCache.get(cleanPrefix);
                if (entry != null && entry.trieVersion == tagTrieVersion
                        && entry.bucket == bucket && entry.writeVersion == tagWriteVersion) {
                    cacheHits++;
                    return new ArrayList<>(entry.results);
                }
                cacheMisses++;
            }
            List<Map.Entry<String, Long>> scored = computeBlended(cleanPrefix, epochSeconds, null);
            synchronized (cacheLock) {
                if (trieVersion != tagTrieVersion
                        || aggregator.getWriteVersion() != tagWriteVersion) {
                    // The state moved under the compute: cache nothing,
                    // the next read recomputes. Counted for observability.
                    cacheRacesSkipped++;
                    return scored;
                }
                prefixCache.put(cleanPrefix, new CachedBlend(
                        tagTrieVersion, bucket, tagWriteVersion,
                        new ArrayList<>(scored)));
                while (prefixCache.size() > maxCachedPrefixes) {
                    Iterator<String> it = prefixCache.keySet().iterator();
                    it.next();
                    it.remove();
                }
            }
            return scored;
        }

        return computeBlended(cleanPrefix, epochSeconds, userId);
    }

    /**
     * v2's blend, unchanged: trie candidates + trending + personal.
     * Returns (query, blended score) pairs, top TOP_K. Package-private
     * (not private) so tests can subclass a mid-compute write hook.
     */
    List<Map.Entry<String, Long>> computeBlended(String cleanPrefix, long epochSeconds,
                                                 String userId) {
        Map<String, Long> candidates = new HashMap<>();
        TrieNodeV3 curr = root.get();
        for (int i = 0; i < cleanPrefix.length(); i++) {
            curr = curr.getChildren().get(cleanPrefix.charAt(i));
            if (curr == null) {
                break;
            }
        }
        if (curr != null) {
            for (TrieNodeV3.Suggestion suggestion : curr.getTopSuggestions()) {
                candidates.put(suggestion.getQuery(), suggestion.getFrequency());
            }
        }

        Map<String, Long> totals = aggregator.getAggregatedFrequencies();
        Map<String, Long> trending = aggregator.getTrendingCounts(epochSeconds);
        for (String query : trending.keySet()) {
            if (query.startsWith(cleanPrefix) && !candidates.containsKey(query)
                    && !isProfane(query)) {
                candidates.put(query, totals.getOrDefault(query, 0L));
            }
        }

        Map<String, Long> personal = new HashMap<>();
        if (userId != null) {
            LinkedHashMap<String, Long> history = userHistories.get(userId);
            if (history != null) {
                synchronized (history) {
                    personal.putAll(history);
                }
            }
            for (String query : personal.keySet()) {
                if (query.startsWith(cleanPrefix) && !candidates.containsKey(query)
                        && !isProfane(query)) {
                    candidates.put(query, totals.getOrDefault(query, 0L));
                }
            }
        }

        List<Map.Entry<String, Long>> scored = new ArrayList<>();
        for (Map.Entry<String, Long> entry : candidates.entrySet()) {
            long score = entry.getValue()
                    + trendingWeight * trending.getOrDefault(entry.getKey(), 0L)
                    + personalWeight * personal.getOrDefault(entry.getKey(), 0L);
            scored.add(new AbstractMap.SimpleEntry<>(entry.getKey(), score));
        }
        scored.sort((a, b) -> {
            int cmp = Long.compare(b.getValue(), a.getValue());
            return cmp != 0 ? cmp : a.getKey().compareTo(b.getKey());
        });
        return new ArrayList<>(scored.subList(0, Math.min(TOP_K, scored.size())));
    }

    // -- counters and test hooks -------------------------------------------------

    public long getCacheHits() {
        synchronized (cacheLock) {
            return cacheHits;
        }
    }

    public long getCacheMisses() {
        synchronized (cacheLock) {
            return cacheMisses;
        }
    }

    /** Test hook: number of cached prefixes. */
    public int cachedPrefixCount() {
        synchronized (cacheLock) {
            return prefixCache.size();
        }
    }

    /**
     * Computed blends that were NOT cached because a write or rebuild
     * landed mid-compute (round-2 review fix; observability counter).
     */
    public long getCacheRacesSkipped() {
        synchronized (cacheLock) {
            return cacheRacesSkipped;
        }
    }
}
