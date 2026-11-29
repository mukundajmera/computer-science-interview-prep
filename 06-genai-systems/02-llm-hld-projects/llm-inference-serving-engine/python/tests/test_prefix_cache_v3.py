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
v3 = _load("prefix_cache_v3", "../v3-optimized/prefix_cache_v3.py")

PROMPT_A = "explain continuous batching to me please with examples slowly"  # 8
PROMPT_B = ("explain continuous batching to me please with examples slowly "
            "and diagrams")  # 10, shares the 8-token prefix


def run_pair(engine):
    a = engine.submit(PROMPT_A, max_output_tokens=1)
    engine.run_until_done()
    b = engine.submit(PROMPT_B, max_output_tokens=1)
    engine.run_until_done()
    return a, b


class TestPrefixCacheV3(unittest.TestCase):
    def test_v3_reuses_shared_v1_and_v2_modules(self):
        self.assertIs(bm, v3.block_manager)
        self.assertIs(v2, v3.v2)

    def test_shared_prefix_skips_reprefill_exact_counts(self):
        # Measurable difference, exact operation counts, block_size=4 so
        # the 8-token shared prefix covers two full blocks.
        plain = v2.ServingEngine(num_blocks=64, block_size=4)
        run_pair(plain)
        cached = v3.CachedServingEngine(num_blocks=64, block_size=4)
        run_pair(cached)

        # v2 pre-fills every prompt in full: 9 + 11 tokens.
        self.assertEqual(20, plain.scheduler.prefill_tokens)
        self.assertEqual(2, plain.scheduler.prefill_passes)
        # v3 pre-fills the first prompt fully (9 tokens), then only the
        # 3-token divergent suffix of the second (8 tokens = 2 full
        # blocks reused from the shared prefix).
        self.assertEqual(12, cached.scheduler.prefill_tokens)
        self.assertEqual(2, cached.scheduler.prefill_passes)
        self.assertEqual(8, cached.scheduler.prefix_cache.tokens_reused)
        self.assertEqual(2, cached.scheduler.prefix_cache.blocks_reused)
        # v2 frees everything at completion; v3 retains prompt blocks in
        # the tree for future reuse.
        self.assertEqual(64, len(plain.block_manager.free_blocks))
        self.assertLess(len(cached.block_manager.free_blocks), 64)
        # Decode behaviour is unchanged.
        self.assertEqual(plain.worker_pool.forward_passes,
                         cached.worker_pool.forward_passes)

    def test_identical_prompt_keeps_one_token_prefill(self):
        cached = v3.CachedServingEngine(num_blocks=64, block_size=4)
        run_pair(cached)
        again = cached.submit(PROMPT_A, max_output_tokens=1)
        cached.run_until_done()
        # 8 of 9 prompt tokens sit in full cached blocks; only the 1-token
        # remainder is re-scored for logits.
        self.assertEqual(12 + 1, cached.scheduler.prefill_tokens)

    def test_radix_tree_match_is_block_granular(self):
        cache = v3.RadixPrefixCache()
        cache.insert(["t%d" % i for i in range(6)], [7, 8], block_size=4)
        # 5 shared tokens: only one full block (4 tokens) is reusable.
        reused, shared = cache.match(["t%d" % i for i in range(5)] + ["x"],
                                     block_size=4)
        self.assertEqual(4, reused)
        self.assertEqual([7], shared)
        # No common prefix: nothing reused.
        reused, shared = cache.match(["other"], block_size=4)
        self.assertEqual(0, reused)
        self.assertEqual([], shared)

    def test_shared_blocks_stay_alive_after_completion(self):
        cached = v3.CachedServingEngine(num_blocks=8, block_size=4)
        run_pair(cached)
        # 3 prompt blocks retained per request, but the 2 shared ones are
        # the same physical blocks: 4 distinct blocks held by the tree.
        held = [bid for bid, count in
                cached.block_manager.ref_counts.items() if count == 1]
        self.assertEqual(4, len(held))
        self.assertEqual(4, len(cached.block_manager.free_blocks))
        # Only the 4 free blocks can be allocated; the tree's are held.
        for _ in range(4):
            cached.block_manager.allocate()
        with self.assertRaises(bm.OutOfMemoryError):
            cached.block_manager.allocate()

    def test_divergent_prompt_misses_cache(self):
        cached = v3.CachedServingEngine(num_blocks=64, block_size=4)
        cached.submit(PROMPT_A, max_output_tokens=1)
        cached.run_until_done()
        cached.submit("totally different words here", max_output_tokens=1)
        cached.run_until_done()
        self.assertEqual(9 + 4, cached.scheduler.prefill_tokens)
        self.assertEqual(0, cached.scheduler.prefix_cache.tokens_reused)


if __name__ == '__main__':
    unittest.main()
