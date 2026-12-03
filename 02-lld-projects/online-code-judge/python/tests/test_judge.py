"""Tests for the v1-basic track of online-code-judge (Python)."""
import os
import sys
import importlib.util


def load_v1():
    path = os.path.join(os.path.dirname(__file__), "..", "v1-basic", "judge.py")
    spec = importlib.util.spec_from_file_location("judge_v1", path)
    module = importlib.util.module_from_spec(spec)
    sys.modules["judge_v1"] = module
    spec.loader.exec_module(module)
    return module


def make_judge(module):
    judge = module.CodeJudge()
    problem = module.Problem("p1", [module.TestCase("1 2", "1 2")], 1000, 256000)
    judge.add_problem(problem)
    return judge


def test_v1_verdicts():
    module = load_v1()
    judge = make_judge(module)
    for marker, name in [("print('1 2')", "AC"), ("WA", "WA"), ("TLE", "TLE"), ("MLE", "MLE"), ("RE", "RE")]:
        sid = "s_" + name
        judge.submit(module.Submission(sid, "u1", "p1", "PYTHON", marker))
        # Pinned as current behavior: v1 processes synchronously inside submit.
        assert judge.get_verdict(sid) == getattr(module.Verdict, name)


def test_v1_missing_problem_is_ce():
    module = load_v1()
    judge = module.CodeJudge()
    judge.submit(module.Submission("s_ce", "u", "missing_problem", "PYTHON", "print('hi')"))
    assert judge.get_verdict("s_ce") == module.Verdict.CE


def test_v1_missing_submission_is_none():
    module = load_v1()
    judge = module.CodeJudge()
    assert judge.get_verdict("none") is None


def test_v1_never_compares_output():
    # Pinned as current behavior: v1 has no runner and never looks at the
    # expected output, so any code without a marker string is AC.
    module = load_v1()
    judge = module.CodeJudge()
    problem = module.Problem("p1", [module.TestCase("in", "expected-that-wont-match")], 1000, 256000)
    judge.add_problem(problem)
    judge.submit(module.Submission("s1", "u1", "p1", "PYTHON", "print('something else')"))
    assert judge.get_verdict("s1") == module.Verdict.AC


def test_v1_marker_priority():
    # Pinned as current behavior: v1 checks the code markers in the order
    # TLE, MLE, RE, WA for every test case.
    module = load_v1()
    judge = make_judge(module)
    judge.submit(module.Submission("s_tm", "u1", "p1", "PYTHON", "TLE MLE"))
    assert judge.get_verdict("s_tm") == module.Verdict.TLE
    judge.submit(module.Submission("s_rw", "u1", "p1", "PYTHON", "RE WA"))
    assert judge.get_verdict("s_rw") == module.Verdict.RE


def test_v1_terminal_verdict_does_not_change():
    # Pinned as current behavior: v1 allows a verdict change only from PENDING.
    module = load_v1()
    sub = module.Submission("s1", "u1", "p1", "PYTHON", "TLE")
    assert sub.verdict == module.Verdict.PENDING
    assert sub.update_verdict(module.Verdict.TLE)
    assert not sub.update_verdict(module.Verdict.AC)
    assert sub.verdict == module.Verdict.TLE
