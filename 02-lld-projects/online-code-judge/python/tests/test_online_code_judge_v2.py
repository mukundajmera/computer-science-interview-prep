"""Tests for the v2-extended track of online-code-judge (Python).

v2 adds a RUNNING verdict, an ExecutionResult, a LanguageRunner abstraction
with Python and Java runners, and a RunnerFactory. Verdicts come from the
runner results: error -> RE, over the time limit -> TLE, over the memory
limit -> MLE, output mismatch -> WA.
"""
import os
import sys
import importlib.util


def load_v2():
    path = os.path.join(os.path.dirname(__file__), "..", "v2-extended", "judge.py")
    spec = importlib.util.spec_from_file_location("judge_v2", path)
    module = importlib.util.module_from_spec(spec)
    sys.modules["judge_v2"] = module
    spec.loader.exec_module(module)
    return module


def make_judge(module, time_limit_ms=1000, memory_limit_kb=256000):
    judge = module.CodeJudge()
    problem = module.Problem("p1", [module.TestCase("1 2", "1 2")], time_limit_ms, memory_limit_kb)
    judge.add_problem(problem)
    return judge


def verdict_for(module, judge, sid, code, language="PYTHON"):
    judge.submit(module.Submission(sid, "u1", "p1", language, code))
    return judge.get_verdict(sid)


def test_v2_verdicts_from_the_runner():
    module = load_v2()
    judge = make_judge(module)
    assert verdict_for(module, judge, "s_ac", "print('1 2')") == module.Verdict.AC
    assert verdict_for(module, judge, "s_wa", "WA") == module.Verdict.WA
    assert verdict_for(module, judge, "s_tle", "TLE") == module.Verdict.TLE
    assert verdict_for(module, judge, "s_mle", "MLE") == module.Verdict.MLE
    assert verdict_for(module, judge, "s_re", "RE") == module.Verdict.RE


def test_v2_running_is_a_transient_verdict():
    # v2 adds RUNNING: a submission may leave PENDING or RUNNING, but a
    # terminal verdict cannot change.
    module = load_v2()
    sub = module.Submission("s1", "u1", "p1", "PYTHON", "x")
    assert sub.update_verdict(module.Verdict.RUNNING)
    assert sub.verdict == module.Verdict.RUNNING
    assert sub.update_verdict(module.Verdict.AC)
    assert not sub.update_verdict(module.Verdict.WA)
    assert sub.verdict == module.Verdict.AC


def test_v2_terminal_verdict_does_not_change():
    module = load_v2()
    judge = make_judge(module)
    sub = module.Submission("s1", "u1", "p1", "PYTHON", "TLE")
    judge.submit(sub)
    assert sub.verdict == module.Verdict.TLE
    assert not sub.update_verdict(module.Verdict.AC)
    assert sub.verdict == module.Verdict.TLE


def test_v2_missing_problem_is_ce():
    module = load_v2()
    judge = module.CodeJudge()
    judge.submit(module.Submission("s_ce", "u", "missing_problem", "PYTHON", "print('hi')"))
    assert judge.get_verdict("s_ce") == module.Verdict.CE


def test_v2_missing_submission_is_none():
    module = load_v2()
    judge = module.CodeJudge()
    assert judge.get_verdict("none") is None


def test_v2_limits_are_strict():
    # Pinned as current behavior: the checks are strict greater-than, so a
    # result exactly on the limit passes. The TLE marker runs at 2000 ms and
    # the MLE marker at 1000000 kb; both return empty output, so the expected
    # output is empty here to isolate the limit checks.
    module = load_v2()
    judge = module.CodeJudge()
    judge.add_problem(module.Problem("p1", [module.TestCase("in", "")], 2000, 1000000))
    assert verdict_for(module, judge, "s_tle_edge", "TLE") == module.Verdict.AC
    assert verdict_for(module, judge, "s_mle_edge", "MLE") == module.Verdict.AC


def test_v2_marker_priority():
    # Pinned as current behavior: the runner reports the markers in the
    # order TLE, MLE, RE, WA.
    module = load_v2()
    judge = make_judge(module)
    assert verdict_for(module, judge, "s_tm", "TLE MLE") == module.Verdict.TLE
    assert verdict_for(module, judge, "s_mw", "MLE WA") == module.Verdict.MLE
    assert verdict_for(module, judge, "s_rw", "RE WA") == module.Verdict.RE


def test_v2_each_test_case_is_checked():
    # The runner echoes the input, so a problem whose expected outputs match
    # the inputs is AC, and one wrong expected output is WA.
    module = load_v2()
    judge = module.CodeJudge()
    cases = [module.TestCase("a", "a"), module.TestCase("b", "b"), module.TestCase("c", "c")]
    judge.add_problem(module.Problem("p_ok", cases, 1000, 256000))
    judge.submit(module.Submission("s_ok", "u1", "p_ok", "PYTHON", "echo"))
    assert judge.get_verdict("s_ok") == module.Verdict.AC

    bad = [module.TestCase("a", "a"), module.TestCase("b", "not-b")]
    judge.add_problem(module.Problem("p_bad", bad, 1000, 256000))
    judge.submit(module.Submission("s_bad", "u1", "p_bad", "PYTHON", "echo"))
    assert judge.get_verdict("s_bad") == module.Verdict.WA


def test_v2_unknown_language_falls_back_to_the_python_runner():
    # Pinned as current behavior: RunnerFactory returns PythonRunner for any
    # language it does not know.
    module = load_v2()
    runner = module.RunnerFactory.get_runner("COBOL")
    assert isinstance(runner, module.PythonRunner)
    judge = make_judge(module)
    assert verdict_for(module, judge, "s_cb", "print('1 2')", language="COBOL") == module.Verdict.AC


def test_v2_java_runner_delegates_to_the_python_runner():
    # Pinned as current behavior: JavaRunner executes exactly like
    # PythonRunner.
    module = load_v2()
    result = module.JavaRunner().execute("TLE", "in")
    assert result.time_taken_ms == 2000
    judge = make_judge(module)
    assert verdict_for(module, judge, "s_java", "TLE", language="JAVA") == module.Verdict.TLE
