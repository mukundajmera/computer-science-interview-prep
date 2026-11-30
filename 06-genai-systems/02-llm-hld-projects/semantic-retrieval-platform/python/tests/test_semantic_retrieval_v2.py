"""v2-extended tests: hybrid RRF, scoped TTL cache, cost quotas, validation."""

import importlib.util
import os
import sys
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
PYTHON_DIR = os.path.dirname(HERE)


def _load(name, path):
    existing = sys.modules.get(name)
    if existing is not None:
        return existing
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)
    return module


v1 = _load("retrieval_platform", os.path.join(PYTHON_DIR, "v1-basic", "retrieval_platform.py"))
v2 = _load("semantic_retrieval_v2", os.path.join(PYTHON_DIR, "v2-extended", "semantic_retrieval_v2.py"))


class Clock:
    def __init__(self):
        self.now = 0.0

    def __call__(self):
        return self.now


def _service(clock=None, limiter=None):
    clock = clock or Clock()
    cache = v2.ScopedSemanticCache(clock=clock)
    return v2.HybridRetrievalService(cache=cache, rate_limiter=limiter), cache, clock


class TestHybridRrf(unittest.TestCase):
    def test_rrf_design_worked_example(self):
        # DESIGN.md section 5.2, verbatim: dense ranks A1 B2 C3, sparse ranks
        # C1 D2 ... A5 (two other chunks at sparse ranks 3 and 4).
        fused = v2.reciprocal_rank_fusion([["A", "B", "C"], ["C", "D", "X", "Y", "A"]])
        order = [cid for cid, _ in fused]
        self.assertEqual(["C", "A", "B"], order[:3])
        scores = dict(fused)
        self.assertAlmostEqual(1 / 63 + 1 / 61, scores["C"], places=5)  # 0.03226
        self.assertAlmostEqual(1 / 61 + 1 / 65, scores["A"], places=5)  # 0.03177
        self.assertAlmostEqual(1 / 62, scores["B"], places=5)           # 0.01612

    def test_rrf_asymmetric_lists_beat_single_top_hit(self):
        fused = v2.reciprocal_rank_fusion([["a", "b"], ["b", "c"]])
        self.assertEqual("b", fused[0][0])

    def test_hybrid_promotes_exact_keyword_match(self):
        service, _, _ = _service()
        # The exact-code chunk shares almost no vocabulary with the query.
        service.ingest("t1", "permission denied when you rotate api keys in the portal", {}, chunk_id="generic")
        service.ingest("t1", "the quick brown fox interface endpoint change", {}, chunk_id="filler")
        service.ingest("t1", "internal note: code ZX-9901 flags a billing mismatch", {}, chunk_id="exact")
        results = service.retrieve("t1", "what does code ZX-9901 mean", ["public"], top_k=3, use_cache=False)
        self.assertEqual("exact", results[0].chunk_id)

    def test_acl_single_stage_never_returns_unauthorized(self):
        service, _, _ = _service()
        service.ingest("t1", "public handbook for api keys", {}, acl_groups=[], chunk_id="pub")
        service.ingest("t1", "secret api keys rotation runbook", {}, acl_groups=["secops"], chunk_id="sec")
        results = service.retrieve("t1", "api keys", ["public"], top_k=5, use_cache=False)
        self.assertEqual({"pub"}, {r.chunk_id for r in results})

    def test_post_filter_recall_drop_vs_single_stage(self):
        # Post-filtering the top-2 starves the user when the unauthorized
        # chunks outrank the authorized one; single-stage cannot.
        service, _, _ = _service()
        service.ingest("t1", "secret api keys rotation runbook for api keys", {}, acl_groups=["secops"], chunk_id="sec1")
        service.ingest("t1", "secret api keys vault procedure for api keys", {}, acl_groups=["secops"], chunk_id="sec2")
        service.ingest("t1", "public api keys faq", {}, acl_groups=[], chunk_id="pub1")
        unfiltered_top2 = service._bm25.search("api keys", ["sec1", "sec2", "pub1"], 2)
        self.assertEqual(["sec1", "sec2"], [cid for cid, _ in unfiltered_top2])
        post_filtered = [cid for cid, _ in unfiltered_top2 if cid == "pub1"]
        single_stage = service.retrieve("t1", "api keys", ["public"], top_k=2, use_cache=False)
        self.assertGreater(len(single_stage), len(post_filtered))
        self.assertEqual(["pub1"], [r.chunk_id for r in single_stage])


class TestScopedTtlCache(unittest.TestCase):
    def test_cross_tenant_never_hits(self):
        service, cache, _ = _service()
        service.ingest("tA", "rotate api keys handbook", {}, chunk_id="a1")
        service.ingest("tB", "totally different billing notes", {}, chunk_id="b1")
        service.retrieve("tA", "rotate api keys", ["public"], top_k=1)
        results_b = service.retrieve("tB", "rotate api keys", ["public"], top_k=1)
        self.assertEqual(["b1"], [r.chunk_id for r in results_b])
        self.assertEqual(0, cache.hits)
        self.assertEqual(2, cache.misses)

    def test_same_scope_hits_until_ttl_expires(self):
        service, cache, clock = _service()
        service.ingest("tA", "rotate api keys handbook", {}, chunk_id="a1")
        service.retrieve("tA", "rotate api keys", ["public"], top_k=1)
        clock.now = v2.CACHE_TTL_SECONDS - 1
        service.retrieve("tA", "rotate api keys", ["public"], top_k=1)
        self.assertEqual(1, cache.hits)
        clock.now = v2.CACHE_TTL_SECONDS + 1
        service.retrieve("tA", "rotate api keys", ["public"], top_k=1)
        self.assertEqual(1, cache.hits)
        # Three lookups: miss, hit, miss (expired entry is re-fetched).
        self.assertEqual(2, cache.misses)

    def test_acl_scope_change_misses(self):
        service, cache, _ = _service()
        service.ingest("tA", "shared doc", {}, acl_groups=[], chunk_id="s1")
        service.ingest("tA", "leads only doc", {}, acl_groups=["leads"], chunk_id="l1")
        service.retrieve("tA", "doc", ["public"], top_k=2)
        service.retrieve("tA", "doc", ["public", "leads"], top_k=2)
        self.assertEqual(0, cache.hits)


class TestCostQuotasAndValidation(unittest.TestCase):
    def test_rerank_costs_multiplier(self):
        clock = Clock()
        limiter = v2.CostBasedRateLimiter(capacity=100, refill_per_second=0, clock=clock)
        service, _, _ = _service(limiter=limiter)
        service.ingest("t1", "api keys handbook", {}, chunk_id="c1")
        # Plain query: cost = top_k = 10. Reranked: 10 * 10 = 100 > remaining 90.
        service.retrieve("t1", "api keys", ["public"], top_k=10)
        with self.assertRaises(v2.RateLimitExceeded):
            service.retrieve("t1", "api keys", ["public"], top_k=10, rerank=True)
        self.assertEqual(100, v2.CostBasedRateLimiter.query_cost(10, True))

    def test_bucket_refills_with_logical_time(self):
        clock = Clock()
        limiter = v2.CostBasedRateLimiter(capacity=10, refill_per_second=1, clock=clock)
        self.assertTrue(limiter.allow("t1", 10))
        self.assertFalse(limiter.allow("t1", 1))
        clock.now = 5.0
        self.assertTrue(limiter.allow("t1", 5))

    def test_request_validation_limits(self):
        service, _, _ = _service()
        with self.assertRaises(ValueError):
            service.retrieve("t1", "q", ["public"], top_k=v2.TOP_K_MAX + 1)
        with self.assertRaises(ValueError):
            service.retrieve("t1", "x" * (v2.QUERY_MAX_CHARS + 1), ["public"], top_k=1)

    def test_rerank_opt_in_only(self):
        service, _, _ = _service()
        service.ingest("t1", "api keys handbook", {}, chunk_id="c1")
        service.retrieve("t1", "api keys", ["public"], top_k=1, use_cache=False)
        self.assertEqual(0, service.reranker.calls)
        service.retrieve("t1", "api keys", ["public"], top_k=1, rerank=True, use_cache=False)
        self.assertEqual(1, service.reranker.calls)

    def test_max_tokens_budget_truncates(self):
        service, _, _ = _service()
        service.ingest("t1", "api keys rotate", {"token_count": 400}, chunk_id="c1")
        service.ingest("t1", "api keys vault", {"token_count": 400}, chunk_id="c2")
        service.ingest("t1", "api keys portal", {"token_count": 400}, chunk_id="c3")
        results = service.retrieve("t1", "api keys", ["public"], top_k=3, max_tokens_budget=800, use_cache=False)
        self.assertEqual(2, len(results))
        total = sum(r.metadata["token_count"] for r in results)
        self.assertLessEqual(total, 800)


if __name__ == "__main__":
    unittest.main()
