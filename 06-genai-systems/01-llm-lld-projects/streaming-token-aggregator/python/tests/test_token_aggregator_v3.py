import importlib.util
import os
import sys
import unittest


def _load(name, relpath):
    if name in sys.modules:
        return sys.modules[name]
    path = os.path.abspath(os.path.join(os.path.dirname(__file__), relpath))
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)
    return module


v2 = _load("token_streamer_v2", "../v2-extended/token_streamer_v2.py")
v3 = _load("token_aggregator_v3", "../v3-optimized/token_aggregator_v3.py")


def write_all(aggregator, chunk_cls, texts, final_index=None, start=0):
    for offset, text in enumerate(texts):
        index = start + offset
        aggregator.write_chunk(chunk_cls(
            index=index, text=text,
            is_final=(index == final_index),
            finish_reason="stop" if index == final_index else None))


class TestBatchedTokenAggregator(unittest.TestCase):
    def test_parity_with_v2_same_text_sequence(self):
        texts = ["t%d" % i for i in range(50)]
        agg2 = v2.StreamingTokenAggregator(max_size=64)
        write_all(agg2, v2.StreamChunk, texts, final_index=49)
        out2 = list(agg2.read_stream(timeout_sec=0.05))
        agg3 = v3.BatchedTokenAggregator(max_size=64)
        write_all(agg3, v3.StreamChunk, texts, final_index=49)
        out3 = list(agg3.read_stream(timeout_sec=0.05))
        self.assertEqual(out2, out3)
        self.assertEqual(texts, out3)
        # Same lifecycle counters for the same workload.
        self.assertEqual(agg2.metrics()["written"], agg3.metrics()["written"])
        self.assertEqual(agg2.metrics()["read"], agg3.metrics()["read"])

    def test_batched_drain_counts_fewer_lock_acquisitions(self):
        texts = ["t%d" % i for i in range(48)]
        single = v3.BatchedTokenAggregator(max_size=64, batch_size=1)
        write_all(single, v3.StreamChunk, texts, final_index=47)
        self.assertEqual(texts, list(single.read_stream(timeout_sec=0.05)))
        batched = v3.BatchedTokenAggregator(max_size=64, batch_size=16)
        write_all(batched, v3.StreamChunk, texts, final_index=47)
        self.assertEqual(texts, list(batched.read_stream(timeout_sec=0.05)))
        # The measurable difference: 48 acquisitions at batch_size=1 vs
        # exactly 3 (ceil(48/16)) at batch_size=16, same output.
        self.assertEqual(48, single.metrics()["read_batches"])
        self.assertEqual(3, batched.metrics()["read_batches"])

    def test_batch_size_override_per_read(self):
        agg = v3.BatchedTokenAggregator(max_size=64, batch_size=16)
        write_all(agg, v3.StreamChunk, ["a", "b", "c", "d"], final_index=3)
        self.assertEqual(["a", "b", "c", "d"],
                         list(agg.read_stream(timeout_sec=0.05, batch_size=2)))
        self.assertEqual(2, agg.metrics()["read_batches"])  # ceil(4/2)
        with self.assertRaises(ValueError):
            list(agg.read_stream(timeout_sec=0.05, batch_size=0))

    def test_order_preserved_across_batches(self):
        agg = v3.BatchedTokenAggregator(max_size=12, batch_size=3)
        texts = ["x%d" % i for i in range(10)]
        write_all(agg, v3.StreamChunk, texts, final_index=9)
        self.assertEqual(texts, list(agg.read_stream(timeout_sec=0.05)))

    def test_backpressure_drop_oldest_unchanged(self):
        agg = v3.BatchedTokenAggregator(max_size=4, batch_size=2)
        write_all(agg, v3.StreamChunk, ["a", "b", "c", "d", "e", "f"])
        # 6 writes into a 4-slot ring: the 2 oldest are dropped.
        self.assertEqual(["c", "d", "e", "f"], list(agg.read_stream(timeout_sec=0.05)))
        self.assertEqual(2, agg.metrics()["dropped"])

    def test_cancellation_unchanged(self):
        agg = v3.BatchedTokenAggregator(max_size=4)
        agg.write_chunk(v3.StreamChunk(index=0, text="a", is_final=False))
        agg.cancel(reason="client disconnected")
        self.assertTrue(agg.is_cancelled)
        self.assertEqual("client disconnected", agg.cancel_reason)
        agg.write_chunk(v3.StreamChunk(index=1, text="b", is_final=False))
        self.assertEqual(1, agg.metrics()["written"])  # later write ignored
        self.assertEqual(["a"], list(agg.read_stream(timeout_sec=0.05)))

    def test_replay_with_last_event_id_unchanged(self):
        agg = v3.BatchedTokenAggregator(max_size=16, replay_capacity=16, batch_size=4)
        write_all(agg, v3.StreamChunk, ["t%d" % i for i in range(6)], final_index=5)
        first = list(agg.read_stream(timeout_sec=0.05, last_event_id=2))
        self.assertEqual(["t3", "t4", "t5"], first)
        self.assertEqual(3, agg.metrics()["replayed"])

    def test_sse_format_matches_v2(self):
        agg2 = v2.StreamingTokenAggregator()
        agg3 = v3.BatchedTokenAggregator()
        self.assertEqual(agg2.format_sse_event("message", "line1\nline2", event_id=7),
                         agg3.format_sse_event("message", "line1\nline2", event_id=7))

    def test_validation(self):
        with self.assertRaises(ValueError):
            v3.BatchedTokenAggregator(max_size=0)
        with self.assertRaises(ValueError):
            v3.BatchedTokenAggregator(replay_capacity=-1)
        with self.assertRaises(ValueError):
            v3.BatchedTokenAggregator(batch_size=0)

    def test_metrics_include_read_batches(self):
        agg = v3.BatchedTokenAggregator(max_size=4, batch_size=8)
        m = agg.metrics()
        self.assertEqual(0, m["read_batches"])
        self.assertEqual(8, m["batch_size"])


if __name__ == '__main__':
    unittest.main()
