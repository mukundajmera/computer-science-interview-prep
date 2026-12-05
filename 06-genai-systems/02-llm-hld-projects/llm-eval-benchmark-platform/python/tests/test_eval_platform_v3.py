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


ep = _load("eval_platform_v3_metered", "../v3-optimized/eval_platform.py")


def metered(cost=0.25, budget=1.0):
    return ep.MeteredJudge(ep.FakeJudgeModel(), cost_per_call=cost, budget_usd=budget)


class RecordingJudge(ep.FakeJudgeModel):
    def __init__(self):
        self.seen = []

    def score(self, prompt, response, expected, context):
        self.seen.append(("score", prompt, response, expected, context))
        return super().score(prompt, response, expected, context)

    def compare(self, prompt, response_a, response_b, seed):
        self.seen.append(("compare", prompt, response_a, response_b, seed))
        return "B"


class TestMeteredJudgeV3(unittest.TestCase):
    def test_every_score_and_compare_is_charged(self):
        judge = metered()
        judge.score("p", "answer", "answer", None)
        judge.compare("p", "a", "b", 1)
        self.assertEqual((judge.calls, judge.cost_usd), (2, 0.5))

    def test_the_call_that_would_pass_the_budget_is_refused(self):
        judge = metered(cost=0.25, budget=1.0)
        for _ in range(4):
            judge.score("p", "x", "x", None)
        self.assertEqual(judge.cost_usd, 1.0)  # exactly the budget is allowed
        with self.assertRaises(ep.PlatformError) as ctx:
            judge.score("p", "x", "x", None)
        self.assertEqual(str(ctx.exception), "evaluation budget exhausted")
        self.assertEqual((judge.calls, judge.cost_usd), (4, 1.0))

    def test_a_refused_compare_is_not_charged(self):
        judge = metered(cost=0.5, budget=0.5)
        judge.compare("p", "a", "b", 1)
        with self.assertRaises(ep.PlatformError):
            judge.compare("p", "a", "b", 1)
        self.assertEqual(judge.calls, 1)

    def test_a_majority_vote_costs_one_call_per_vote(self):
        judge = metered(cost=0.25, budget=1.0)
        engine = ep.JudgeEngine(judge, votes=3)
        verdict = engine.score("p", "Paris", "Paris", None)
        self.assertEqual((judge.calls, judge.cost_usd, verdict.score), (3, 0.75, 1.0))
        with self.assertRaises(ep.PlatformError):
            engine.score("p", "Paris", "Paris", None)  # needs 3 more, only 1 fits
        self.assertEqual(judge.calls, 4)

    def test_verdicts_match_the_wrapped_judge(self):
        plain = ep.FakeJudgeModel()
        judge = metered()
        self.assertEqual(judge.score("p", "a b", "a b c", None), plain.score("p", "a b", "a b c", None))
        self.assertEqual(judge.compare("alpha beta", "alpha", "gamma", 3), plain.compare("alpha beta", "alpha", "gamma", 3))

    def test_the_gate_uses_the_metered_cost(self):
        judge = metered(cost=0.25, budget=1.0)
        judge.score("p", "x", "x", None)
        self.assertEqual(judge.gate(0.9, False), ep.GateResult(True, "gate passed"))
        self.assertEqual(judge.gate(0.9, True).reason, "judge abstained from evaluation")
        self.assertEqual(judge.gate(0.5, False).reason, "high uncertainty detected")

    def test_a_budget_above_the_gate_limit_blocks_the_release(self):
        judge = metered(cost=0.6, budget=2.0)
        for _ in range(3):
            judge.score("p", "x", "x", None)
        result = judge.gate(0.9, False)
        self.assertFalse(result.passed)
        self.assertEqual(result.reason, "evaluation cost exceeded budget")

    def test_validation_and_defaults(self):
        for kwargs, text in (({"cost_per_call": 0}, "cost_per_call must be positive and at most 1000000000000.0"),
                             ({"budget_usd": 0}, "budget_usd must be positive and at most 1000000000000.0")):
            with self.assertRaises(ValueError) as ctx:
                ep.MeteredJudge(ep.FakeJudgeModel(), **kwargs)
            self.assertEqual(str(ctx.exception), text)
        judge = ep.MeteredJudge(ep.FakeJudgeModel())
        self.assertEqual((judge.cost_per_call, judge.budget_usd, judge.calls), (0.01, 1.0, 0))

    def test_arguments_and_results_are_forwarded_unchanged(self):
        inner = RecordingJudge()
        judge = ep.MeteredJudge(inner)
        judge.score("pr", "resp", "exp", "ctx")
        self.assertEqual(judge.compare("pr", "a", "b", 7), "B")
        self.assertEqual(inner.seen, [("score", "pr", "resp", "exp", "ctx"), ("compare", "pr", "a", "b", 7)])

    def test_float_noise_does_not_refuse_a_call_that_fits_the_budget(self):
        for cost, budget, allowed in ((0.1, 0.3, 3), (0.1, 0.6, 6)):
            judge = metered(cost=cost, budget=budget)
            for _ in range(allowed):
                judge.score("p", "x", "x", None)
            self.assertEqual(judge.calls, allowed)
            with self.assertRaises(ep.PlatformError):
                judge.score("p", "x", "x", None)
            self.assertEqual(judge.calls, allowed)
        self.assertEqual(metered(cost=0.1, budget=0.3).cost_usd, 0.0)
        judge = metered(cost=0.1, budget=0.3)
        for _ in range(3):
            judge.score("p", "x", "x", None)
        self.assertEqual(judge.cost_usd, 0.3)

    def test_non_finite_and_out_of_range_values_are_rejected(self):
        for name in ("cost_per_call", "budget_usd"):
            text = "%s must be positive and at most 1000000000000.0" % name
            for bad in (float("nan"), float("inf"), -0.1, 0, 1e305, 1e308, 1.0000001e12):
                with self.assertRaises(ValueError) as ctx:
                    ep.MeteredJudge(ep.FakeJudgeModel(), **{name: bad})
                self.assertEqual(text, str(ctx.exception))
        judge = ep.MeteredJudge(ep.FakeJudgeModel(), cost_per_call=1e12, budget_usd=1e12)
        judge.score("p", "x", "x", None)  # the upper bound itself is allowed, no overflow
        self.assertEqual(1, judge.calls)

    def test_a_fee_above_the_budget_is_refused_on_the_first_call(self):
        judge = metered(cost=3e-6, budget=2e-6)
        with self.assertRaises(ep.PlatformError) as ctx:
            judge.score("p", "x", "x", None)
        self.assertEqual("evaluation budget exhausted", str(ctx.exception))
        self.assertEqual(judge.calls, 0)

    def test_micro_dollar_scale_allows_exactly_three_one_micro_fee_calls(self):
        judge = metered(cost=1e-6, budget=3e-6)
        for _ in range(3):
            judge.score("p", "x", "x", None)
        self.assertEqual((judge.calls, judge.cost_usd), (3, 3e-6))
        with self.assertRaises(ep.PlatformError):
            judge.score("p", "x", "x", None)
        judge = metered(cost=4e-6, budget=1e-5)  # below 1e-5: two calls fit, the third does not
        judge.score("p", "x", "x", None)
        judge.score("p", "x", "x", None)
        with self.assertRaises(ep.PlatformError):
            judge.score("p", "x", "x", None)

    def test_the_gate_cost_is_the_metered_cost_not_the_call_count_or_budget(self):
        judge = metered(cost=0.25, budget=2.0)
        judge.score("p", "x", "x", None)
        judge.score("p", "x", "x", None)
        self.assertEqual(judge.gate(0.9, False), ep.GateResult(True, "gate passed"))  # cost 0.5
        judge = metered(cost=0.25, budget=2.0)
        for _ in range(4):  # 4 calls is above 1.0 but the cost is exactly 1.0
            judge.score("p", "x", "x", None)
        self.assertEqual(judge.cost_usd, 1.0)
        self.assertEqual(judge.gate(0.9, False), ep.GateResult(True, "gate passed"))
        judge.score("p", "x", "x", None)  # 1.25 is over the 1.0 gate limit
        self.assertEqual(judge.gate(0.9, False).reason, "evaluation cost exceeded budget")

    def test_a_call_that_costs_exactly_the_budget_is_allowed_despite_float_noise(self):
        judge = metered(cost=4.1, budget=4.1)  # 4.1 * 1e6 is 4099999.9999999995
        judge.score("p", "x", "x", None)
        self.assertEqual(judge.calls, 1)
        with self.assertRaises(ep.PlatformError):
            judge.score("p", "x", "x", None)

    def test_cost_is_reported_to_micro_dollar_precision(self):
        judge = metered(cost=0.000004, budget=1.0)
        judge.score("p", "x", "x", None)
        self.assertEqual(judge.cost_usd, 0.000004)
        judge = metered(cost=0.0000004, budget=1.0)
        judge.score("p", "x", "x", None)
        self.assertEqual(judge.cost_usd, 0.0)


if __name__ == "__main__":
    unittest.main()
