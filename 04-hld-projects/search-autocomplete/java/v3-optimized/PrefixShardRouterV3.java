import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * v3 router: v2's first-character prefix sharding plus improvement #3,
 * adaptive second-character splits for hot ranges (FOLLOW-UPS.md #2's
 * "Handle uneven distribution by sharding on deeper prefixes" answer).
 *
 * On rebuildAll(), any range shard holding more than
 * shardSplitThreshold distinct queries is split by SECOND character: its
 * aggregator counts, window buckets and user histories are
 * redistributed to freshly created child shards (same service config),
 * the parent anchor is reset empty, and routing resolves first char
 * then second char (a catch-all child takes single-character queries
 * and non-letter second characters). Splits are sticky: a once-hot
 * range keeps its capacity rather than flapping between rebuilds;
 * shardSplits is counted. With shardSplitThreshold=null the router
 * behaves exactly like v2.
 */
public class PrefixShardRouterV3 {
    private static final char[] DEFAULT_BOUNDARIES = {'a', 'd', 'g', 'j', 'm', 'p', 's', 'v', 'y'};
    private static final char CATCH_ALL = '\0';

    private final char[] boundaries;
    private final Set<String> profanityBlacklist;
    private final Integer shardSplitThreshold;
    private final int maxTrackedQueries;
    private final int maxCachedPrefixes;
    private final List<AutocompleteServiceV3> shards;
    private final Map<Integer, Map<Character, AutocompleteServiceV3>> splitChildren = new HashMap<>();
    private long shardSplits = 0;

    public PrefixShardRouterV3(Set<String> profanityBlacklist) {
        this(null, profanityBlacklist, null, 10000, 1000);
    }

    public PrefixShardRouterV3(char[] shardBoundaries, Set<String> profanityBlacklist,
                               Integer shardSplitThreshold,
                               int maxTrackedQueries, int maxCachedPrefixes) {
        if (shardSplitThreshold != null && shardSplitThreshold < 1) {
            throw new IllegalArgumentException("shardSplitThreshold must be >= 1");
        }
        this.boundaries = shardBoundaries != null
                ? shardBoundaries.clone() : DEFAULT_BOUNDARIES.clone();
        Arrays.sort(this.boundaries);
        this.profanityBlacklist = profanityBlacklist;
        this.shardSplitThreshold = shardSplitThreshold;
        this.maxTrackedQueries = maxTrackedQueries;
        this.maxCachedPrefixes = maxCachedPrefixes;
        this.shards = new ArrayList<>();
        for (int i = 0; i < this.boundaries.length; i++) {
            this.shards.add(newService());
        }
    }

    private AutocompleteServiceV3 newService() {
        return new AutocompleteServiceV3(profanityBlacklist, 50L, 10L, 1000, 60L, 5,
                maxTrackedQueries, maxCachedPrefixes);
    }

    /** Owning first-character range, exactly as v2 (-1 if empty). */
    public int shardIndex(String prefix) {
        if (prefix == null || prefix.isEmpty()) {
            return -1;
        }
        char first = Character.toLowerCase(prefix.charAt(0));
        if (first < 'a' || first > 'z') {
            return boundaries.length - 1; // catch-all shard
        }
        int index = 0;
        for (int i = 0; i < boundaries.length; i++) {
            if (first >= boundaries[i]) {
                index = i;
            }
        }
        return index;
    }

    private static char secondChar(String query) {
        if (query.length() < 2) {
            return CATCH_ALL;
        }
        char second = Character.toLowerCase(query.charAt(1));
        if (second < 'a' || second > 'z') {
            return CATCH_ALL;
        }
        return second;
    }

    /** The service that actually serves this prefix (post-split). */
    private AutocompleteServiceV3 leaf(String prefix) {
        int index = shardIndex(prefix);
        if (index < 0) {
            return null;
        }
        Map<Character, AutocompleteServiceV3> children = splitChildren.get(index);
        if (children == null) {
            return shards.get(index);
        }
        AutocompleteServiceV3 child = children.get(secondChar(prefix));
        if (child == null) {
            child = children.get(CATCH_ALL);
        }
        return child;
    }

    public int shardCount() {
        return shards.size();
    }

    public AutocompleteServiceV3 getShard(int index) {
        return shards.get(index);
    }

    public boolean isSplit(int index) {
        return splitChildren.containsKey(index);
    }

    public int splitChildCount(int index) {
        Map<Character, AutocompleteServiceV3> children = splitChildren.get(index);
        return children == null ? 0 : children.size();
    }

    public long getShardSplits() {
        return shardSplits;
    }

    // -- write path --------------------------------------------------------------

    public void addQuery(String query, long epochSeconds) {
        AutocompleteServiceV3 leaf = leaf(query);
        if (leaf == null) {
            return;
        }
        leaf.getAggregator().addQuery(query, epochSeconds);
    }

    public void recordUserQuery(String userId, String query, long epochSeconds) {
        AutocompleteServiceV3 leaf = leaf(query);
        if (leaf == null) {
            return;
        }
        leaf.recordUserQuery(userId, query, epochSeconds);
    }

    // -- improvement #3: skew-driven splits --------------------------------------

    /** Redistribute a hot shard's state to second-character children. */
    private void splitShard(int index) {
        AutocompleteServiceV3 parent = shards.get(index);
        Map<Character, AutocompleteServiceV3> children = new HashMap<>();

        // Aggregator: all-time totals, then every window bucket.
        for (Map.Entry<String, long[]> entry
                : parent.getAggregator().getTotals().entriesSnapshot().entrySet()) {
            childFor(children, entry.getKey())
                    .getAggregator().getTotals()
                    .absorb(entry.getKey(), entry.getValue()[0], entry.getValue()[1]);
        }
        Map<Long, SpaceSavingSummaryV3> parentBuckets = parent.getAggregator().getBuckets();
        synchronized (parent.getAggregator()) {
            for (Map.Entry<Long, SpaceSavingSummaryV3> bucket : parentBuckets.entrySet()) {
                for (Map.Entry<String, long[]> entry
                        : bucket.getValue().entriesSnapshot().entrySet()) {
                    AutocompleteServiceV3 child = childFor(children, entry.getKey());
                    synchronized (child.getAggregator()) {
                        child.getAggregator().getBuckets()
                                .computeIfAbsent(bucket.getKey(),
                                        k -> new SpaceSavingSummaryV3(maxTrackedQueries))
                                .absorb(entry.getKey(), entry.getValue()[0], entry.getValue()[1]);
                    }
                }
            }
        }
        // User histories follow their queries.
        for (Map.Entry<String, LinkedHashMap<String, Long>> userEntry
                : parent.getUserHistories().entrySet()) {
            for (Map.Entry<String, Long> queryEntry : userEntry.getValue().entrySet()) {
                AutocompleteServiceV3 child = childFor(children, queryEntry.getKey());
                LinkedHashMap<String, Long> childHistory = child.getUserHistories()
                        .computeIfAbsent(userEntry.getKey(), k -> new LinkedHashMap<>());
                synchronized (childHistory) {
                    childHistory.put(queryEntry.getKey(), queryEntry.getValue());
                }
            }
        }

        children.putIfAbsent(CATCH_ALL, newService());
        // The parent anchor is reset empty; children serve from now on.
        shards.set(index, newService());
        splitChildren.put(index, children);
        shardSplits++;
    }

    private AutocompleteServiceV3 childFor(Map<Character, AutocompleteServiceV3> children,
                                           String query) {
        return children.computeIfAbsent(secondChar(query), k -> newService());
    }

    public void rebuildAll() {
        if (shardSplitThreshold != null) {
            for (int index = 0; index < shards.size(); index++) {
                if (isSplit(index)) {
                    continue; // splits are sticky
                }
                int distinct = shards.get(index).getAggregator().getTotals().size();
                if (distinct > shardSplitThreshold) {
                    splitShard(index);
                }
            }
        }
        for (int index = 0; index < shards.size(); index++) {
            if (isSplit(index)) {
                for (AutocompleteServiceV3 child : splitChildren.get(index).values()) {
                    child.rebuildTrie(child.getAggregator().getAggregatedFrequencies());
                }
            } else {
                AutocompleteServiceV3 shard = shards.get(index);
                shard.rebuildTrie(shard.getAggregator().getAggregatedFrequencies());
            }
        }
    }

    // -- read path ---------------------------------------------------------------

    /**
     * Scatter-gather merge for split ranges: union of every child's
     * scored candidates, re-sorted by (-score, query), truncated to
     * TOP_K. A query lives in exactly one child (its second character
     * decides), so there are no duplicates to reconcile - the max guard
     * is only defensive.
     */
    private static List<String> mergeScored(List<List<Map.Entry<String, Long>>> scoredLists) {
        Map<String, Long> merged = new HashMap<>();
        for (List<Map.Entry<String, Long>> pairs : scoredLists) {
            for (Map.Entry<String, Long> pair : pairs) {
                Long prev = merged.get(pair.getKey());
                if (prev == null || prev < pair.getValue()) {
                    merged.put(pair.getKey(), pair.getValue());
                }
            }
        }
        List<Map.Entry<String, Long>> ordered = new ArrayList<>(merged.entrySet());
        ordered.sort((a, b) -> {
            int cmp = Long.compare(b.getValue(), a.getValue());
            return cmp != 0 ? cmp : a.getKey().compareTo(b.getKey());
        });
        List<String> results = new ArrayList<>();
        for (int i = 0; i < Math.min(AutocompleteServiceV3.TOP_K, ordered.size()); i++) {
            results.add(ordered.get(i).getKey());
        }
        return results;
    }

    /** The split children of this prefix's range, or null if unsplit/unknown. */
    private Map<Character, AutocompleteServiceV3> splitChildrenFor(String prefix) {
        if (prefix == null || prefix.isEmpty()) {
            return null;
        }
        int index = shardIndex(prefix);
        if (index < 0) {
            return null;
        }
        return splitChildren.get(index);
    }

    public List<String> getSuggestions(String prefix) {
        Map<Character, AutocompleteServiceV3> children = splitChildrenFor(prefix);
        if (children != null && prefix.length() == 1) {
            // Round-2 review fix: a 1-character prefix names the whole
            // range, not one second-character child - routing it to the
            // catch-all child alone would hide every sibling. Scatter to
            // all children and merge their scored candidates.
            String clean = prefix.toLowerCase();
            List<List<Map.Entry<String, Long>>> gathered = new ArrayList<>();
            for (AutocompleteServiceV3 child : children.values()) {
                List<Map.Entry<String, Long>> pairs = new ArrayList<>();
                for (TrieNodeV3.Suggestion suggestion : child.suggestionsScored(clean)) {
                    pairs.add(new java.util.AbstractMap.SimpleEntry<>(
                            suggestion.getQuery(), suggestion.getFrequency()));
                }
                gathered.add(pairs);
            }
            return mergeScored(gathered);
        }
        AutocompleteServiceV3 leaf = leaf(prefix);
        if (leaf == null) {
            return Collections.emptyList();
        }
        return leaf.getSuggestions(prefix);
    }

    public List<String> getBlendedSuggestions(String prefix, long epochSeconds, String userId) {
        Map<Character, AutocompleteServiceV3> children = splitChildrenFor(prefix);
        if (children != null && prefix.length() == 1) {
            List<List<Map.Entry<String, Long>>> gathered = new ArrayList<>();
            for (AutocompleteServiceV3 child : children.values()) {
                gathered.add(child.getBlendedScored(prefix, epochSeconds, userId));
            }
            return mergeScored(gathered);
        }
        AutocompleteServiceV3 leaf = leaf(prefix);
        if (leaf == null) {
            return Collections.emptyList();
        }
        return leaf.getBlendedSuggestions(prefix, epochSeconds, userId);
    }
}
