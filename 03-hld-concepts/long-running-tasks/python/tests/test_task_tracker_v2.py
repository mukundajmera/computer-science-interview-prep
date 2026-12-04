"""Tests for the v2 task tracker: retry on failure.
The module is loaded under its own name so these tests never exercise another version."""
import importlib.util
import os
import sys
import threading
import time
import unittest

_PATH = os.path.join(os.path.dirname(__file__), "..", "v2-extended", "task_tracker.py")
_spec = importlib.util.spec_from_file_location("task_tracker_v2", _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
TaskTracker = _module.TaskTracker
TaskInfo = _module.TaskInfo
TaskStatus = _module.TaskStatus
TaskContext = _module.TaskContext


class SpyLock:
    def __init__(self):
        self.entered = 0
        self.exited = 0

    def __enter__(self):
        self.entered += 1

    def __exit__(self, *exc):
        self.exited += 1
        return False


class Clock:
    def __init__(self, now=1000.0):
        self.now = now

    def __call__(self):
        return self.now


class TestTrackerV2(unittest.TestCase):
    def setUp(self):
        self.clock = Clock()
        self.t = TaskTracker()

    def tearDown(self):
        self.t.shutdown()

    def run_task(self, action, **kwargs):
        """Submit and wait until the worker has finished (the callback runs last)."""
        done = threading.Event()
        task_id = self.t.submit_task(action, lambda info: done.set(), **kwargs)
        self.assertTrue(done.wait(5.0))
        return task_id, self.t.get_task_info(task_id)

    def test_a_successful_task_completes_with_its_result(self):
        task_id, info = self.run_task(lambda ctx: "out")
        self.assertEqual((TaskStatus.COMPLETED, "out", 100, None), (info.status, info.result, info.progress, info.error))
        self.assertEqual(task_id, info.task_id)
        self.assertEqual(1, info.attempts)

    def test_a_failing_task_records_the_error(self):
        def boom(ctx):
            raise RuntimeError("boom")
        _, info = self.run_task(boom)
        self.assertEqual((TaskStatus.FAILED, "boom", None, 1), (info.status, info.error, info.result, info.attempts))

    def test_progress_is_validated(self):
        info = TaskInfo("t")
        ctx = TaskContext(info, threading.Event())
        ctx.set_progress(0)
        ctx.set_progress(100)
        self.assertEqual(100, info.progress)
        for bad in (-1, 101):
            with self.assertRaises(ValueError) as caught:
                ctx.set_progress(bad)
            self.assertEqual("Progress must be between 0 and 100", str(caught.exception))
        self.assertEqual(100, info.progress)

    def test_a_new_task_info_starts_queued(self):
        info = TaskInfo("t")
        self.assertEqual((TaskStatus.QUEUED, 0, None, None, 0), (info.status, info.progress, info.result, info.error,
                                                                  info.attempts))

    def test_unknown_tasks(self):
        self.assertIsNone(self.t.get_task_info("nope"))
        self.assertIs(False, self.t.cancel_task("nope"))

    def test_a_running_task_can_be_cancelled(self):
        started, release = threading.Event(), threading.Event()
        done = threading.Event()

        def action(ctx):
            started.set()
            release.wait(5.0)
            return "late"
        task_id = self.t.submit_task(action, lambda info: done.set())
        self.assertTrue(started.wait(5.0))
        self.assertEqual(TaskStatus.RUNNING, self.t.get_task_info(task_id).status)
        self.assertIs(True, self.t.cancel_task(task_id))
        release.set()
        self.assertTrue(done.wait(5.0))
        info = self.t.get_task_info(task_id)
        self.assertEqual((TaskStatus.CANCELLED, None), (info.status, info.result))
        self.assertIs(False, self.t.cancel_task(task_id))

    def test_a_finished_task_cannot_be_cancelled(self):
        task_id, info = self.run_task(lambda ctx: "x")
        self.assertIs(False, self.t.cancel_task(task_id))
        self.assertEqual(TaskStatus.COMPLETED, info.status)

    def test_a_failed_task_cannot_be_cancelled(self):
        def boom(ctx):
            raise RuntimeError("x")
        task_id, info = self.run_task(boom)
        self.assertIs(False, self.t.cancel_task(task_id))
        self.assertEqual(TaskStatus.FAILED, info.status)

    def test_a_task_that_checks_for_cancellation_sees_it(self):
        started, seen, done = threading.Event(), threading.Event(), threading.Event()

        def action(ctx):
            started.set()
            while not ctx.is_cancelled():
                time.sleep(0.005)
            seen.set()
        task_id = self.t.submit_task(action, lambda info: done.set())
        self.assertTrue(started.wait(5.0))
        self.t.cancel_task(task_id)
        self.assertTrue(seen.wait(5.0))
        self.assertTrue(done.wait(5.0))
        self.assertEqual(TaskStatus.CANCELLED, self.t.get_task_info(task_id).status)

    def test_is_cancelled_is_true_for_either_signal(self):
        info = TaskInfo("t")
        stop = threading.Event()
        ctx = TaskContext(info, stop)
        self.assertIs(False, ctx.is_cancelled())
        stop.set()
        self.assertIs(True, ctx.is_cancelled())
        other = TaskInfo("u")
        other.status = TaskStatus.CANCELLED
        self.assertIs(True, TaskContext(other, threading.Event()).is_cancelled())

    def test_cancel_signals_the_running_task_through_its_stop_event(self):
        started, release, done = threading.Event(), threading.Event(), threading.Event()
        captured = []

        def action(ctx):
            captured.append(ctx)
            started.set()
            release.wait(5.0)
        task_id = self.t.submit_task(action, lambda info: done.set())
        self.assertTrue(started.wait(5.0))
        self.assertFalse(captured[0].stop_event.is_set())
        self.t.cancel_task(task_id)
        self.assertEqual(TaskStatus.CANCELLED, self.t.get_task_info(task_id).status)
        self.assertTrue(captured[0].stop_event.is_set())
        release.set()
        self.assertTrue(done.wait(5.0))

    def test_shutdown_stops_running_tasks_and_waits_for_them(self):
        started, finished = threading.Event(), threading.Event()

        def action(ctx):
            started.set()
            ctx.stop_event.wait(5.0)
            time.sleep(0.3)
            finished.set()
        task_id = self.t.submit_task(action)
        self.assertTrue(started.wait(5.0))
        self.t.shutdown()
        self.assertTrue(finished.is_set())
        self.assertEqual(TaskStatus.CANCELLED, self.t.get_task_info(task_id).status)

    def test_the_callback_receives_the_finished_task_info(self):
        got = []
        done = threading.Event()
        task_id = self.t.submit_task(lambda ctx: "r", lambda info: (got.append(info), done.set()))
        self.assertTrue(done.wait(5.0))
        self.assertIs(self.t.get_task_info(task_id), got[0])
        self.assertEqual(TaskStatus.COMPLETED, got[0].status)

    def test_a_task_without_a_callback_still_finishes(self):
        task_id = self.t.submit_task(lambda ctx: "r")
        for _ in range(500):
            if self.t.get_task_info(task_id).status == TaskStatus.COMPLETED:
                break
            time.sleep(0.01)
        self.assertEqual(TaskStatus.COMPLETED, self.t.get_task_info(task_id).status)

    def test_a_finished_task_releases_its_worker_bookkeeping(self):
        task_id, _ = self.run_task(lambda ctx: "x")
        for _ in range(500):
            if task_id not in self.t.threads:
                break
            time.sleep(0.01)
        self.assertNotIn(task_id, self.t.stop_events)
        self.assertNotIn(task_id, self.t.threads)

    def test_a_task_with_no_retries_runs_once(self):
        calls = []

        def boom(ctx):
            calls.append(1)
            raise RuntimeError("boom")
        _, info = self.run_task(boom, max_retries=0)
        self.assertEqual((1, 1, TaskStatus.FAILED), (len(calls), info.attempts, info.status))

    def test_a_failing_task_is_retried_until_it_succeeds(self):
        calls = []
        seen_progress = []

        def flaky(ctx):
            calls.append(1)
            seen_progress.append(ctx.task_info.progress)
            ctx.set_progress(60)
            if len(calls) < 3:
                raise RuntimeError("flaky %d" % len(calls))
            return "ok"
        _, info = self.run_task(flaky, max_retries=2)
        self.assertEqual((TaskStatus.COMPLETED, "ok", 3, None, 100), (info.status, info.result, info.attempts,
                                                                       info.error, info.progress))
        self.assertEqual([0, 0, 0], seen_progress)

    def test_a_task_fails_when_the_last_retry_fails(self):
        calls = []

        def boom(ctx):
            calls.append(1)
            raise RuntimeError("boom %d" % len(calls))
        _, info = self.run_task(boom, max_retries=2)
        self.assertEqual((TaskStatus.FAILED, "boom 3", 3, 3), (info.status, info.error, info.attempts, len(calls)))

    def test_a_cancelled_task_is_not_retried(self):
        started, release, done = threading.Event(), threading.Event(), threading.Event()
        calls = []

        def action(ctx):
            calls.append(1)
            started.set()
            release.wait(5.0)
            raise RuntimeError("late failure")
        task_id = self.t.submit_task(action, lambda info: done.set(), max_retries=5)
        self.assertTrue(started.wait(5.0))
        self.t.cancel_task(task_id)
        release.set()
        self.assertTrue(done.wait(5.0))
        info = self.t.get_task_info(task_id)
        self.assertEqual((1, 1), (len(calls), info.attempts))

    def test_negative_retries_are_rejected_before_anything_is_created(self):
        with self.assertRaises(ValueError) as caught:
            self.t.submit_task(lambda ctx: "x", max_retries=-1)
        self.assertEqual("max_retries must be >= 0", str(caught.exception))
        self.assertEqual({}, self.t.tasks)

    def test_a_non_runtime_failure_is_retried_and_then_recorded(self):
        def bad(ctx):
            raise ValueError("v")
        _, info = self.run_task(bad, max_retries=1)
        self.assertEqual((TaskStatus.FAILED, 2, "v"), (info.status, info.attempts, info.error))

    def test_status_values(self):
        self.assertEqual(("QUEUED", "RUNNING", "COMPLETED", "FAILED", "CANCELLED"),
                         (TaskStatus.QUEUED.value, TaskStatus.RUNNING.value, TaskStatus.COMPLETED.value,
                          TaskStatus.FAILED.value, TaskStatus.CANCELLED.value))

    def test_every_lock_use_is_entered_and_released(self):
        spy = SpyLock()
        self.t._lock = spy
        task_id, _ = self.run_task(lambda ctx: "out")
        # submit: register task, register thread; worker: start, finish, cleanup; plus the info read in run_task
        self.assertEqual((6, 6), (spy.entered, spy.exited))
        self.t.get_task_info(task_id)
        self.assertEqual((7, 7), (spy.entered, spy.exited))
        self.t.cancel_task(task_id)
        self.assertEqual((8, 8), (spy.entered, spy.exited))
        self.t.shutdown()
        self.assertEqual((9, 9), (spy.entered, spy.exited))

    def test_the_failure_path_also_holds_the_lock(self):
        spy = SpyLock()
        self.t._lock = spy

        def bad(ctx):
            raise ValueError("v")
        self.run_task(bad)
        # submit: 2, worker: start, record failure, cleanup; plus the info read in run_task
        self.assertEqual((6, 6), (spy.entered, spy.exited))


if __name__ == "__main__":
    unittest.main()
