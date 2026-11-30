import os
import sys
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v1-basic')))
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-optimized')))

import semantic_cache as v1
from semantic_cache_v3 import SemanticCacheV3


def vec(*xs):
    return [float(x) for x in xs]


def workload(cache, t0=1000.0):
    """Mixed exact + semantic workload; returns the lookup results."""
    cache.put("t1", "alpha", vec(1, 0, 0), "resp-alpha", 100.0, t0)
    cache.put("t1", "beta", vec(0, 1, 0), "resp-beta", 100.0, t0)
    cache.put("t1", "gamma", vec(1, 1, 0), "resp-gamma", 100.0, t0)
    return [
        cache.get("t1", "alpha", vec(1, 0, 0), t0 + 1),          # exact
        cache.get("t1", "near alpha", vec(0.99, 0.01, 0), t0 + 1),  # semantic -> alpha
        cache.get("t1", "near beta", vec(0.01, 0.99, 0), t0 + 1),   # semantic -> beta
        cache.get("t1", "unrelated", vec(0, 0, 1), t0 + 1),      # miss
    ]


class TestSemanticCacheV3(unittest.TestCase):
    def test_result_parity_with_v1(self):
        c1 = v1.SemanticCache(capacity=100, tau=0.9)
        c3 = SemanticCacheV3(capacity=100, tau=0.9)
        self.assertEqual(workload(c1), workload(c3))

    def test_fewer_multiply_ops_than_v1(self):
        # Instrument v1's cosine_similarity to count multiply ops.
        mults = {"n": 0}
        original = v1.cosine_similarity

        def counting(a, b):
            mults["n"] += 3 * len(a)  # v1 computes dot + both norms per call
            return original(a, b)

        v1.cosine_similarity = counting
        try:
            c1 = v1.SemanticCache(capacity=100, tau=0.9)
            workload(c1)
        finally:
            v1.cosine_similarity = original
        c3 = SemanticCacheV3(capacity=100, tau=0.9)
        workload(c3)
        v3_ops = sum(t["multiply_ops"] for t in c3.operation_counts().values())
        # v1: 9 semantic-scan cosine calls (3 lookups x 3 candidates) x 3 dims x 3 passes
        # (dot + both norms recomputed per call). v3: 1 pass per candidate.
        self.assertEqual(9 * 3 * 3, mults["n"])
        self.assertLess(v3_ops, mults["n"])

    def test_cleanup_scans_only_expired_entries(self):
        c3 = SemanticCacheV3(capacity=100, tau=0.9)
        c3.put("t1", "a", vec(1, 0), "ra", 10.0, 0.0)
        c3.put("t1", "b", vec(0, 1), "rb", 1000.0, 0.0)
        c3.get("t1", "a", vec(1, 0), 5.0)   # nothing expired: no scan work
        self.assertEqual(0, sum(t["cleanup_scans"] for t in c3.operation_counts().values()))
        c3.get("t1", "b", vec(0, 1), 20.0)  # "a" expired: popped via heap, "b" untouched
        self.assertIsNone(c3.get("t1", "a", vec(1, 0), 20.0))
        self.assertEqual(1, sum(t["cleanup_scans"] for t in c3.operation_counts().values()))
        self.assertEqual("rb", c3.get("t1", "b", vec(0, 1), 20.0))

    def test_expiry_boundary_matches_v1(self):
        # v1: expired iff current_time > expiration_time (strict)
        c3 = SemanticCacheV3(capacity=10, tau=0.9)
        c3.put("t1", "a", vec(1, 0), "ra", 10.0, 0.0)
        self.assertEqual("ra", c3.get("t1", "a", vec(1, 0), 10.0))   # at expiry: still valid
        self.assertIsNone(c3.get("t1", "a", vec(1, 0), 10.5))        # past: expired

    def test_overwritten_entry_does_not_leave_stale_heap_eviction(self):
        c3 = SemanticCacheV3(capacity=10, tau=0.9)
        c3.put("t1", "a", vec(1, 0), "old", 10.0, 0.0)
        c3.put("t1", "a", vec(1, 0), "new", 1000.0, 1.0)  # overwrite with later expiry
        self.assertEqual("new", c3.get("t1", "a", vec(1, 0), 50.0))  # stale heap entry must not evict
        self.assertEqual("new", c3.get("t1", "a", vec(1, 0), 999.0))

    def test_capacity_eviction_and_tenant_isolation(self):
        c3 = SemanticCacheV3(capacity=2, tau=0.9)
        c3.put("t1", "a", vec(1, 0), "ra", 100.0, 0.0)
        c3.put("t1", "b", vec(0, 1), "rb", 100.0, 0.0)
        c3.put("t1", "c", vec(1, 1), "rc", 100.0, 0.0)   # evicts "a" (LRU)
        self.assertIsNone(c3.get("t1", "a", vec(1, 0), 1.0))
        self.assertEqual("rb", c3.get("t1", "b", vec(0, 1), 1.0))
        c3.put("t2", "a", vec(1, 0), "ra-t2", 100.0, 0.0)
        self.assertEqual("ra-t2", c3.get("t2", "a", vec(1, 0), 1.0))  # tenants isolated

    def test_validation_matches_v1(self):
        c3 = SemanticCacheV3()
        with self.assertRaises(ValueError):
            c3.put("t1", "", vec(1, 0), "r", 100.0, 0.0)
        with self.assertRaises(ValueError):
            c3.put("t1", "q", [], "r", 100.0, 0.0)
        with self.assertRaises(ValueError):
            SemanticCacheV3(tau=1.5)


if __name__ == '__main__':
    unittest.main()
