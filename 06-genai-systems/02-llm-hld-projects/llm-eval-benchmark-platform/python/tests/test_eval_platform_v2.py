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


ep = _load("eval_platform_v2_calibration", "../v2-extended/eval_platform.py")

EXPECTED = "The capital is Paris"

LABELLED = [
    ("q1", "Paris is the capital", EXPECTED, True),    # overlap 1.0: judge pass, human pass
    ("q2", "banana", EXPECTED, False),                 # 0.0: fail, fail
    ("q3", "capital", EXPECTED, True),                 # 0.25: fail, human pass (disagree)
    ("q4", "The capital is", EXPECTED, True),          # 0.75: pass, pass
    ("q5", "", EXPECTED, False),                       # empty: abstain counts as fail, fail
]


class AlwaysAbstainJudge(ep.FakeJudgeModel):
    def score(self, prompt, response, expected, context):
        return ep.JudgeVerdict(score=1.0, rationale="abstain", abstain=True, confidence=0.0)


class RecordingJudge(ep.FakeJudgeModel):
    def __init__(self):
        self.seen = []

    def score(self, prompt, response, expected, context):
        self.seen.append((prompt, response, expected, context))
        return super().score(prompt, response, expected, context)


class TestJudgeCalibrationV2(unittest.TestCase):
    def test_four_of_five_agreement_meets_the_default_threshold(self):
        result = ep.JudgeCalibrator(ep.FakeJudgeModel()).calibrate(LABELLED)
        self.assertEqual((result.agreement, result.passed, result.cases), (0.8, True, 5))

    def test_a_higher_threshold_rejects_the_same_judge(self):
        calibrator = ep.JudgeCalibrator(ep.FakeJudgeModel(), min_agreement=0.9)
        self.assertFalse(calibrator.calibrate(LABELLED).passed)
        with self.assertRaises(ep.PlatformError) as ctx:
            calibrator.ensure_calibrated(LABELLED)
        self.assertEqual(str(ctx.exception), "judge agreement 0.80 is below 0.90")

    def test_ensure_calibrated_returns_the_result_when_accepted(self):
        result = ep.JudgeCalibrator(ep.FakeJudgeModel()).ensure_calibrated(LABELLED)
        self.assertEqual(result.agreement, 0.8)

    def test_a_score_equal_to_the_pass_score_counts_as_a_pass(self):
        labelled = [("q", "a", "a b", True)]  # overlap 0.5
        self.assertEqual(ep.JudgeCalibrator(ep.FakeJudgeModel()).calibrate(labelled).agreement, 1.0)
        strict = ep.JudgeCalibrator(ep.FakeJudgeModel(), pass_score=0.6)
        self.assertEqual(strict.calibrate(labelled).agreement, 0.0)

    def test_the_pass_score_changes_borderline_calls(self):
        strict = ep.JudgeCalibrator(ep.FakeJudgeModel(), pass_score=0.8)
        # q4 (0.75) now fails against a human pass: agreement drops to 3/5.
        self.assertEqual(strict.calibrate(LABELLED).agreement, 0.6)

    def test_an_abstaining_judge_counts_as_failing(self):
        calibrator = ep.JudgeCalibrator(AlwaysAbstainJudge())
        self.assertEqual(calibrator.calibrate([("q", "x", "x", True)]).agreement, 0.0)
        self.assertEqual(calibrator.calibrate([("q", "x", "x", False)]).agreement, 1.0)

    def test_no_labelled_cases_is_an_error(self):
        with self.assertRaises(ValueError) as ctx:
            ep.JudgeCalibrator(ep.FakeJudgeModel()).calibrate([])
        self.assertEqual(str(ctx.exception), "need at least one labelled case")

    def test_threshold_validation_and_defaults(self):
        for bad in (0.0, -0.1, 1.1):
            with self.assertRaises(ValueError) as ctx:
                ep.JudgeCalibrator(ep.FakeJudgeModel(), min_agreement=bad)
            self.assertEqual(str(ctx.exception), "min_agreement must be in (0, 1]")
        ep.JudgeCalibrator(ep.FakeJudgeModel(), min_agreement=1.0)
        calibrator = ep.JudgeCalibrator(ep.FakeJudgeModel())
        self.assertEqual((calibrator.min_agreement, calibrator.pass_score), (0.8, 0.5))

    def test_the_judge_gets_prompt_response_and_expected_with_no_context(self):
        judge = RecordingJudge()
        ep.JudgeCalibrator(judge).calibrate([("pr", "resp", "exp", True)])
        self.assertEqual(judge.seen, [("pr", "resp", "exp", None)])

    def test_a_small_positive_threshold_is_accepted(self):
        calibrator = ep.JudgeCalibrator(ep.FakeJudgeModel(), min_agreement=0.05)
        self.assertEqual(calibrator.min_agreement, 0.05)

    def test_agreement_is_not_rounded(self):
        result = ep.JudgeCalibrator(ep.FakeJudgeModel()).calibrate(LABELLED[:3])  # 2 of 3 agree
        self.assertAlmostEqual(result.agreement, 2 / 3, places=12)
        self.assertEqual((result.passed, result.cases), (False, 3))


if __name__ == "__main__":
    unittest.main()
