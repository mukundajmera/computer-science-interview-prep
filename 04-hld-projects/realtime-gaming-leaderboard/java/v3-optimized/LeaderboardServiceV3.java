import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * v3-optimized real-time gaming leaderboard.
 *
 * Improvements over v2-extended (each has dedicated tests):
 *
 * 1. Hot/cold tiered storage for all-time leaderboards (FOLLOW-UPS.md
 *    #2): the hot tier (v2's partitioned index) holds at most
 *    hotCapacity users; when an update would exceed it, the
 *    least-recently-updated hot users spill to a cold map, the
 *    in-memory stand-in for Cassandra/MySQL cold storage. Every read
 *    path (rank, top-k, relative window, score) unions both tiers, so
 *    a cold user's global rank stays exact. Updating a cold user
 *    promotes them back to hot, keeping their stored cold score as the
 *    base - promotion never drops score. The tier split is a pure
 *    function of update order, so replayLog() reproduces it exactly;
 *    hotDemotions and coldPromotions are counted. (A real deployment
 *    would give the cold tier its own index; this sim scans it,
 *    documented per query below.)
 *
 * 2. Friends-only leaderboards (FOLLOW-UPS.md Variants): setFriends()
 *    records a social graph and getFriendsLeaderboard() ranks a user
 *    against exactly their graph via O(1) score lookups (both tiers)
 *    and an in-memory sort - no global scan, the way the doc describes.
 *
 * 3. Batch ingest with bounded batches (the spec's batching and
 *    back-pressure concerns): submitBatch() applies a list of updates
 *    under one lock acquisition instead of one per update, validates
 *    each item against maxIncrement exactly as incrementScore() does
 *    (rejected items are counted and never logged; the rest apply),
 *    and rejects a whole batch larger than maxBatchSize with nothing
 *    applied, counted in batchesRejected - the API-level back-pressure
 *    answer for a client spraying the ingest path.
 */
public class LeaderboardServiceV3 {

    /** One accepted score update in the durable event log; also the batch item. */
    public static class ScoreEvent {
        public final String userId;
        public final int scoreIncrement;
        public final long timestamp;

        public ScoreEvent(String userId, int scoreIncrement, long timestamp) {
            this.userId = userId;
            this.scoreIncrement = scoreIncrement;
            this.timestamp = timestamp;
        }
    }

    /** Cold-tier record: a spilled user's last known score and update time. */
    private static class ColdRecord {
        final int score;
        final long timestamp;

        ColdRecord(int score, long timestamp) {
            this.score = score;
            this.timestamp = timestamp;
        }
    }

    private final int partitionSize;
    private final Integer maxIncrement;      // v2 #1: null disables validation
    private final int denseSubdivisions;     // v2 #3: hash sub-shards for bucket 0
    private final Integer hotCapacity;       // Improvement #1: null keeps everyone hot (v2)
    private final Integer maxBatchSize;      // Improvement #3: null disables the bound

    // Reverse order so higher score partitions are accessed first.
    private TreeMap<Integer, List<SkipListSortedSetV3>> partitions = new TreeMap<>(Collections.reverseOrder());
    // HOT users only; LinkedHashMap insertion order IS update recency
    // (improvement #1's demotion key): every accepted update re-inserts
    // its user, so the first entry is the least recently updated.
    private Map<String, Integer> userScores = new LinkedHashMap<>();
    private Map<String, Long> userTimestamps = new HashMap<>();     // hot + cold users
    private Map<String, ColdRecord> coldTier = new HashMap<>();     // Improvement #1
    private List<ScoreEvent> eventLog = new ArrayList<>();          // v2 #2
    private final Map<String, Set<String>> friends = new HashMap<>(); // Improvement #2

    private long suspiciousRejected = 0;
    private long hotDemotions = 0;
    private long coldPromotions = 0;
    private long batchesRejected = 0;

    public LeaderboardServiceV3(int partitionSize) {
        this(partitionSize, null, 1, null, null);
    }

    public LeaderboardServiceV3(int partitionSize, Integer maxIncrement, int denseSubdivisions,
                                Integer hotCapacity, Integer maxBatchSize) {
        if (denseSubdivisions < 1) {
            throw new IllegalArgumentException("denseSubdivisions must be >= 1");
        }
        if (hotCapacity != null && hotCapacity < 1) {
            throw new IllegalArgumentException("hotCapacity must be >= 1");
        }
        if (maxBatchSize != null && maxBatchSize < 1) {
            throw new IllegalArgumentException("maxBatchSize must be >= 1");
        }
        this.partitionSize = partitionSize;
        this.maxIncrement = maxIncrement;
        this.denseSubdivisions = denseSubdivisions;
        this.hotCapacity = hotCapacity;
        this.maxBatchSize = maxBatchSize;
    }

    // -- v2 improvement #3 helpers ------------------------------------------

    /** Only the densest lowest bucket is subdivided (FOLLOW-UPS.md #5). */
    private int subdivisionsFor(int bound) {
        return bound == 0 ? denseSubdivisions : 1;
    }

    private int subIndex(String userId, int count) {
        return Math.floorMod(userId.hashCode(), count);
    }

    private List<SkipListSortedSetV3> getPartitionList(int bound) {
        return partitions.computeIfAbsent(bound, k -> {
            List<SkipListSortedSetV3> subs = new ArrayList<>();
            for (int i = 0; i < subdivisionsFor(k); i++) {
                subs.add(new SkipListSortedSetV3());
            }
            return subs;
        });
    }

    private SkipListSortedSetV3 route(int bound, String userId) {
        List<SkipListSortedSetV3> subs = getPartitionList(bound);
        return subs.get(subIndex(userId, subs.size()));
    }

    private static List<SkipListSortedSetV3.Entry> mergedEntries(List<SkipListSortedSetV3> subs) {
        List<SkipListSortedSetV3.Entry> merged = new ArrayList<>();
        for (SkipListSortedSetV3 sub : subs) {
            for (SkipListSortedSetV3.Entry entry : sub.entries()) {
                merged.add(entry);
            }
        }
        merged.sort(null);
        return merged;
    }

    private int partitionSize(int bound) {
        int total = 0;
        List<SkipListSortedSetV3> subs = partitions.get(bound);
        if (subs != null) {
            for (SkipListSortedSetV3 sub : subs) {
                total += sub.size();
            }
        }
        return total;
    }

    /** v2's rank logic, hot tier only. */
    private int hotRank(String userId) {
        Integer score = userScores.get(userId);
        if (score == null) {
            return -1;
        }
        int targetBound = (score / partitionSize) * partitionSize;
        int globalRank = 1;

        for (Map.Entry<Integer, List<SkipListSortedSetV3>> entry : partitions.entrySet()) {
            if (entry.getKey() > targetBound) {
                for (SkipListSortedSetV3 sub : entry.getValue()) {
                    globalRank += sub.size();
                }
            } else if (entry.getKey() == targetBound) {
                List<SkipListSortedSetV3.Entry> merged = mergedEntries(entry.getValue());
                for (int i = 0; i < merged.size(); i++) {
                    if (merged.get(i).userId.equals(userId)) {
                        return globalRank + i;
                    }
                }
            } else {
                break;
            }
        }
        return -1;
    }

    // -- improvement #1: hot/cold tiering ------------------------------------

    /**
     * Spill the least-recently-updated hot users past the cap. The first
     * entry of the recency-ordered LinkedHashMap is the least recently
     * updated - O(1) eviction and a pure function of update ORDER, which
     * is what makes replay reproduce the exact tier split.
     */
    private void enforceHotCapacity() {
        if (hotCapacity == null) {
            return;
        }
        while (userScores.size() > hotCapacity) {
            String coldestId = userScores.keySet().iterator().next();
            long coldestTs = userTimestamps.get(coldestId);
            int score = userScores.get(coldestId);
            int bound = (score / partitionSize) * partitionSize;
            if (partitions.containsKey(bound)) {
                route(bound, coldestId).removeUser(coldestId);
            }
            userScores.remove(coldestId);
            coldTier.put(coldestId, new ColdRecord(score, coldestTs));
            hotDemotions++;
        }
    }

    private List<SkipListSortedSetV3.Entry> coldEntriesSorted() {
        List<SkipListSortedSetV3.Entry> entries = new ArrayList<>();
        for (Map.Entry<String, ColdRecord> e : coldTier.entrySet()) {
            entries.add(new SkipListSortedSetV3.Entry(e.getKey(), e.getValue().score, e.getValue().timestamp));
        }
        entries.sort(null);
        return entries;
    }

    // -- core API (v1/v2-compatible signatures) -------------------------------

    /**
     * FR1: increment a player's score. v2's per-update anomaly cap
     * applies first, unchanged. Returns true when accepted.
     */
    public synchronized boolean incrementScore(String userId, int scoreIncrement, long timestamp) {
        if (maxIncrement != null && scoreIncrement > maxIncrement) {
            suspiciousRejected++;
            return false;
        }
        applyLocked(userId, scoreIncrement, timestamp);
        return true;
    }

    /** One accepted update: store, index, tier, log. */
    private void applyLocked(String userId, int scoreIncrement, long timestamp) {
        int currentScore;
        // Improvement #1: a cold user updating is promoted back to hot.
        // Their stored cold score is the base - promotion must not drop it.
        ColdRecord cold = coldTier.remove(userId);
        if (cold != null) {
            currentScore = cold.score;
            coldPromotions++;
        } else {
            currentScore = userScores.getOrDefault(userId, 0);
        }
        int newScore = currentScore + scoreIncrement;

        int oldBound = (currentScore / partitionSize) * partitionSize;
        int newBound = (newScore / partitionSize) * partitionSize;

        if (userScores.containsKey(userId) && oldBound != newBound) {
            List<SkipListSortedSetV3> oldPartition = partitions.get(oldBound);
            if (oldPartition != null) {
                route(oldBound, userId).removeUser(userId);
            }
        }

        // Re-insert so map order tracks update recency (improvement #1
        // demotion key), independent of caller-supplied timestamps.
        userScores.remove(userId);
        userScores.put(userId, newScore);
        userTimestamps.put(userId, timestamp);
        route(newBound, userId).updateScore(userId, newScore, timestamp);
        // v2 improvement #2: only accepted updates reach the durable log.
        eventLog.add(new ScoreEvent(userId, scoreIncrement, timestamp));
        enforceHotCapacity();
    }

    /**
     * FR2: global top-k. Improvement #1: unions both tiers (a real
     * deployment would merge two index scans; the sim sorts the cold
     * map).
     */
    public synchronized List<SkipListSortedSetV3.Entry> getTopK(int k) {
        if (k <= 0) {
            return new ArrayList<>();
        }
        List<SkipListSortedSetV3.Entry> result = new ArrayList<>();
        for (List<SkipListSortedSetV3> partition : partitions.values()) {
            int remaining = k - result.size();
            if (remaining <= 0) {
                break;
            }
            List<SkipListSortedSetV3.Entry> merged = mergedEntries(partition);
            result.addAll(merged.subList(0, Math.min(remaining, merged.size())));
        }
        if (coldTier.isEmpty()) {
            return result;
        }
        result.addAll(coldEntriesSorted());
        result.sort(null);
        return result.subList(0, Math.min(k, result.size()));
    }

    /**
     * FR3: exact global rank across both tiers. Cold users ranked above
     * a hot entry shift it down; a cold user counts everyone better in
     * both tiers.
     */
    public synchronized int getRank(String userId) {
        if (userScores.containsKey(userId)) {
            int rank = hotRank(userId);
            if (rank == -1) {
                return -1;
            }
            SkipListSortedSetV3.Entry self = new SkipListSortedSetV3.Entry(
                    userId, userScores.get(userId), userTimestamps.get(userId));
            int colderBetter = 0;
            for (Map.Entry<String, ColdRecord> e : coldTier.entrySet()) {
                if (new SkipListSortedSetV3.Entry(e.getKey(), e.getValue().score, e.getValue().timestamp)
                        .compareTo(self) < 0) {
                    colderBetter++;
                }
            }
            return rank + colderBetter;
        }
        ColdRecord cold = coldTier.get(userId);
        if (cold != null) {
            SkipListSortedSetV3.Entry self =
                    new SkipListSortedSetV3.Entry(userId, cold.score, cold.timestamp);
            int better = 0;
            for (List<SkipListSortedSetV3> partition : partitions.values()) {
                for (SkipListSortedSetV3.Entry e : mergedEntries(partition)) {
                    if (e.compareTo(self) < 0) {
                        better++;
                    }
                }
            }
            for (Map.Entry<String, ColdRecord> e : coldTier.entrySet()) {
                if (!e.getKey().equals(userId)
                        && new SkipListSortedSetV3.Entry(e.getKey(), e.getValue().score, e.getValue().timestamp)
                                .compareTo(self) < 0) {
                    better++;
                }
            }
            return better + 1;
        }
        return -1;
    }

    /**
     * FR4: relative rank window. Improvement #1: with a non-empty cold
     * tier the walk merges both tiers (sim scans the cold map;
     * production would union two index scans).
     */
    public synchronized List<SkipListSortedSetV3.Entry> getRelativeWindow(String userId, int radius) {
        int rank = getRank(userId);
        if (rank == -1) {
            return new ArrayList<>();
        }
        int minRank = Math.max(1, rank - radius);
        int maxRank = rank + radius;

        if (coldTier.isEmpty()) {
            // v2's walk, hot tier only.
            List<SkipListSortedSetV3.Entry> window = new ArrayList<>();
            int currentRank = 1;
            for (List<SkipListSortedSetV3> partition : partitions.values()) {
                for (SkipListSortedSetV3.Entry entry : mergedEntries(partition)) {
                    if (currentRank >= minRank && currentRank <= maxRank) {
                        window.add(entry);
                    }
                    if (currentRank > maxRank) {
                        return window;
                    }
                    currentRank++;
                }
            }
            return window;
        }

        List<SkipListSortedSetV3.Entry> merged = new ArrayList<>();
        for (List<SkipListSortedSetV3> partition : partitions.values()) {
            merged.addAll(mergedEntries(partition));
        }
        merged.addAll(coldEntriesSorted());
        merged.sort(null);
        int from = Math.min(minRank - 1, merged.size());
        int to = Math.min(maxRank, merged.size());
        return new ArrayList<>(merged.subList(from, to));
    }

    public synchronized Integer getScore(String userId) {
        Integer score = userScores.get(userId);
        if (score != null) {
            return score;
        }
        ColdRecord cold = coldTier.get(userId);
        return cold == null ? null : cold.score;
    }

    // -- v2 improvement #2: replay rebuild ------------------------------------

    /**
     * Rebuild the full ranking state from a durable event log. The
     * hot/cold split is a pure function of update order, so replaying
     * the same accepted updates in the same order restores the exact
     * tier membership and ranks. The social graph is not ranking state
     * and is preserved; counters measure work done, so a replay counts
     * its own promotions/demotions again.
     */
    public synchronized void replayLog(List<ScoreEvent> log) {
        partitions = new TreeMap<>(Collections.reverseOrder());
        userScores = new LinkedHashMap<>();
        userTimestamps = new HashMap<>();
        coldTier = new HashMap<>();
        eventLog = new ArrayList<>();
        for (ScoreEvent event : log) {
            // Replay mirrors applyLocked minus validation (the log only
            // ever holds accepted updates) and minus re-logging.
            int currentScore;
            ColdRecord cold = coldTier.remove(event.userId);
            if (cold != null) {
                currentScore = cold.score;
                // Counter parity with applyLocked: a replay counts its
                // own promotions, exactly like its own demotions.
                coldPromotions++;
            } else {
                currentScore = userScores.getOrDefault(event.userId, 0);
            }
            int newScore = currentScore + event.scoreIncrement;
            int oldBound = (currentScore / partitionSize) * partitionSize;
            int newBound = (newScore / partitionSize) * partitionSize;
            if (userScores.containsKey(event.userId) && oldBound != newBound) {
                List<SkipListSortedSetV3> oldPartition = partitions.get(oldBound);
                if (oldPartition != null) {
                    route(oldBound, event.userId).removeUser(event.userId);
                }
            }
            userScores.remove(event.userId);
            userScores.put(event.userId, newScore);
            userTimestamps.put(event.userId, event.timestamp);
            route(newBound, event.userId).updateScore(event.userId, newScore, event.timestamp);
            eventLog.add(event);
            enforceHotCapacity();
        }
    }

    // -- improvement #2: friends-only leaderboard ------------------------------

    public synchronized void setFriends(String userId, Set<String> friendIds) {
        friends.put(userId, new HashSet<>(friendIds));
    }

    /**
     * The user ranked against exactly their social graph (FOLLOW-UPS
     * Variants): O(1) score lookups per friend across both tiers, then
     * an in-memory sort - no global scan. Unknown users are skipped.
     */
    public synchronized List<SkipListSortedSetV3.Entry> getFriendsLeaderboard(String userId) {
        Set<String> group = new HashSet<>(friends.getOrDefault(userId, Collections.emptySet()));
        group.add(userId);
        List<SkipListSortedSetV3.Entry> entries = new ArrayList<>();
        for (String member : group) {
            Integer score = userScores.get(member);
            if (score != null) {
                entries.add(new SkipListSortedSetV3.Entry(member, score, userTimestamps.get(member)));
            } else {
                ColdRecord cold = coldTier.get(member);
                if (cold != null) {
                    entries.add(new SkipListSortedSetV3.Entry(member, cold.score, cold.timestamp));
                }
            }
        }
        entries.sort(null);
        return entries;
    }

    // -- improvement #3: batch ingest ------------------------------------------

    /**
     * Apply a batch of updates under one lock acquisition. Each item
     * faces the same maxIncrement validation as incrementScore(); the
     * returned list says which items were accepted. A batch larger than
     * maxBatchSize is rejected whole - nothing applies - and counted
     * (back-pressure).
     */
    public synchronized List<Boolean> submitBatch(List<ScoreEvent> updates) {
        if (maxBatchSize != null && updates.size() > maxBatchSize) {
            batchesRejected++;
            return new ArrayList<>(Collections.nCopies(updates.size(), Boolean.FALSE));
        }
        List<Boolean> accepted = new ArrayList<>();
        for (ScoreEvent event : updates) {
            if (maxIncrement != null && event.scoreIncrement > maxIncrement) {
                suspiciousRejected++;
                accepted.add(Boolean.FALSE);
                continue;
            }
            applyLocked(event.userId, event.scoreIncrement, event.timestamp);
            accepted.add(Boolean.TRUE);
        }
        return accepted;
    }

    // -- counters and test hooks -------------------------------------------------

    public long getSuspiciousRejected() {
        return suspiciousRejected;
    }

    public long getHotDemotions() {
        return hotDemotions;
    }

    public long getColdPromotions() {
        return coldPromotions;
    }

    public long getBatchesRejected() {
        return batchesRejected;
    }

    public synchronized List<ScoreEvent> getEventLog() {
        return new ArrayList<>(eventLog);
    }

    /** Test hook: number of users in the hot tier. */
    public synchronized int hotSize() {
        return userScores.size();
    }

    /** Test hook: number of users spilled to the cold tier. */
    public synchronized int coldSize() {
        return coldTier.size();
    }

    /** Test hook: ids currently in the cold tier. */
    public synchronized Set<String> coldTierIds() {
        return new HashSet<>(coldTier.keySet());
    }

    /** Test hook: number of sub-shards for a bound, 0 if absent. */
    public synchronized int subShardCount(int bound) {
        List<SkipListSortedSetV3> subs = partitions.get(bound);
        return subs == null ? 0 : subs.size();
    }
}
