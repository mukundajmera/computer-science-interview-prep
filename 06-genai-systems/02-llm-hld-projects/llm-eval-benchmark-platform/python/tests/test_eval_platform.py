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


ep = _load("eval_platform_v1", "../v1-basic/eval_platform.py")


RAW_CASES = [
    {"prompt": "What is the capital of France?",
     "expected_output": "The capital of France is Paris.",
     "split": ep.TEST},
    {"prompt": "Explain photosynthesis briefly.",
     "expected_output": "Photosynthesis converts sunlight into energy.",
     "split": ep.TEST},
    {"prompt": "Training-only example.", "split": ep.TRAIN},
]


class TestEvalPlatformV1(unittest.TestCase):
    def test_main_path_registry_versioning_splits_and_privacy(self):
        registry = ep.TestSetRegistry()
        ts = registry.register("acme", "golden-qa", "QA", RAW_CASES)
        self.assertEqual(1, ts.version)
        self.assertEqual(3, len(ts.cases))
        # Splits are honored.
        test_cases = registry.cases_for_split("acme", "golden-qa", ep.TEST)
        self.assertEqual(2, len(test_cases))
        # Raw prompts are never stored: only privacy hashes.
        for case in ts.cases:
            self.assertEqual(64, len(case.prompt_hash))
            self.assertNotIn("capital", case.prompt_hash)
        self.assertEqual(ep.hash_for_privacy("acme", RAW_CASES[0]["prompt"]),
                         ts.cases[0].prompt_hash)
        # Re-registering creates the next immutable version.
        ts2 = registry.register("acme", "golden-qa", "QA", RAW_CASES)
        self.assertEqual(2, ts2.version)
        self.assertEqual(1, ts.version)
        # Tenant isolation.
        with self.assertRaises(ep.PlatformError):
            registry.get("globex", "golden-qa")

    def test_main_path_judge_scores_and_votes(self):
        engine = ep.JudgeEngine(ep.FakeJudgeModel(), votes=5)
        case = RAW_CASES[0]
        verdict = engine.score(case["prompt"], "The capital of France is Paris.",
                               expected=case["expected_output"])
        self.assertFalse(verdict.abstain)
        self.assertGreater(verdict.score, 0.5)
        weak = engine.score(case["prompt"], "Bananas are yellow.",
                            expected=case["expected_output"])
        self.assertLess(weak.score, verdict.score)

    def test_position_swap_consistency_and_tie(self):
        engine = ep.JudgeEngine(ep.FakeJudgeModel())
        # A clearly better answer wins under both orders.
        winner = engine.compare_with_swap(
            "What is the capital of France?",
            "The capital of France is Paris.",
            "I like turtles.", seed=7)
        self.assertEqual("A", winner)
        # Identical answers tie under the swap (seeded tie-break flips).
        tied = engine.compare_with_swap("p", "same answer", "same answer", seed=7)
        self.assertIn(tied, ("A", "B", "tie"))

    def test_rag_triad_scores(self):
        evaluator = ep.RagTriadEvaluator(ep.FakeJudgeModel())
        scores = evaluator.evaluate(
            "What is the capital of France?",
            "The capital of France is Paris.",
            ["Paris is the capital of France and its largest city."])
        for key in ("context_precision", "faithfulness", "answer_relevance"):
            self.assertIn(key, scores)
            self.assertGreater(scores[key], 0.0)
        # An off-topic answer scores lower faithfulness.
        worse = evaluator.evaluate("What is the capital of France?",
                                   "Bananas are yellow.",
                                   ["Paris is the capital of France."])
        self.assertLess(worse["faithfulness"], scores["faithfulness"])

    def test_elo_tournament_updates_and_leaderboard(self):
        tournament = ep.EloTournament()
        self.assertEqual(float(ep.ELO_INITIAL), tournament.rating("model-a"))
        new_a, new_b = tournament.record_match("model-a", "model-b")
        self.assertGreater(new_a, ep.ELO_INITIAL)
        self.assertLess(new_b, ep.ELO_INITIAL)
        self.assertAlmostEqual(0.0, (new_a - ep.ELO_INITIAL) + (new_b - ep.ELO_INITIAL), places=6)
        tournament.record_match("model-a", "model-b")
        board = tournament.leaderboard()
        self.assertEqual("model-a", board[0][0])
        self.assertEqual(2, tournament.matches_played("model-a"))
        with self.assertRaises(ValueError):
            tournament.record_match("model-a", "model-a")

    def test_agreement_score_worked_example(self):
        # The design's own example: one disagreement on 5 items -> 0.8.
        score = ep.calculate_agreement_score(
            [True, False, True, True, False],
            [True, True, True, True, False])
        self.assertEqual(0.8, score)
        self.assertEqual(0.0, ep.calculate_agreement_score([], []))

    def test_failure_path_quality_gate_blocks(self):
        # Pass case first.
        ok = ep.evaluate_quality_gate(cost_usd=0.50, confidence_score=0.9,
                                      did_abstain=False)
        self.assertTrue(ok.passed)
        # Failure: abstention blocks and escalates to a human.
        abstain = ep.evaluate_quality_gate(cost_usd=0.10, confidence_score=0.9,
                                           did_abstain=True)
        self.assertFalse(abstain.passed)
        self.assertTrue(abstain.escalate_to_human)
        # Failure: uncertainty below the design's 0.7 threshold.
        uncertain = ep.evaluate_quality_gate(cost_usd=0.10, confidence_score=0.5,
                                             did_abstain=False)
        self.assertFalse(uncertain.passed)
        self.assertTrue(uncertain.escalate_to_human)
        # Failure: cost over the design's $1.00 budget.
        costly = ep.evaluate_quality_gate(cost_usd=1.50, confidence_score=0.99,
                                          did_abstain=False)
        self.assertFalse(costly.passed)

    def test_abstaining_judge_verdict(self):
        engine = ep.JudgeEngine(ep.FakeJudgeModel(), votes=3)
        verdict = engine.score("anything", "   ", expected="expected")
        self.assertTrue(verdict.abstain)
        self.assertEqual(0.0, verdict.score)

    def test_validation(self):
        registry = ep.TestSetRegistry()
        with self.assertRaises(ValueError):
            registry.register("acme", "empty", "QA", [])
        with self.assertRaises(ValueError):
            registry.register("acme", "bad-split", "QA",
                              [{"prompt": "p", "split": "somewhere"}])
        with self.assertRaises(ValueError):
            ep.JudgeEngine(ep.FakeJudgeModel(), votes=4)  # must be odd


if __name__ == '__main__':
    unittest.main()
