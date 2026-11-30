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


bm = _load("block_manager", "../v1-basic/block_manager.py")
v2 = _load("serving_engine_v2", "../v2-extended/serving_engine_v2.py")


class TestServingEngineV2(unittest.TestCase):
    def test_v1_block_manager_is_shared(self):
        self.assertIs(bm, v2.block_manager)

    def test_prefill_then_decode_streaming(self):
        engine = v2.ServingEngine(num_blocks=64, block_size=16)
        request = engine.submit("explain continuous batching to me",
                                max_output_tokens=3)
        engine.run_until_done()
        self.assertTrue(request.completed)
        self.assertEqual(1, engine.scheduler.prefill_passes)
        self.assertEqual(5, engine.scheduler.prefill_tokens)  # whole prompt
        self.assertEqual(2, engine.scheduler.decode_passes)   # tokens 2 and 3
        self.assertEqual(5 + 2, engine.worker_pool.tokens_processed)
        self.assertEqual(3, engine.worker_pool.forward_passes)
        self.assertEqual(3, engine.worker_pool.allreduces)
        # One SSE chunk per generated token, carrying the request id.
        events = engine.streamer.events
        self.assertEqual(3, len(events))
        self.assertEqual({"id": request.request_id},
                         {"id": events[0]["id"]})
        self.assertEqual(1, engine.scheduler.time_to_first_token_iterations(
            request))

    def test_sjf_admission_orders_shortest_first(self):
        engine = v2.ServingEngine(num_blocks=64, block_size=16,
                                  admission_policy=v2.ADMISSION_SJF)
        long_req = engine.submit("a b c d e f g h i j", max_output_tokens=1)
        short_req = engine.submit("a b", max_output_tokens=1)
        engine.scheduler.step()
        # Both admitted and both completed, but SJF ran the short one
        # first: its SSE chunk lands before the long request's.
        self.assertEqual(short_req.request_id,
                         engine.streamer.events[0]["id"])
        self.assertEqual(long_req.request_id,
                         engine.streamer.events[1]["id"])

    def _run_contention(self, policy):
        # 4 blocks of 4 tokens, two 4-token prompts each generating 6
        # tokens: at 4 generated tokens each request needs a third block
        # with none free, so the first is preempted and the second
        # completes, then the first resumes.
        engine = v2.ServingEngine(num_blocks=4, block_size=4,
                                  preemption_policy=policy)
        r1 = engine.submit("one two three four", max_output_tokens=6)
        r2 = engine.submit("five six seven eight", max_output_tokens=6)
        engine.run_until_done()
        self.assertTrue(r1.completed)
        self.assertTrue(r2.completed)
        return engine

    def test_swap_preemption_preserves_progress(self):
        engine = self._run_contention(v2.PREEMPT_SWAP)
        self.assertEqual(1, engine.scheduler.preemptions)
        self.assertEqual(1, engine.scheduler.swap_pool.saves)
        self.assertEqual(1, engine.scheduler.swap_pool.restores)
        # Exactly one prefill per request: swap restored progress.
        self.assertEqual(2, engine.scheduler.prefill_passes)
        self.assertEqual(8, engine.scheduler.prefill_tokens)

    def test_recompute_preemption_restarts_generation(self):
        engine = self._run_contention(v2.PREEMPT_RECOMPUTE)
        self.assertEqual(1, engine.scheduler.preemptions)
        self.assertEqual(0, engine.scheduler.swap_pool.saves)
        # Measurable difference: the preempted request pre-fills twice.
        self.assertEqual(3, engine.scheduler.prefill_passes)
        self.assertEqual(12, engine.scheduler.prefill_tokens)

    def test_ttft_counts_iterations(self):
        engine = v2.ServingEngine(num_blocks=64, block_size=16)
        request = engine.submit("hello world", max_output_tokens=1)
        engine.scheduler.step()
        self.assertEqual(1, engine.scheduler.time_to_first_token_iterations(
            request))

    def test_gateway_validation(self):
        gateway = v2.Gateway(v2.WordTokenizer())
        with self.assertRaises(ValueError):
            gateway.submit("", 5)
        with self.assertRaises(ValueError):
            gateway.submit("hi", 0)

    def test_worker_pool_rejects_empty_pass(self):
        pool = v2.WorkerPool()
        with self.assertRaises(ValueError):
            pool.forward_pass(0)
        self.assertEqual(8, v2.TENSOR_PARALLEL_SIZE)
        self.assertEqual(16, v2.BLOCK_TOKENS)


if __name__ == '__main__':
    unittest.main()
