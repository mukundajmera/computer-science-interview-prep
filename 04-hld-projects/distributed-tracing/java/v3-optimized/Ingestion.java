package v3_optimized;

import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * v3-optimized ingestion path: trace-partitioned routing + durable writer.
 *
 * Two optimizations the docs name:
 *
 * 1. Partition by trace_id (PITFALLS "Partitioning Kafka Randomly Instead
 *    of by trace_id", FOLLOW-UPS #2): TracePartitioner routes every span
 *    of a trace to the same ingestion worker (md5 of trace_id, stable
 *    across processes), so each worker's local tail-sampling buffer
 *    always sees the whole trace and sampling decisions never fragment.
 *
 * 2. Durable buffered writer between sampling and storage (PITFALLS
 *    "Writing Spans Directly from Collectors to ClickHouse Without a
 *    Buffer"): kept spans are appended to a spool and flushed by
 *    flushToStorage(); when storage degrades (failure injection) the
 *    spans stay spooled and drain on recovery - no telemetry loss. The
 *    spool stands in for a durable log (Kafka): it is in-memory here, so
 *    a worker crash loses the spooled spans; the design point is that a
 *    STORAGE outage never loses them.
 *    SpanStore deduplicates on (trace_id, span_id) at write time, the
 *    ReplacingMergeTree stand-in, so an at-least-once replay of the spool
 *    never double-writes.
 */
public final class Ingestion {
    private Ingestion() {
    }

    public static class StorageUnavailableException extends RuntimeException {
        public StorageUnavailableException(String message) {
            super(message);
        }
    }

    /** Columnar-store stand-in with write-time dedup on (trace_id, span_id)
     * (ReplacingMergeTree semantics: replayed flushes replace, not duplicate). */
    public static class SpanStore {
        private final Map<String, Span> spans = new LinkedHashMap<>();
        private int failNext = 0;

        public void injectFailures(int count) {
            this.failNext = count;
        }

        public void writeBatch(List<Span> batch) {
            if (failNext > 0) {
                failNext--;
                throw new StorageUnavailableException("simulated storage degradation");
            }
            for (Span span : batch) {
                spans.put(span.getTraceId() + "" + span.getSpanId(), span);
            }
        }

        public List<Span> allSpans() {
            return new ArrayList<>(spans.values());
        }

        public int count() {
            return spans.size();
        }
    }

    /** The durable Kafka-buffer stand-in between the sampler and storage:
     * a spool that survives storage outages and drains on recovery. */
    public static class BufferedSpanWriter {
        private final SpanStore store;
        private final List<Span> spool = new ArrayList<>();
        private long flushedSpanCount = 0;

        public BufferedSpanWriter(SpanStore store) {
            this.store = store;
        }

        public void append(List<Span> spans) {
            spool.addAll(spans);
        }

        public int spoolDepth() {
            return spool.size();
        }

        public long getFlushedSpanCount() {
            return flushedSpanCount;
        }

        /** Writes every spooled span. On a storage outage nothing is
         * dropped: the unwritten remainder stays spooled for the next
         * attempt. */
        public int flushToStorage() {
            List<Span> remaining = new ArrayList<>(spool);
            int written = 0;
            try {
                store.writeBatch(remaining);
                written = remaining.size();
                remaining.clear();
            } catch (StorageUnavailableException e) {
                written = 0;
            }
            spool.clear();
            spool.addAll(remaining);
            flushedSpanCount += written;
            return written;
        }
    }

    /** Stable md5(trace_id) -> partition routing: every span of a trace
     * lands on the same worker, whatever process routes it (never a
     * runtime-dependent hash). */
    public static class TracePartitioner {
        private final int partitionCount;

        public TracePartitioner(int partitionCount) {
            if (partitionCount < 1) {
                throw new IllegalArgumentException("partitionCount must be positive");
            }
            this.partitionCount = partitionCount;
        }

        public int partitionFor(String traceId) {
            try {
                byte[] digest = MessageDigest.getInstance("MD5").digest(traceId.getBytes("UTF-8"));
                long first4 = ByteBuffer.wrap(digest, 0, 4).getInt() & 0xFFFFFFFFL;
                return (int) (first4 % partitionCount);
            } catch (NoSuchAlgorithmException | java.io.UnsupportedEncodingException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    /** One consumer-group member: a v3 bounded tail sampler plus a shared
     * durable writer. */
    public static class IngestionWorker {
        public final int workerId;
        public final TailSampler sampler;
        private final BufferedSpanWriter writer;

        IngestionWorker(int workerId, TailSampler sampler, BufferedSpanWriter writer) {
            this.workerId = workerId;
            this.sampler = sampler;
            this.writer = writer;
        }

        public boolean ingest(Span span) {
            boolean accepted = sampler.ingest(span);
            // A bounded sampler force-flushes the oldest window when the
            // bound is hit; the kept spans must reach the writer, never
            // be lost.
            List<Span> forced = sampler.drainForcedKept();
            if (!forced.isEmpty()) {
                writer.append(forced);
            }
            return accepted;
        }

        public int flushExpired() {
            int kept = 0;
            for (List<Span> spans : sampler.flushExpired().values()) {
                writer.append(spans);
                kept += spans.size();
            }
            return kept;
        }
    }

    /** The partitioned worker fleet: route each span to its trace's worker. */
    public static class IngestionPipeline {
        public final TracePartitioner partitioner;
        public final SpanStore store;
        public final BufferedSpanWriter writer;
        private final List<IngestionWorker> workers = new ArrayList<>();

        public IngestionPipeline(int partitionCount, long latencyThresholdNs, long windowNs,
                                 LongSupplier clock, long maxBufferedSpansPerWorker,
                                 SpanStore store) {
            this.partitioner = new TracePartitioner(partitionCount);
            this.store = store;
            this.writer = new BufferedSpanWriter(store);
            for (int i = 0; i < partitionCount; i++) {
                workers.add(new IngestionWorker(i,
                        new TailSampler(latencyThresholdNs, windowNs, clock, maxBufferedSpansPerWorker),
                        writer));
            }
        }

        public IngestionPipeline(int partitionCount, long latencyThresholdNs) {
            this(partitionCount, latencyThresholdNs, 30_000_000_000L, System::nanoTime, -1,
                    new SpanStore());
        }

        public List<IngestionWorker> getWorkers() {
            return workers;
        }

        public IngestionWorker workerFor(String traceId) {
            return workers.get(partitioner.partitionFor(traceId));
        }

        public boolean ingest(Span span) {
            return workerFor(span.getTraceId()).ingest(span);
        }

        public int flushExpired() {
            int kept = 0;
            for (IngestionWorker worker : workers) {
                kept += worker.flushExpired();
            }
            return kept;
        }

        public int flushToStorage() {
            return writer.flushToStorage();
        }
    }
}
