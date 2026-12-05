import java.util.*;

/**
 * Session windows: a session grows while events keep arriving within gap of each other.
 * An event at time t covers [t, t + gap). Overlapping sessions merge. A session closes once the
 * watermark reaches end + allowedLateness. An event older than watermark - allowedLateness is
 * dropped, the same rule as the v1 sliding windows.
 */
public class SessionWindowAggregator {
    public static final class SessionResult {
        public final String key;
        public final long start;
        public final long end; // exclusive: last event time + gap
        public final long count;
        public final double total;

        SessionResult(String key, long start, long end, long count, double total) {
            this.key = key;
            this.start = start;
            this.end = end;
            this.count = count;
            this.total = total;
        }
    }

    private static final class Session {
        long start;
        long last;
        long count;
        double total;

        Session(long start, long last, long count, double total) {
            this.start = start;
            this.last = last;
            this.count = count;
            this.total = total;
        }
    }

    private final long gap;
    private final long allowedLateness;
    private Long watermark = null;
    private final Map<String, List<Session>> sessions = new HashMap<>();

    public SessionWindowAggregator(long gap, long allowedLateness) {
        if (gap <= 0) {
            throw new IllegalArgumentException("gap must be positive");
        }
        if (allowedLateness < 0) {
            throw new IllegalArgumentException("allowed_lateness must not be negative");
        }
        this.gap = gap;
        this.allowedLateness = allowedLateness;
    }

    public SessionWindowAggregator(long gap) {
        this(gap, 0);
    }

    public Long getWatermark() {
        return watermark;
    }

    /** Returns false when the event is dropped as too late. */
    public boolean processEvent(String key, long timestamp, double value) {
        if (watermark != null && timestamp < watermark - allowedLateness) {
            return false;
        }
        Session merged = new Session(timestamp, timestamp, 1, value);
        List<Session> keep = new ArrayList<>();
        for (Session s : sessions.getOrDefault(key, new ArrayList<>())) {
            boolean overlaps = timestamp < s.last + gap && timestamp + gap > s.start;
            if (overlaps) {
                merged = new Session(Math.min(merged.start, s.start), Math.max(merged.last, s.last),
                        merged.count + s.count, merged.total + s.total);
            } else {
                keep.add(s);
            }
        }
        keep.add(merged);
        keep.sort(Comparator.comparingLong(s -> s.start));
        sessions.put(key, keep);
        return true;
    }

    public boolean processEvent(String key, long timestamp) {
        return processEvent(key, timestamp, 1.0);
    }

    public List<SessionResult> advanceWatermark(long newWatermark) {
        List<SessionResult> results = new ArrayList<>();
        if (watermark != null && newWatermark <= watermark) {
            return results;
        }
        watermark = newWatermark;
        for (String key : new ArrayList<>(sessions.keySet())) {
            List<Session> open = new ArrayList<>();
            for (Session s : sessions.get(key)) {
                long end = s.last + gap;
                if (newWatermark >= end + allowedLateness) {
                    results.add(new SessionResult(key, s.start, end, s.count, s.total));
                } else {
                    open.add(s);
                }
            }
            if (open.isEmpty()) {
                sessions.remove(key);
            } else {
                sessions.put(key, open);
            }
        }
        results.sort(Comparator.<SessionResult>comparingLong(r -> r.start).thenComparing(r -> r.key));
        return results;
    }

    public int openSessionCount() {
        int n = 0;
        for (List<Session> v : sessions.values()) {
            n += v.size();
        }
        return n;
    }
}
