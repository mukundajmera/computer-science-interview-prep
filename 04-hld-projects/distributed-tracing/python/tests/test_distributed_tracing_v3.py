import unittest
import sys
import os

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '../')))
import importlib

models = importlib.import_module('v3-optimized.models')
tail_sampler = importlib.import_module('v3-optimized.tail_sampler')
dag_assembler = importlib.import_module('v3-optimized.dag_assembler')
ingestion = importlib.import_module('v3-optimized.ingestion')

Span = models.Span
TailSampler = tail_sampler.TailSampler
DAGAssembler = dag_assembler.DAGAssembler
SpanStore = ingestion.SpanStore
StorageUnavailableError = ingestion.StorageUnavailableError
IngestionPipeline = ingestion.IngestionPipeline
TracePartitioner = ingestion.TracePartitioner

NS = 1_000_000_000  # one second in nanoseconds


class FakeClock:
    def __init__(self, start=1_000_000_000_000):
        self.now = start

    def __call__(self):
        return self.now

    def advance(self, ns):
        self.now += ns


def span(trace_id, span_id, parent=None, duration=100_000_000, error=False):
    return Span(trace_id, span_id, parent, "svc", "op", 0, duration, {}, error)


class TestDistributedTracingV3Parity(unittest.TestCase):
    """The v1/v2 scenarios re-run against v3 to lock in prior behavior."""

    def test_tail_sampler_drops_normal_trace(self):
        sampler = TailSampler(NS)
        sampler.ingest(span("trace1", "span1", duration=500_000_000))
        self.assertEqual(len(sampler.evaluate_window("trace1")), 0)

    def test_tail_sampler_keeps_error_trace(self):
        sampler = TailSampler(NS)
        sampler.ingest(span("trace2", "span1", duration=500_000_000))
        sampler.ingest(span("trace2", "span2", "span1", duration=100_000_000, error=True))
        self.assertEqual(len(sampler.evaluate_window("trace2")), 2)

    def test_tail_sampler_keeps_slow_trace(self):
        sampler = TailSampler(NS)
        sampler.ingest(span("trace3", "span1", duration=2 * NS))
        self.assertEqual(len(sampler.evaluate_window("trace3")), 1)

    def test_ingest_deduplicates_replays(self):
        sampler = TailSampler(NS)
        self.assertTrue(sampler.ingest(span("t", "s1", duration=2 * NS)))
        self.assertFalse(sampler.ingest(span("t", "s1", duration=2 * NS)))
        kept = sampler.evaluate_window("t")
        self.assertEqual(len(kept), 1)

    def test_window_expiry_flushes(self):
        clock = FakeClock()
        sampler = TailSampler(NS, window_ns=30 * NS, clock=clock)
        sampler.ingest(span("t", "s1", duration=2 * NS))
        self.assertEqual(sampler.flush_expired(), {})
        clock.advance(31 * NS)
        flushed = sampler.flush_expired()
        self.assertEqual(len(flushed["t"]), 1)

    def test_late_span_opens_fragment_window(self):
        clock = FakeClock()
        sampler = TailSampler(NS, window_ns=10 * NS, clock=clock)
        sampler.ingest(span("t", "s1", duration=100))
        sampler.evaluate_window("t")
        # After evaluation the dedup memory is released: a late span is a
        # fresh fragment evaluated on its own merits.
        self.assertTrue(sampler.ingest(span("t", "s1", duration=2 * NS)))
        self.assertEqual(len(sampler.evaluate_window("t")), 1)

    def test_dag_assembly_with_clock_skew_clamping(self):
        assembler = DAGAssembler()
        parent = Span("t", "p", None, "svc", "op", 100, 500, {}, False)
        child = Span("t", "c", "p", "svc", "op", 50, 600, {}, False)  # skewed outside parent
        roots = assembler.assemble([child, parent])
        self.assertEqual(len(roots), 1)
        node = roots[0].children[0]
        self.assertEqual(node.adjusted_start_ns, 100)
        self.assertEqual(node.adjusted_end_ns, 600)

    def test_dag_assembly_deduplicates_replays(self):
        assembler = DAGAssembler()
        spans = [span("t", "s1", duration=100), span("t", "s1", duration=100)]
        roots = assembler.assemble(spans)
        self.assertEqual(len(roots), 1)

    def test_crash_loses_buffered_state(self):
        sampler = TailSampler(NS)
        sampler.ingest(span("t", "s1", duration=2 * NS))
        sampler.crash()
        self.assertEqual(sampler.buffered_span_count(), 0)
        self.assertEqual(sampler.evaluate_window("t"), [])


class TestTailSamplerV3BoundedMemory(unittest.TestCase):
    """v3 item: bounded worker memory with oldest-first forced flush."""

    def test_bound_force_flushes_oldest_window(self):
        clock = FakeClock()
        sampler = TailSampler(NS, window_ns=30 * NS, clock=clock,
                              max_buffered_spans=2)
        sampler.ingest(span("t1", "a", duration=2 * NS))
        clock.advance(1)
        sampler.ingest(span("t2", "b", duration=100))
        clock.advance(1)
        # The third span exceeds the bound: t1's window is force-evaluated
        # EARLY (normal keep decision, so the slow trace is kept), and the
        # new span is still buffered.
        sampler.ingest(span("t3", "c", duration=100))
        self.assertEqual(sampler.buffered_span_count(), 2)
        self.assertEqual(sampler.forced_flush_count, 1)
        self.assertNotIn("t1", sampler.buffers)
        self.assertIn("t2", sampler.buffers)
        self.assertIn("t3", sampler.buffers)

    def test_forced_flush_applies_normal_keep_drop_decision(self):
        clock = FakeClock()
        sampler = TailSampler(NS, window_ns=30 * NS, clock=clock,
                              max_buffered_spans=1)
        sampler.ingest(span("slow", "a", duration=2 * NS))
        sampler.ingest(span("normal", "b", duration=100))  # force-flushes "slow" (kept)
        sampler.ingest(span("normal2", "c", duration=100))  # force-flushes "normal" (dropped)
        self.assertEqual(sampler.forced_flush_count, 2)
        # "normal" was force-evaluated and dropped: its window is gone.
        self.assertNotIn("normal", sampler.buffers)

    def test_unbounded_by_default(self):
        sampler = TailSampler(NS)
        for i in range(100):
            sampler.ingest(span(f"t{i}", "s"))
        self.assertEqual(sampler.buffered_span_count(), 100)
        self.assertEqual(sampler.forced_flush_count, 0)


class TestIngestionPipelineV3(unittest.TestCase):
    """v3 items: trace_id partitioning + durable buffered writer."""

    def test_same_trace_always_same_worker(self):
        pipeline = IngestionPipeline(4, NS)
        worker_a = pipeline.worker_for("trace-x")
        for _ in range(5):
            self.assertIs(pipeline.worker_for("trace-x"), worker_a)

    def test_all_spans_of_a_trace_stay_on_one_worker(self):
        pipeline = IngestionPipeline(2, NS)
        for i in range(5):
            pipeline.ingest(span("trace-1", f"s{i}", duration=2 * NS))
        counts = [w.sampler.buffered_span_count() for w in pipeline.workers]
        self.assertEqual(sorted(counts), [0, 5])

    def test_partitioning_is_stable_across_instances(self):
        # md5 routing: a different process (new partitioner) routes identically.
        p1 = TracePartitioner(8)
        p2 = TracePartitioner(8)
        for tid in ["a", "b", "trace-1", "xyz-123"]:
            self.assertEqual(p1.partition_for(tid), p2.partition_for(tid))

    def test_spans_spread_across_partitions(self):
        p = TracePartitioner(4)
        partitions = {p.partition_for(f"trace-{i}") for i in range(200)}
        self.assertGreater(len(partitions), 1)

    def test_end_to_end_sample_and_store(self):
        clock = FakeClock()
        pipeline = IngestionPipeline(2, NS, clock=clock)
        pipeline.ingest(span("err-trace", "s1", error=True))
        pipeline.ingest(span("normal", "s2", duration=100))
        clock.advance(31 * NS)
        pipeline.flush_expired()
        self.assertEqual(pipeline.writer.spool_depth(), 1)  # only the error trace kept
        self.assertEqual(pipeline.flush_to_storage(), 1)
        self.assertEqual(pipeline.store.count(), 1)

    def test_storage_outage_loses_nothing_and_drains_on_recovery(self):
        clock = FakeClock()
        pipeline = IngestionPipeline(2, NS, clock=clock)
        pipeline.ingest(span("err", "s1", error=True))
        clock.advance(31 * NS)
        pipeline.flush_expired()

        pipeline.store.inject_failures(2)
        self.assertEqual(pipeline.flush_to_storage(), 0)  # outage: nothing written
        self.assertEqual(pipeline.writer.spool_depth(), 1)  # nothing lost
        self.assertEqual(pipeline.flush_to_storage(), 0)
        self.assertEqual(pipeline.flush_to_storage(), 1)  # recovered: backlog drains
        self.assertEqual(pipeline.writer.spool_depth(), 0)
        self.assertEqual(pipeline.store.count(), 1)

    def test_replayed_flush_does_not_double_write(self):
        # At-least-once spool replay: the store dedups on (trace_id, span_id).
        store = SpanStore()
        spans = [span("t", "s1", error=True), span("t", "s2", "s1")]
        store.write_batch(spans)
        store.write_batch(spans)  # replay
        self.assertEqual(store.count(), 2)

    def test_bounded_memory_applies_per_worker(self):
        clock = FakeClock()
        pipeline = IngestionPipeline(2, NS, clock=clock, max_buffered_spans_per_worker=1)
        # Force both spans of two traces onto whichever workers they route to.
        pipeline.ingest(span("t1", "a"))
        pipeline.ingest(span("t2", "b"))
        for worker in pipeline.workers:
            self.assertLessEqual(worker.sampler.buffered_span_count(), 1)


class TestForcedFlushDeliveryV3(unittest.TestCase):
    """Review round 2: force-flushed KEPT traces reach the writer/store,
    and the forced-flush fragment semantics are pinned."""

    def test_kept_error_trace_reaches_store_under_bound(self):
        # B's probe: bounded pipeline, an error trace force-flushed by
        # back-pressure must still be stored - never silently lost.
        clock = FakeClock()
        pipeline = IngestionPipeline(1, NS, window_ns=30 * NS, clock=clock,
                                     max_buffered_spans_per_worker=1)
        pipeline.ingest(span("slow", "a", duration=2 * NS))
        clock.advance(1)
        pipeline.ingest(span("other", "b", duration=100))  # forces "slow" out early
        worker = pipeline.worker_for("slow")
        self.assertEqual(worker.sampler.forced_flush_count, 1)
        # The kept slow trace is already spooled, before any window elapses.
        self.assertEqual(pipeline.writer.spool_depth(), 1)
        clock.advance(31 * NS)
        pipeline.flush_expired()  # "other" is fast: dropped
        self.assertEqual(pipeline.flush_to_storage(), 1)
        self.assertEqual(pipeline.store.count(), 1)
        self.assertEqual(pipeline.store.all_spans()[0].trace_id, "slow")

    def test_bare_sampler_drains_forced_kept(self):
        clock = FakeClock()
        sampler = TailSampler(NS, window_ns=30 * NS, clock=clock,
                              max_buffered_spans=1)
        sampler.ingest(span("slow", "a", duration=2 * NS))
        clock.advance(1)
        sampler.ingest(span("other", "b", duration=100))
        drained = sampler.drain_forced_kept()
        self.assertEqual([s.trace_id for s in drained], ["slow"])
        self.assertEqual(sampler.drain_forced_kept(), [])  # drained once

    def test_force_flushed_trace_continues_as_new_fragment(self):
        # Documented behavior: a forced flush releases the trace's dedup
        # memory, so later spans of the same trace open a fresh fragment
        # buffer evaluated on its own merits.
        clock = FakeClock()
        sampler = TailSampler(NS, window_ns=30 * NS, clock=clock,
                              max_buffered_spans=1)
        sampler.ingest(span("slow", "root", duration=2 * NS))
        clock.advance(1)
        sampler.ingest(span("other", "b", duration=100))  # force-flushes "slow"
        self.assertEqual(len(sampler.drain_forced_kept()), 1)
        # A fast late span of "slow" is a separate fragment, dropped on its
        # own merits.
        self.assertTrue(sampler.ingest(span("slow", "child", "root", duration=100)))
        self.assertEqual(sampler.evaluate_window("slow"), [])



if __name__ == '__main__':
    unittest.main()
