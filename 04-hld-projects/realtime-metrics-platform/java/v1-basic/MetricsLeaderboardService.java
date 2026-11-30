package metrics.v1;

import java.util.List;

/**
 * Leaderboard projection for metric-driven ranking use cases.
 */
interface LeaderboardProjection {
    void recordResult(String leaderboardId, String actorId, double score, long eventTimestampMs);
    List<LeaderboardEntry> topK(String leaderboardId, int k);
    LeaderboardSnapshot snapshot(String leaderboardId, int limit);
}

final class LeaderboardEntry {
    private final String actorId;
    private final double score;
    private final long updatedAtMs;

    LeaderboardEntry(String actorId, double score, long updatedAtMs) {
        this.actorId = actorId;
        this.score = score;
        this.updatedAtMs = updatedAtMs;
    }

    String actorId() { return actorId; }
    double score() { return score; }
    long updatedAtMs() { return updatedAtMs; }
}

final class LeaderboardSnapshot {
    private final String leaderboardId;
    private final List<LeaderboardEntry> entries;
    private final long computedAtMs;

    LeaderboardSnapshot(String leaderboardId, List<LeaderboardEntry> entries, long computedAtMs) {
        this.leaderboardId = leaderboardId;
        this.entries = entries;
        this.computedAtMs = computedAtMs;
    }

    String leaderboardId() { return leaderboardId; }
    List<LeaderboardEntry> entries() { return entries; }
    long computedAtMs() { return computedAtMs; }
}

/**
 * Service boundary for metric and activity leaderboards.
 */
public interface MetricsLeaderboardService {
    void ingestPoint(String metricName, String actorId, double value, long timestampMs);
    LeaderboardSnapshot getSnapshot(String leaderboardId, int limit);
}
