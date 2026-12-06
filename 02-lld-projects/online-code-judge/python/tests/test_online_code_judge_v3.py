"""Tests for the v3-optimized track of online-code-judge (Python).

v3 keeps the v2 runner model but judges asynchronously: submissions go on a
queue and worker threads process them. The judge is OnlineCodeJudge, a
submission starts as PENDING, and stop() shuts the workers down.
"""
import os
import sys
import threading
import time
import importlib.util


def load_v3():
    path = os.path.join(os.path.dirname(__file__), "..", "v3-optimized", "online_code_judge.py")
    spec = importlib.util.spec_from_file_location("judge_v3", path)
    module = importlib.util.module_from_spec(spec)
    sys.modules["judge_v3"] = module
    spec.loader.exec_module(module)
    return module


def add_problem(module, judge, pid="p1", expected="1 2", time_limit_ms=1000, memory_limit_kb=256000):
    judge.add_problem(module.Problem(pid, [module.TestCase("1 2", expected)], time_limit_ms, memory_limit_kb))


def wait_verdict(judge, sid, timeout=5.0):
    deadline = time.time() + timeout
    while time.time() < deadline:
        verdict = judge.get_verdict(sid)
        if verdict not in ("PENDING", "RUNNING"):
            return verdict
        time.sleep(0.01)
    return judge.get_verdict(sid)


def test_v3_starts_pending_and_reaches_a_terminal_verdict():
    module = load_v3()
    judge = module.OnlineCodeJudge(1)
    try:
        add_problem(module, judge)
        sub = module.Submission("s1", "u1", "p1", "PYTHON", "print('1 2')")
        assert sub.get_verdict() == module.Verdict.PENDING
        judge.submit(sub)
        assert wait_verdict(judge, "s1") == module.Verdict.AC
    finally:
        judge.stop()


def test_v3_all_verdicts_through_the_queue():
    module = load_v3()
    judge = module.OnlineCodeJudge(2)
    try:
        add_problem(module, judge)
        for name, code in [("AC", "print('1 2')"), ("WA", "WA"), ("TLE", "TLE"), ("MLE", "MLE"), ("RE", "RE")]:
            judge.submit(module.Submission("s_" + name, "u1", "p1", "PYTHON", code))
        for name in ["AC", "WA", "TLE", "MLE", "RE"]:
            assert wait_verdict(judge, "s_" + name) == getattr(module.Verdict, name)
    finally:
        judge.stop()


def test_v3_missing_problem_is_ce_and_unknown_id_is_none():
    module = load_v3()
    judge = module.OnlineCodeJudge(1)
    try:
        assert judge.get_verdict("none") is None
        judge.submit(module.Submission("s_ce", "u", "missing_problem", "PYTHON", "print('hi')"))
        assert wait_verdict(judge, "s_ce") == module.Verdict.CE
    finally:
        judge.stop()


def test_v3_terminal_verdict_does_not_change():
    module = load_v3()
    judge = module.OnlineCodeJudge(1)
    try:
        add_problem(module, judge)
        sub = module.Submission("s1", "u1", "p1", "PYTHON", "TLE")
        judge.submit(sub)
        assert wait_verdict(judge, "s1") == module.Verdict.TLE
        assert not sub.update_verdict(module.Verdict.AC)
        assert sub.get_verdict() == module.Verdict.TLE
    finally:
        judge.stop()


def test_v3_language_is_ignored_by_the_factory():
    # Pinned as current behavior: v3 has a single FakeRunner and
    # RunnerFactory returns it for every language.
    module = load_v3()
    assert isinstance(module.RunnerFactory.get_runner("JAVA"), module.FakeRunner)
    assert isinstance(module.RunnerFactory.get_runner("COBOL"), module.FakeRunner)
    judge = module.OnlineCodeJudge(1)
    try:
        add_problem(module, judge)
        judge.submit(module.Submission("s_java", "u1", "p1", "JAVA", "TLE"))
        assert wait_verdict(judge, "s_java") == module.Verdict.TLE
    finally:
        judge.stop()


def test_v3_workers_are_started_and_stopped():
    module = load_v3()
    judge = module.OnlineCodeJudge(3)
    assert len(judge.workers) == 3
    assert all(w.is_alive() for w in judge.workers)
    judge.stop()
    assert not any(w.is_alive() for w in judge.workers)


def test_v3_stop_drains_the_queue():
    # Pinned as current behavior: a worker loops while it is running OR the
    # queue is non-empty, so submissions already queued are still judged
    # after stop().
    module = load_v3()
    judge = module.OnlineCodeJudge(1)
    add_problem(module, judge)
    ids = ["s%d" % i for i in range(20)]
    for sid in ids:
        judge.submit(module.Submission(sid, "u1", "p1", "PYTHON", "print('1 2')"))
    judge.stop()
    for sid in ids:
        assert wait_verdict(judge, sid) == module.Verdict.AC


def test_v3_worker_exception_marks_the_submission_re():
    # A problem that breaks _process (here test_cases=None) used to leave the
    # submission stuck at RUNNING. It now ends as RE, and the worker survives.
    module = load_v3()
    judge = module.OnlineCodeJudge(1)
    try:
        judge.add_problem(module.Problem("p_bad", None, 1000, 256000))
        judge.submit(module.Submission("s_bad", "u1", "p_bad", "PYTHON", "print('1 2')"))
        assert wait_verdict(judge, "s_bad") == module.Verdict.RE
        # Regression guard (passes on old code too): the worker survives and judges the next submission.
        add_problem(module, judge)
        judge.submit(module.Submission("s_ok", "u1", "p1", "PYTHON", "print('1 2')"))
        assert wait_verdict(judge, "s_ok") == module.Verdict.AC
    finally:
        judge.stop()


def test_v3_runner_exception_marks_the_submission_re():
    module = load_v3()
    judge = module.OnlineCodeJudge(1)

    class Boom:
        def execute(self, code, input_str):
            raise RuntimeError("sandbox crashed")

    original = module.RunnerFactory.get_runner
    module.RunnerFactory.get_runner = staticmethod(lambda language: Boom())
    try:
        add_problem(module, judge)
        judge.submit(module.Submission("s1", "u1", "p1", "PYTHON", "print('1 2')"))
        assert wait_verdict(judge, "s1") == module.Verdict.RE
    finally:
        module.RunnerFactory.get_runner = original
        judge.stop()


def test_v3_crashed_submission_is_marked_done_on_the_queue():
    module = load_v3()
    judge = module.OnlineCodeJudge(1)
    try:
        judge.add_problem(module.Problem("p_bad", None, 1000, 256000))
        judge.submit(module.Submission("s_bad", "u1", "p_bad", "PYTHON", "x"))
        deadline = time.time() + 5
        while judge.submission_queue.unfinished_tasks and time.time() < deadline:
            time.sleep(0.01)
        assert judge.submission_queue.unfinished_tasks == 0
    finally:
        judge.stop()


def test_v3_verdict_access_waits_for_the_submission_lock():
    module = load_v3()
    sub = module.Submission("s1", "u1", "p1", "PYTHON", "x")
    done = []

    def reader():
        done.append(sub.get_verdict())

    with sub._lock:
        t = threading.Thread(target=reader)
        t.start()
        time.sleep(0.2)
        assert done == []
    t.join(5)
    assert done == [module.Verdict.PENDING]
