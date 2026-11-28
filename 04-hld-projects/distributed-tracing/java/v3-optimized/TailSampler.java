package v3_optimized;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * v3-optimized tail sampler: bounded worker memory with back-pressure.
 *
 * v2's tail sampler (dedup, injectable clock, windowed evaluation,
 * late-span fragments) is preserved. The v3 change answers PITFALLS
 * "Ignoring In-Memory Tail-Sampling Loss During Worker Crashes and
 * Rebalances": the buffer is now bounded by maxBufferedSpans. When a new
 * span would exceed the bound, the OLDEST open window is force-evaluated
 * early (the usual keep/drop decision, just before its window elapsed)
 * instead of dropping the new span or growing memory without limit.
 * forcedFlushCount exposes the back-pressure rate so an operator can
 * alarm on it. Kept spans from a forced flush are never discarded: they
 * accumulate in forcedKept and the ingestion worker drains them into the
 * durable writer (drainForcedKept).
 *
 * Two documented consequences. A forced flush releases the trace's dedup
 * memory like any evaluation, so later spans of the same trace open a
 * fresh fragment buffer evaluated on its own merits: a trace can
 * legitimately be kept in two fragments, or kept early and have a later
 * fast fragment dropped. And the crash-window trade-off is unchanged:
 * spans buffered in worker RAM are still lost on a crash; the bound caps
 * how many.
 */
public class TailSampler {
    private static final long DEFAULT_WINDOW_NS = 30_000_000_000L;

    private final Map<String, List<Span>> buffers = new ConcurrentHashMap<>();
    private final Map<String, Long> firstSeenNs = new ConcurrentHashMap<>();
    private final Set<String> seenIds = ConcurrentHashMap.newKeySet();
    private final long latencyThresholdNs;
    private final long windowNs;
    private final LongSupplier clock;
    private final long maxBufferedSpans;
    private long forcedFlushCount = 0;
    // Kept spans from forced flushes, oldest first. The ingestion worker
    // drains this into the durable writer; never discarded.
    private final List<Span> forcedKept = new ArrayList<>();

    public TailSampler(long latencyThresholdNs) {
        this(latencyThresholdNs, DEFAULT_WINDOW_NS, System::nanoTime);
    }

    public TailSampler(long latencyThresholdNs, long windowNs, LongSupplier clock) {
        this(latencyThresholdNs, windowNs, clock, -1);
    }

    /** maxBufferedSpans < 0 means unbounded (v2 behavior). */
    public TailSampler(long latencyThresholdNs, long windowNs, LongSupplier clock,
                       long maxBufferedSpans) {
        this.latencyThresholdNs = latencyThresholdNs;
        this.windowNs = windowNs;
        this.clock = clock;
        this.maxBufferedSpans = maxBufferedSpans;
    }

    /**
     * Buffers the span. Returns false without buffering when the span is an
     * at-least-once replay duplicate (improvement #2).
     */
    public boolean ingest(Span span) {
        String key = span.getTraceId() + "" + span.getSpanId();
        if (!seenIds.add(key)) {
            return false;
        }
        firstSeenNs.putIfAbsent(span.getTraceId(), clock.getAsLong());
        buffers.computeIfAbsent(span.getTraceId(), k -> new ArrayList<>()).add(span);
        enforceBound();
        return true;
    }

    /** Total spans buffered across all traces on this worker. */
    public int bufferedSpanCount() {
        int total = 0;
        for (List<Span> spans : buffers.values()) {
            total += spans.size();
        }
        return total;
    }

    /** Windows force-evaluated early by the memory bound (back-pressure). */
    public long getForcedFlushCount() {
        return forcedFlushCount;
    }

    /**
     * Force-evaluates oldest windows until the buffer is back under the
     * bound. Force-flushed traces get the normal keep/drop decision early
     * (never silently dropped); the counter is the back-pressure signal.
     */
    private void enforceBound() {
        if (maxBufferedSpans < 0) {
            return;
        }
        while (bufferedSpanCount() > maxBufferedSpans && !firstSeenNs.isEmpty()) {
            String oldest = null;
            long oldestNs = Long.MAX_VALUE;
            for (Map.Entry<String, Long> entry : firstSeenNs.entrySet()) {
                if (entry.getValue() < oldestNs) {
                    oldestNs = entry.getValue();
                    oldest = entry.getKey();
                }
            }
            List<Span> kept = evaluateWindow(oldest);
            if (!kept.isEmpty()) {
                forcedKept.addAll(kept);
            }
            forcedFlushCount++;
        }
    }

    /** Hands the force-flushed kept spans to the caller (the ingestion
     * worker appends them to the durable writer) and clears the list. */
    public List<Span> drainForcedKept() {
        List<Span> kept = new ArrayList<>(forcedKept);
        forcedKept.clear();
        return kept;
    }

    private boolean shouldKeep(List<Span> spans) {
        long maxDuration = 0;
        for (Span span : spans) {
            if (span.isError()) {
                return true;
            }
            if (span.getDurationNs() > maxDuration) {
                maxDuration = span.getDurationNs();
            }
        }
        return maxDuration > latencyThresholdNs;
    }

    /**
     * Closes the buffer for traceId and applies the keep/drop decision.
     * After this, the trace's dedup memory is released, so a late-arriving
     * span opens a fresh fragment buffer (improvement #3).
     */
    public List<Span> evaluateWindow(String traceId) {
        List<Span> spans = buffers.remove(traceId);
        firstSeenNs.remove(traceId);
        seenIds.removeIf(key -> key.startsWith(traceId + ""));
        if (spans == null || spans.isEmpty()) {
            return new ArrayList<>();
        }
        return shouldKeep(spans) ? spans : new ArrayList<>();
    }

    /**
     * Evaluates every buffer whose window has elapsed (improvement #3).
     * Returns traceId -> kept spans (empty list for dropped traces).
     */
    public Map<String, List<Span>> flushExpired() {
        long now = clock.getAsLong();
        Map<String, List<Span>> flushed = new HashMap<>();
        for (Map.Entry<String, Long> entry : firstSeenNs.entrySet()) {
            if (now - entry.getValue() >= windowNs) {
                flushed.put(entry.getKey(), evaluateWindow(entry.getKey()));
            }
        }
        return flushed;
    }

    /**
     * Worker crash: in-memory buffers, window timestamps and dedup state
     * are all lost (PITFALLS "Ignoring In-Memory Tail-Sampling Loss").
     */
    public void crash() {
        buffers.clear();
        firstSeenNs.clear();
        seenIds.clear();
    }

    /** Test visibility into how many spans a trace currently buffers. */
    public int bufferedSpanCount(String traceId) {
        List<Span> spans = buffers.get(traceId);
        return spans == null ? 0 : spans.size();
    }
}
