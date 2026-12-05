import java.util.*;

/**
 * Tumbling-window sums with checkpoints and per-window event-id dedup.
 * snapshot() copies the window state, the watermark and the ids already counted. After a crash,
 * restore() that snapshot and replay the source from the snapshot position: events whose id was
 * already counted are ignored. Ids are kept only while the window that holds them is open.
 * This gives the same totals as a run with no crash only when no watermark advance happens between the
 * snapshot and the replay: restore() rewinds the watermark, and the late check runs before the dedup
 * check, so replayed events can be classified differently from the first time.
 */
public class CheckpointedAggregator {
    public static final class WindowTotal {
        public final long start;
        public final long end;
        public final long count;
        public final double total;

        WindowTotal(long start, long end, long count, double total) {
            this.start = start;
            this.end = end;
            this.count = count;
            this.total = total;
        }
    }

    public static final class Snapshot {
        final Long watermark;
        final Map<Long, double[]> windows = new TreeMap<>();
        final Map<Long, Set<String>> seen = new HashMap<>();

        Snapshot(Long watermark, Map<Long, double[]> windows, Map<Long, Set<String>> seen) {
            this.watermark = watermark;
            for (Map.Entry<Long, double[]> e : windows.entrySet()) {
                this.windows.put(e.getKey(), e.getValue().clone());
            }
            for (Map.Entry<Long, Set<String>> e : seen.entrySet()) {
                this.seen.put(e.getKey(), new HashSet<>(e.getValue()));
            }
        }
    }

    private final long windowSize;
    private final long allowedLateness;
    private Long watermark = null;
    private Map<Long, double[]> windows = new TreeMap<>(); // start -> {count, total}
    private Map<Long, Set<String>> seen = new HashMap<>();

    public CheckpointedAggregator(long windowSize, long allowedLateness) {
        if (windowSize <= 0) {
            throw new IllegalArgumentException("window_size must be positive");
        }
        if (allowedLateness < 0) {
            throw new IllegalArgumentException("allowed_lateness must not be negative");
        }
        this.windowSize = windowSize;
        this.allowedLateness = allowedLateness;
    }

    public CheckpointedAggregator(long windowSize) {
        this(windowSize, 0);
    }

    public Long getWatermark() {
        return watermark;
    }

    public int openWindowCount() {
        return windows.size();
    }

    public int trackedIdCount() {
        int n = 0;
        for (Set<String> ids : seen.values()) {
            n += ids.size();
        }
        return n;
    }

    /** Returns "counted", "duplicate" or "late". */
    public String processEvent(String eventId, long timestamp, double value) {
        if (watermark != null && timestamp < watermark - allowedLateness) {
            return "late";
        }
        long start = Math.floorDiv(timestamp, windowSize) * windowSize;
        Set<String> ids = seen.computeIfAbsent(start, k -> new HashSet<>());
        if (!ids.add(eventId)) {
            return "duplicate";
        }
        double[] state = windows.computeIfAbsent(start, k -> new double[2]);
        state[0] += 1;
        state[1] += value;
        return "counted";
    }

    public List<WindowTotal> advanceWatermark(long newWatermark) {
        List<WindowTotal> closed = new ArrayList<>();
        if (watermark != null && newWatermark <= watermark) {
            return closed;
        }
        watermark = newWatermark;
        for (Map.Entry<Long, double[]> e : windows.entrySet()) {
            long end = e.getKey() + windowSize;
            if (newWatermark >= end + allowedLateness) {
                closed.add(new WindowTotal(e.getKey(), end, (long) e.getValue()[0], e.getValue()[1]));
            }
        }
        for (WindowTotal w : closed) {
            windows.remove(w.start);
            seen.remove(w.start);
        }
        return closed;
    }

    public Snapshot snapshot() {
        return new Snapshot(watermark, windows, seen);
    }

    public void restore(Snapshot snapshot) {
        Snapshot copy = new Snapshot(snapshot.watermark, snapshot.windows, snapshot.seen);
        this.watermark = copy.watermark;
        this.windows = copy.windows;
        this.seen = copy.seen;
    }
}
