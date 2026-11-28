import org.junit.jupiter.api.Test;

import v3_optimized.DAGAssembler;
import v3_optimized.Ingestion;
import v3_optimized.Span;
import v3_optimized.TailSampler;
import v3_optimized.TraceDAGNode;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.LongSupplier;

import static org.junit.jupiter.api.Assertions.*;

public class DistributedTracingV3Test {
    private static final long NS = 1_000_000_000L; // one second in nanoseconds

    private static class FakeClock implements LongSupplier {
        long now = 1_000_000_000_000L;

        @Override
        public long getAsLong() {
            return now;
        }

        void advance(long ns) {
            now += ns;
        }
    }

    private static Span span(String traceId, String spanId, String parent,
                             long duration, boolean error) {
        return new Span(traceId, spanId, parent, "svc", "op", 0, duration,
                Collections.emptyMap(), error);
    }

    private static Span span(String traceId, String spanId) {
        return span(traceId, spanId, null, 100_000_000L, false);
    }

    // --- Parity tests: v3 must keep every v1/v2 guarantee. ---

    @Test
    public void testTailSamplerDropsNormalTrace() {
        TailSampler sampler = new TailSampler(NS);
        sampler.ingest(span("trace1", "span1", null, 500_000_000L, false));
        assertTrue(sampler.evaluateWindow("trace1").isEmpty());
    }

    @Test
    public void testTailSamplerKeepsErrorTrace() {
        TailSampler sampler = new TailSampler(NS);
        sampler.ingest(span("trace2", "span1", null, 500_000_000L, false));
        sampler.ingest(span("trace2", "span2", "span1", 100_000_000L, true));
        assertEquals(2, sampler.evaluateWindow("trace2").size());
    }

    @Test
    public void testTailSamplerKeepsSlowTrace() {
        TailSampler sampler = new TailSampler(NS);
        sampler.ingest(span("trace3", "span1", null, 2 * NS, false));
        assertEquals(1, sampler.evaluateWindow("trace3").size());
    }

    @Test
    public void testIngestDeduplicatesReplays() {
        TailSampler sampler = new TailSampler(NS);
        assertTrue(sampler.ingest(span("t", "s1", null, 2 * NS, false)));
        assertFalse(sampler.ingest(span("t", "s1", null, 2 * NS, false)));
        assertEquals(1, sampler.evaluateWindow("t").size());
    }

    @Test
    public void testWindowExpiryFlushes() {
        FakeClock clock = new FakeClock();
        TailSampler sampler = new TailSampler(NS, 30 * NS, clock);
        sampler.ingest(span("t", "s1", null, 2 * NS, false));
        assertTrue(sampler.flushExpired().isEmpty());
        clock.advance(31 * NS);
        assertEquals(1, sampler.flushExpired().get("t").size());
    }

    @Test
    public void testLateSpanOpensFragmentWindow() {
        FakeClock clock = new FakeClock();
        TailSampler sampler = new TailSampler(NS, 10 * NS, clock);
        sampler.ingest(span("t", "s1", null, 100, false));
        sampler.evaluateWindow("t");
        // After evaluation the dedup memory is released: a late span is a
        // fresh fragment evaluated on its own merits.
        assertTrue(sampler.ingest(span("t", "s1", null, 2 * NS, false)));
        assertEquals(1, sampler.evaluateWindow("t").size());
    }

    @Test
    public void testDagAssemblyWithClockSkewClamping() {
        DAGAssembler assembler = new DAGAssembler();
        Span parent = new Span("t", "p", null, "svc", "op", 100, 500,
                Collections.emptyMap(), false);
        // Child timeline skewed outside the parent's boundaries.
        Span child = new Span("t", "c", "p", "svc", "op", 50, 600,
                Collections.emptyMap(), false);
        List<TraceDAGNode> roots = assembler.assemble(List.of(child, parent));
        assertEquals(1, roots.size());
        TraceDAGNode node = roots.get(0).getChildren().get(0);
        assertEquals(100, node.getAdjustedStartNs());
        assertEquals(600, node.getAdjustedEndNs());
    }

    @Test
    public void testDagAssemblyDeduplicatesReplays() {
        DAGAssembler assembler = new DAGAssembler();
        List<TraceDAGNode> roots = assembler.assemble(
                List.of(span("t", "s1", null, 100, false), span("t", "s1", null, 100, false)));
        assertEquals(1, roots.size());
    }

    @Test
    public void testCrashLosesBufferedState() {
        TailSampler sampler = new TailSampler(NS);
        sampler.ingest(span("t", "s1", null, 2 * NS, false));
        sampler.crash();
        assertEquals(0, sampler.bufferedSpanCount());
        assertTrue(sampler.evaluateWindow("t").isEmpty());
    }

    // --- v3 item: bounded worker memory with oldest-first forced flush. ---

    @Test
    public void testBoundForceFlushesOldestWindow() {
        FakeClock clock = new FakeClock();
        TailSampler sampler = new TailSampler(NS, 30 * NS, clock, 2);
        sampler.ingest(span("t1", "a", null, 2 * NS, false));
        clock.advance(1);
        sampler.ingest(span("t2", "b", null, 100, false));
        clock.advance(1);
        // The third span exceeds the bound: t1's window is force-evaluated
        // EARLY (normal keep decision, so the slow trace is kept), and the
        // new span is still buffered.
        sampler.ingest(span("t3", "c", null, 100, false));
        assertEquals(2, sampler.bufferedSpanCount());
        assertEquals(1, sampler.getForcedFlushCount());
        assertEquals(0, sampler.bufferedSpanCount("t1"));
        assertEquals(1, sampler.bufferedSpanCount("t2"));
        assertEquals(1, sampler.bufferedSpanCount("t3"));
    }

    @Test
    public void testForcedFlushAppliesNormalKeepDropDecision() {
        FakeClock clock = new FakeClock();
        TailSampler sampler = new TailSampler(NS, 30 * NS, clock, 1);
        sampler.ingest(span("slow", "a", null, 2 * NS, false));
        sampler.ingest(span("normal", "b", null, 100, false)); // force-flushes "slow" (kept)
        sampler.ingest(span("normal2", "c", null, 100, false)); // force-flushes "normal" (dropped)
        assertEquals(2, sampler.getForcedFlushCount());
        // "normal" was force-evaluated and dropped: its window is gone.
        assertEquals(0, sampler.bufferedSpanCount("normal"));
    }

    @Test
    public void testUnboundedByDefault() {
        TailSampler sampler = new TailSampler(NS);
        for (int i = 0; i < 100; i++) {
            sampler.ingest(span("t" + i, "s"));
        }
        assertEquals(100, sampler.bufferedSpanCount());
        assertEquals(0, sampler.getForcedFlushCount());
    }

    // --- v3 items: trace_id partitioning + durable buffered writer. ---

    @Test
    public void testSameTraceAlwaysSameWorker() {
        Ingestion.IngestionPipeline pipeline = new Ingestion.IngestionPipeline(4, NS);
        Ingestion.IngestionWorker worker = pipeline.workerFor("trace-x");
        for (int i = 0; i < 5; i++) {
            assertSame(worker, pipeline.workerFor("trace-x"));
        }
    }

    @Test
    public void testAllSpansOfATraceStayOnOneWorker() {
        Ingestion.IngestionPipeline pipeline = new Ingestion.IngestionPipeline(2, NS);
        for (int i = 0; i < 5; i++) {
            pipeline.ingest(span("trace-1", "s" + i, null, 2 * NS, false));
        }
        List<Integer> counts = new java.util.ArrayList<>();
        for (Ingestion.IngestionWorker w : pipeline.getWorkers()) {
            counts.add(w.sampler.bufferedSpanCount());
        }
        Collections.sort(counts);
        assertEquals(List.of(0, 5), counts);
    }

    @Test
    public void testPartitioningIsStableAcrossInstances() {
        // md5 routing: a different process (new partitioner) routes
        // identically, and matches the Python track's md5 exactly.
        Ingestion.TracePartitioner p1 = new Ingestion.TracePartitioner(8);
        Ingestion.TracePartitioner p2 = new Ingestion.TracePartitioner(8);
        for (String tid : new String[]{"a", "b", "trace-1", "xyz-123"}) {
            assertEquals(p1.partitionFor(tid), p2.partitionFor(tid));
        }
        assertEquals(5, p1.partitionFor("trace-1")); // md5("trace-1")[:4] % 8, same as Python
    }

    @Test
    public void testSpansSpreadAcrossPartitions() {
        Ingestion.TracePartitioner p = new Ingestion.TracePartitioner(4);
        Set<Integer> partitions = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            partitions.add(p.partitionFor("trace-" + i));
        }
        assertTrue(partitions.size() > 1);
    }

    @Test
    public void testEndToEndSampleAndStore() {
        FakeClock clock = new FakeClock();
        Ingestion.SpanStore store = new Ingestion.SpanStore();
        Ingestion.IngestionPipeline pipeline =
                new Ingestion.IngestionPipeline(2, NS, 30 * NS, clock, -1, store);
        pipeline.ingest(span("err-trace", "s1", null, 100, true));
        pipeline.ingest(span("normal", "s2", null, 100, false));
        clock.advance(31 * NS);
        pipeline.flushExpired();
        assertEquals(1, pipeline.writer.spoolDepth()); // only the error trace kept
        assertEquals(1, pipeline.flushToStorage());
        assertEquals(1, store.count());
    }

    @Test
    public void testStorageOutageLosesNothingAndDrainsOnRecovery() {
        FakeClock clock = new FakeClock();
        Ingestion.SpanStore store = new Ingestion.SpanStore();
        Ingestion.IngestionPipeline pipeline =
                new Ingestion.IngestionPipeline(2, NS, 30 * NS, clock, -1, store);
        pipeline.ingest(span("err", "s1", null, 100, true));
        clock.advance(31 * NS);
        pipeline.flushExpired();

        store.injectFailures(2);
        assertEquals(0, pipeline.flushToStorage()); // outage: nothing written
        assertEquals(1, pipeline.writer.spoolDepth()); // nothing lost
        assertEquals(0, pipeline.flushToStorage());
        assertEquals(1, pipeline.flushToStorage()); // recovered: backlog drains
        assertEquals(0, pipeline.writer.spoolDepth());
        assertEquals(1, store.count());
    }

    @Test
    public void testReplayedFlushDoesNotDoubleWrite() {
        // At-least-once spool replay: the store dedups on (trace_id, span_id).
        Ingestion.SpanStore store = new Ingestion.SpanStore();
        List<Span> spans = List.of(span("t", "s1", null, 100, true), span("t", "s2", "s1", 100, false));
        store.writeBatch(spans);
        store.writeBatch(spans); // replay
        assertEquals(2, store.count());
    }

    @Test
    public void testBoundedMemoryAppliesPerWorker() {
        FakeClock clock = new FakeClock();
        Ingestion.IngestionPipeline pipeline =
                new Ingestion.IngestionPipeline(2, NS, 30 * NS, clock, 1,
                        new Ingestion.SpanStore());
        pipeline.ingest(span("t1", "a"));
        pipeline.ingest(span("t2", "b"));
        for (Ingestion.IngestionWorker w : pipeline.getWorkers()) {
            assertTrue(w.sampler.bufferedSpanCount() <= 1);
        }
    }

    // --- Review round 2: force-flushed KEPT traces reach the writer/store,
    // and the forced-flush fragment semantics are pinned. ---

    @Test
    public void testKeptErrorTraceReachesStoreUnderBound() {
        // Bounded pipeline: an error trace force-flushed by back-pressure
        // must still be stored - never silently lost.
        FakeClock clock = new FakeClock();
        Ingestion.SpanStore store = new Ingestion.SpanStore();
        Ingestion.IngestionPipeline pipeline =
                new Ingestion.IngestionPipeline(1, NS, 30 * NS, clock, 1, store);
        pipeline.ingest(span("slow", "a", null, 2 * NS, false));
        clock.advance(1);
        pipeline.ingest(span("other", "b", null, 100, false)); // forces "slow" out early
        assertEquals(1, pipeline.workerFor("slow").sampler.getForcedFlushCount());
        // The kept slow trace is already spooled, before any window elapses.
        assertEquals(1, pipeline.writer.spoolDepth());
        clock.advance(31 * NS);
        pipeline.flushExpired(); // "other" is fast: dropped
        assertEquals(1, pipeline.flushToStorage());
        assertEquals(1, store.count());
        assertEquals("slow", store.allSpans().get(0).getTraceId());
    }

    @Test
    public void testBareSamplerDrainsForcedKept() {
        FakeClock clock = new FakeClock();
        TailSampler sampler = new TailSampler(NS, 30 * NS, clock, 1);
        sampler.ingest(span("slow", "a", null, 2 * NS, false));
        clock.advance(1);
        sampler.ingest(span("other", "b", null, 100, false));
        List<Span> drained = sampler.drainForcedKept();
        assertEquals(1, drained.size());
        assertEquals("slow", drained.get(0).getTraceId());
        assertTrue(sampler.drainForcedKept().isEmpty()); // drained once
    }

    @Test
    public void testForceFlushedTraceContinuesAsNewFragment() {
        // Documented behavior: a forced flush releases the trace's dedup
        // memory, so later spans of the same trace open a fresh fragment
        // buffer evaluated on its own merits.
        FakeClock clock = new FakeClock();
        TailSampler sampler = new TailSampler(NS, 30 * NS, clock, 1);
        sampler.ingest(span("slow", "root", null, 2 * NS, false));
        clock.advance(1);
        sampler.ingest(span("other", "b", null, 100, false)); // force-flushes "slow"
        assertEquals(1, sampler.drainForcedKept().size());
        // A fast late span of "slow" is a separate fragment, dropped on its
        // own merits.
        assertTrue(sampler.ingest(span("slow", "child", "root", 100, false)));
        assertTrue(sampler.evaluateWindow("slow").isEmpty());
    }
}
