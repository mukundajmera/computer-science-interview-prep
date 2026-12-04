"""Tests for the v2 stream job: event-time lateness.
The module is loaded under its own name so these tests never exercise another version."""
import importlib.util
import os
import sys
import unittest
from datetime import datetime, timezone

_PATH = os.path.join(os.path.dirname(__file__), "..", "v2-extended", "stream_job_skeleton.py")
_spec = importlib.util.spec_from_file_location("stream_job_skeleton_v2", _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
StreamJobSkeleton = _module.StreamJobSkeleton
JobConfig = _module.JobConfig
Event = _module.Event


class ListSource:
    def __init__(self, items):
        self.items = list(items)
        self.index = 0

    def read_next(self):
        if self.index < len(self.items):
            item = self.items[self.index]
            self.index += 1
            return item
        return None


class Recorder:
    """Operator and sink in one: remembers every call."""

    def __init__(self):
        self.calls = []
        self.out = []

    def process(self, value, event_time):
        self.calls.append((value, event_time))
        return "out-" + str(value)

    def write(self, record):
        self.out.append(record)


def config(lateness=100):
    return JobConfig("job", 1000, lateness)


def events(*times):
    return [Event("e%d" % t, t) for t in times]


class TestStreamJobV2(unittest.TestCase):
    def setUp(self):
        self.job = StreamJobSkeleton()
        self.rec = Recorder()

    def run_events(self, times, lateness=100):
        return self.job.run_stream(ListSource(events(*times)), self.rec, self.rec, config(lateness))

    def test_v1_run_handles_one_record_per_call(self):
        source = ListSource([1, 2])
        before = datetime.now(timezone.utc)
        self.job.run(source, self.rec, self.rec)
        self.assertEqual(["out-1"], self.rec.out)
        self.assertEqual(timezone.utc, self.rec.calls[0][1].tzinfo)
        self.assertLessEqual(before, self.rec.calls[0][1])
        self.assertLessEqual(self.rec.calls[0][1], datetime.now(timezone.utc))
        self.job.run(source, self.rec, self.rec)
        self.job.run(source, self.rec, self.rec)
        self.assertEqual(["out-1", "out-2"], self.rec.out)

    def test_job_config_keeps_its_values_and_is_immutable(self):
        c = JobConfig("name", 1000, 500)
        self.assertEqual(("name", 1000, 500), (c.job_name, c.checkpoint_interval_ms, c.allowed_lateness_ms))
        with self.assertRaises(Exception):
            c.job_name = "other"

    def test_results_are_immutable(self):
        result = self.run_events([1])
        with self.assertRaises(Exception):
            result.processed = 5

    def test_events_are_immutable(self):
        event = Event("v", 5)
        self.assertEqual(("v", 5), (event.value, event.event_time_ms))
        with self.assertRaises(Exception):
            event.value = "w"

    def test_every_on_time_event_is_processed_in_order(self):
        result = self.run_events([1000, 1050, 1100])
        self.assertEqual(["out-e1000", "out-e1050", "out-e1100"], self.rec.out)
        self.assertEqual(3, result.processed)
        self.assertEqual((), result.late)

    def test_the_operator_gets_the_event_time_as_a_utc_datetime(self):
        self.run_events([1500, 86400000])
        self.assertEqual(("e1500", datetime(1970, 1, 1, 0, 0, 1, 500000, tzinfo=timezone.utc)), self.rec.calls[0])
        self.assertEqual(datetime(1970, 1, 2, tzinfo=timezone.utc), self.rec.calls[1][1])

    def test_an_event_older_than_the_allowed_lateness_is_late(self):
        result = self.run_events([1000, 899])
        self.assertEqual(["out-e1000"], self.rec.out)
        self.assertEqual(1, result.processed)
        self.assertEqual(events(899), list(result.late))

    def test_an_event_exactly_at_the_limit_is_on_time(self):
        result = self.run_events([1000, 900])
        self.assertEqual(["out-e1000", "out-e900"], self.rec.out)
        self.assertEqual((), result.late)

    def test_late_events_never_reach_the_operator_or_the_sink(self):
        self.run_events([1000, 100, 200])
        self.assertEqual(["e1000"], [call[0] for call in self.rec.calls])
        self.assertEqual(["out-e1000"], self.rec.out)

    def test_an_older_but_on_time_event_does_not_lower_the_limit(self):
        result = self.run_events([1000, 950, 899])
        self.assertEqual(["out-e1000", "out-e950"], self.rec.out)
        self.assertEqual(events(899), list(result.late))

    def test_a_newer_event_raises_the_limit(self):
        result = self.run_events([1000, 2000, 1899, 1900])
        self.assertEqual(["out-e1000", "out-e2000", "out-e1900"], self.rec.out)
        self.assertEqual(events(1899), list(result.late))

    def test_a_late_event_does_not_move_the_limit(self):
        result = self.run_events([1000, 800, 850, 899, 900])
        self.assertEqual(["out-e1000", "out-e900"], self.rec.out)
        self.assertEqual(events(800, 850, 899), list(result.late))

    def test_zero_lateness_drops_anything_older_than_the_newest(self):
        result = self.run_events([10, 10, 9, 11, 10], lateness=0)
        self.assertEqual(["out-e10", "out-e10", "out-e11"], self.rec.out)
        self.assertEqual(events(9, 10), list(result.late))

    def test_the_first_event_is_never_late(self):
        result = self.run_events([-500, -700], lateness=100)
        self.assertEqual(["out-e-500"], self.rec.out)
        self.assertEqual(events(-700), list(result.late))

    def test_an_empty_source_gives_an_empty_result(self):
        result = self.run_events([])
        self.assertEqual(0, result.processed)
        self.assertEqual((), result.late)
        self.assertEqual([], self.rec.out)

    def test_late_events_keep_their_arrival_order(self):
        result = self.run_events([1000, 700, 600, 800, 500])
        self.assertEqual(events(700, 600, 800, 500), list(result.late))

    def test_operator_errors_reach_the_caller(self):
        class Failing:
            def __init__(self, error):
                self.error = error

            def process(self, value, event_time):
                raise self.error

        for error in (RuntimeError("boom"), ValueError("bad")):
            with self.assertRaises(type(error)) as caught:
                self.job.run_stream(ListSource(events(1)), Failing(error), self.rec, config())
            self.assertEqual(str(error), str(caught.exception))


if __name__ == "__main__":
    unittest.main()
