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


v2 = _load("speculative_verifier_v2", "../v2-extended/speculative_verifier_v2.py")
v3 = _load("speculative_verifier_v3", "../v3-optimized/speculative_verifier_v3.py")

VerifyRequest = v3.VerifyRequest


def make_steps(n_seqs, k=3):
    """Deterministic inputs: sequence s gets tokens [s*10+i], probs tuned so
    even sequences fully accept and odd sequences reject at index 1."""
    steps = []
    for s in range(n_seqs):
        tokens = [s * 10 + i for i in range(k)]
        if s % 2 == 0:
            p_draft = [0.5] * k
            p_target = [0.9] * k   # acc_prob 1.0: always accept
        else:
            p_draft = [0.9, 0.9, 0.5]
            p_target = [0.9, 0.0, 0.9]  # index 1 acc_prob 0.0: always reject
        steps.append((tokens, p_draft, p_target))
    return steps


class TestBatchedSpeculativeVerifier(unittest.TestCase):
    def test_parity_with_v2_per_sequence_results(self):
        v2v = v2.SpeculativeDecodingVerifier(k=3, seed=42)
        v3v = v3.BatchedSpeculativeVerifier(k=3, seed=42)
        v2_results = []
        for s, (tokens, pd, pt) in enumerate(make_steps(6)):
            v2_results.append(v2v.verify_step(tokens, pd, pt, 999, 888, sequence_id=f"seq{s}"))
        requests = [
            VerifyRequest(f"seq{s}", tokens, pd, pt, 999, 888)
            for s, (tokens, pd, pt) in enumerate(make_steps(6))
        ]
        v3_results = v3v.verify_batch(requests)
        self.assertEqual(v2_results, v3_results)
        self.assertEqual(v2v.accepted_tokens_count, v3v.accepted_tokens_count)
        self.assertEqual(v2v.get_sequence_lengths(), v3v.get_sequence_lengths())

    def test_batch_counts_one_target_evaluation(self):
        v3v = v3.BatchedSpeculativeVerifier(k=3, seed=42)
        requests = [
            VerifyRequest(f"seq{s}", tokens, pd, pt, 999, 888)
            for s, (tokens, pd, pt) in enumerate(make_steps(8))
        ]
        v3v.verify_batch(requests)
        v2v = v2.SpeculativeDecodingVerifier(k=3, seed=42)
        for s, (tokens, pd, pt) in enumerate(make_steps(8)):
            v2v.verify_step(tokens, pd, pt, 999, 888, sequence_id=f"seq{s}")
        # The measurable difference: same sequences, 1 target evaluation vs 8.
        self.assertEqual(1, v3v.operation_counts()["target_evaluations"])
        self.assertEqual(8, v2v.target_evaluations)
        self.assertEqual(8, v3v.operation_counts()["batched_sequences"])
        # Batched speedup ratio reflects the parallel evaluation.
        self.assertEqual(v3v.accepted_tokens_count / 1, v3v.get_speedup_ratio())

    def test_bounded_sequence_table_with_lru_eviction(self):
        v3v = v3.BatchedSpeculativeVerifier(k=2, seed=1, max_sequences=4)
        for s in range(10):
            v3v.verify_step([s], [0.5], [0.9], 999, 888, sequence_id=f"seq{s}")
        counts = v3v.operation_counts()
        self.assertEqual(4, counts["tracked_sequences"])
        self.assertEqual(7, counts["sequence_evictions"])  # "default" + 6 oldest
        self.assertNotIn("seq0", v3v.get_sequence_lengths())  # oldest evicted
        self.assertIn("seq9", v3v.get_sequence_lengths())

    def test_close_sequence(self):
        v3v = v3.BatchedSpeculativeVerifier(k=2, seed=1)
        v3v.verify_step([1], [0.5], [0.9], 999, 888, sequence_id="a")
        self.assertTrue(v3v.close_sequence("a"))
        self.assertFalse(v3v.close_sequence("a"))
        self.assertEqual({"default": 0}, v3v.get_sequence_lengths())  # "default" persists like v2

    def test_single_step_api_matches_v2(self):
        v2v = v2.SpeculativeDecodingVerifier(k=3, seed=7)
        v3v = v3.BatchedSpeculativeVerifier(k=3, seed=7)
        tokens, pd, pt = make_steps(3, k=3)[0]
        r2 = v2v.verify_step(tokens, pd, pt, 999, 888)
        r3 = v3v.verify_step(tokens, pd, pt, 999, 888)
        self.assertEqual(r2, r3)
        self.assertEqual(v2v.kv_cache_length, v3v.kv_cache_length)

    def test_validation_and_empty_batch(self):
        v3v = v3.BatchedSpeculativeVerifier(k=3)
        with self.assertRaises(ValueError):
            v3v.verify_batch([])
        with self.assertRaises(ValueError):
            v3v.verify_step([1, 2], [0.5], [0.5, 0.5], 999, 888)
        with self.assertRaises(ValueError):
            v3.BatchedSpeculativeVerifier(k=0)
        with self.assertRaises(ValueError):
            v3.BatchedSpeculativeVerifier(max_sequences=0)

    def test_acceptance_rate_and_zero_evaluations(self):
        v3v = v3.BatchedSpeculativeVerifier(k=3)
        self.assertEqual(0.0, v3v.get_speedup_ratio())
        self.assertEqual(0.0, v3v.get_acceptance_rate())
        tokens, pd, pt = make_steps(1)[0]
        v3v.verify_step(tokens, pd, pt, 999, 888)
        self.assertEqual(1.0, v3v.get_acceptance_rate())  # seq0 accepts all 3 drafts


if __name__ == '__main__':
    unittest.main()
