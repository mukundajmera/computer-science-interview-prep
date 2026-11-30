package metrics.v1;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * In-memory v1 core for the realtime metrics platform: an ingest path,
 * fixed-size tumbling-window aggregation, and a query API over the
 * resulting rollups. Also implements the LeaderboardProjection contract,
 * so the leaderboard snapshot is materialized from the same rollups.
 *
 * Semantics (same as the Python v1):
 * - Every ingested point lands in exactly one tumbling window:
 *   windowStart = timestampMs - floorMod(timestampMs, windowSizeMs).
 * - Rollups are per (metric, windowStart, actor): running sum and count.
 * - A leaderboard id IS a metric name in v1 (documented mapping); an
 *   actor's leaderboard score is the sum over all of that metric's
 *   windows, ranked score-desc with actorId-asc tie-break.
 * - queryRollups returns per-window totals (summed across actors) for
 *   windows intersecting [fromMs, toMs), ordered by window start.
 */
public final class InMemoryMetricsLeaderboardService
        implements MetricsLeaderboardService, LeaderboardProjection {

    private static final long DEFAULT_WINDOW_MS = 60_000L;

    private static final class ActorCell {
        double sum;
        long count;
    }

    private final long windowSizeMs;
    private final LongSupplier clockMs;
    // metric -> windowStart -> actor -> cell
    private final Map<String, Map<Long, Map<String, ActorCell>>> rollups = new HashMap<>();
    // metric -> actor -> latest event timestamp seen
    private final Map<String, Map<String, Long>> lastEventMs = new HashMap<>();

    public InMemoryMetricsLeaderboardService() {
        this(DEFAULT_WINDOW_MS, System::currentTimeMillis);
    }

    public InMemoryMetricsLeaderboardService(long windowSizeMs, LongSupplier clockMs) {
        if (windowSizeMs <= 0) {
            throw new IllegalArgumentException("window size must be > 0");
        }
        this.windowSizeMs = windowSizeMs;
        this.clockMs = clockMs;
    }

    // --- ingest path ----------------------------------------------------------
    @Override
    public synchronized void ingestPoint(String metricName, String actorId, double value,
                                         long timestampMs) {
        long windowStart = timestampMs - Math.floorMod(timestampMs, windowSizeMs);
        ActorCell cell = rollups.computeIfAbsent(metricName, k -> new HashMap<>())
                .computeIfAbsent(windowStart, k -> new HashMap<>())
                .computeIfAbsent(actorId, k -> new ActorCell());
        cell.sum += value;
        cell.count++;
        Map<String, Long> latest = lastEventMs.computeIfAbsent(metricName, k -> new HashMap<>());
        latest.merge(actorId, timestampMs, Math::max);
    }

    // --- query API over rollups -----------------------------------------------
    /** Per-window totals for a metric, windows intersecting [fromMs, toMs), by start. */
    public synchronized List<WindowRollup> queryRollups(String metricName, long fromMs, long toMs) {
        Map<Long, Map<String, ActorCell>> byWindow =
                rollups.getOrDefault(metricName, Map.of());
        List<WindowRollup> out = new ArrayList<>();
        for (Map.Entry<Long, Map<String, ActorCell>> window : byWindow.entrySet()) {
            long start = window.getKey();
            long end = start + windowSizeMs;
            if (start < toMs && end > fromMs) {
                double total = 0.0;
                long count = 0;
                for (ActorCell cell : window.getValue().values()) {
                    total += cell.sum;
                    count += cell.count;
                }
                out.add(new WindowRollup(metricName, start, end, total, count));
            }
        }
        out.sort((a, b) -> Long.compare(a.windowStartMs(), b.windowStartMs()));
        return out;
    }

    /** All-time ranked entries for a metric, score-desc then actorId-asc, capped at limit. */
    private List<LeaderboardEntry> ranked(String metricName, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        Map<String, Long> latest = lastEventMs.getOrDefault(metricName, Map.of());
        Map<String, Double> totals = new HashMap<>();
        for (Map<String, ActorCell> window :
                rollups.getOrDefault(metricName, Map.of()).values()) {
            for (Map.Entry<String, ActorCell> e : window.entrySet()) {
                totals.merge(e.getKey(), e.getValue().sum, Double::sum);
            }
        }
        List<LeaderboardEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Double> e : totals.entrySet()) {
            entries.add(new LeaderboardEntry(e.getKey(), e.getValue(),
                    latest.getOrDefault(e.getKey(), 0L)));
        }
        entries.sort((a, b) -> {
            int byScore = Double.compare(b.score(), a.score());
            return byScore != 0 ? byScore : a.actorId().compareTo(b.actorId());
        });
        return new ArrayList<>(entries.subList(0, Math.min(limit, entries.size())));
    }

    // --- MetricsLeaderboardService boundary -----------------------------------
    @Override
    public synchronized LeaderboardSnapshot getSnapshot(String leaderboardId, int limit) {
        return new LeaderboardSnapshot(leaderboardId, ranked(leaderboardId, limit),
                clockMs.getAsLong());
    }

    // --- LeaderboardProjection -------------------------------------------------
    @Override
    public void recordResult(String leaderboardId, String actorId, double score,
                             long eventTimestampMs) {
        ingestPoint(leaderboardId, actorId, score, eventTimestampMs);
    }

    @Override
    public List<LeaderboardEntry> topK(String leaderboardId, int k) {
        return ranked(leaderboardId, k);
    }

    @Override
    public LeaderboardSnapshot snapshot(String leaderboardId, int limit) {
        return getSnapshot(leaderboardId, limit);
    }
}
