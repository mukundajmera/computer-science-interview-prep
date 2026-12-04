"""Tests for the v3 stream job: event-time lateness (inherited from v2) and checkpoint recovery.
The module is loaded under its own name so these tests never exercise another version."""
import importlib.util
import os
import sys
import unittest
from datetime import datetime, timezone

_PATH = os.path.join(os.path.dirname(__file__), "..", "v3-optimized", "stream_job_skeleton.py")
_spec = importlib.util.spec_from_file_location("stream_job_skeleton_v3", _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
StreamJobSkeleton = _module.StreamJobSkeleton
JobConfig = _module.JobConfig
Event = _module.Event
Checkpoint = _module.Checkpoint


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


class TestStreamJobV3(unittest.TestCase):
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

    def test_checkpoints_are_immutable(self):
        with self.assertRaises(Exception):
            Checkpoint(1, 1, 1, 0).position = 2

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

    def checkpointed(self, times, every, lateness=100):
        return self.job.run_stream(ListSource(events(*times)), self.rec, self.rec, config(lateness),
                                   checkpoint_every=every)

    def test_no_checkpoint_is_taken_by_default(self):
        self.assertIsNone(self.job.last_checkpoint)
        self.run_events([1, 2, 3])
        self.assertIsNone(self.job.last_checkpoint)

    def test_a_checkpoint_is_saved_after_every_nth_record(self):
        self.checkpointed([10, 20, 30, 40, 50], 2)
        self.assertEqual(Checkpoint(4, 40, 4, 0), self.job.last_checkpoint)

    def test_the_checkpoint_follows_each_save_not_only_the_first(self):
        self.checkpointed([10, 20, 30], 1)
        self.assertEqual(Checkpoint(3, 30, 3, 0), self.job.last_checkpoint)

    def test_no_checkpoint_when_the_source_is_shorter_than_the_interval(self):
        self.checkpointed([10, 20], 3)
        self.assertIsNone(self.job.last_checkpoint)

    def test_late_records_count_toward_the_position_and_the_late_count(self):
        self.checkpointed([1000, 100, 200, 1100], 4)
        self.assertEqual(Checkpoint(4, 1100, 2, 2), self.job.last_checkpoint)

    def test_a_checkpoint_after_the_first_record_holds_its_event_time(self):
        self.checkpointed([10], 1)
        self.assertEqual(Checkpoint(1, 10, 1, 0), self.job.last_checkpoint)

    def test_a_negative_interval_is_rejected(self):
        with self.assertRaises(ValueError) as caught:
            self.checkpointed([1], -1)
        self.assertEqual("checkpoint_every must not be negative", str(caught.exception))
        self.assertEqual([], self.rec.out)

    def test_the_result_counts_late_events(self):
        result = self.checkpointed([1000, 100, 1100, 200], 0)
        self.assertEqual((2, 2), (result.processed, result.late_count))
        self.assertEqual(events(100, 200), list(result.late))

    def test_resuming_skips_the_records_before_the_checkpoint(self):
        checkpoint = Checkpoint(2, 20, 2, 0)
        result = self.job.run_stream(ListSource(events(10, 20, 30, 40)), self.rec, self.rec, config(),
                                     resume_from=checkpoint)
        self.assertEqual(["out-e30", "out-e40"], self.rec.out)
        self.assertEqual(4, result.processed)
        self.assertEqual(0, result.late_count)

    def test_resuming_restores_the_event_time_limit(self):
        checkpoint = Checkpoint(1, 1000, 1, 0)
        result = self.job.run_stream(ListSource(events(1000, 899, 900)), self.rec, self.rec, config(),
                                     resume_from=checkpoint)
        self.assertEqual(["out-e900"], self.rec.out)
        self.assertEqual(events(899), list(result.late))
        self.assertEqual(1, result.late_count)

    def test_resuming_carries_the_late_count_forward(self):
        checkpoint = Checkpoint(3, 1000, 1, 2)
        result = self.job.run_stream(ListSource(events(1000, 1, 2, 3)), self.rec, self.rec, config(),
                                     resume_from=checkpoint)
        self.assertEqual((1, 3), (result.processed, result.late_count))

    def test_resuming_at_position_zero_is_a_fresh_run(self):
        result = self.job.run_stream(ListSource(events(10, 20)), self.rec, self.rec, config(),
                                     resume_from=Checkpoint(0, None, 0, 0))
        self.assertEqual(["out-e10", "out-e20"], self.rec.out)
        self.assertEqual(2, result.processed)

    def test_resuming_from_a_checkpoint_past_the_end_of_the_source_is_rejected(self):
        with self.assertRaises(ValueError) as caught:
            self.job.run_stream(ListSource(events(1, 2)), self.rec, self.rec, config(),
                                resume_from=Checkpoint(3, 2, 3, 0))
        self.assertEqual("source has fewer records than the checkpoint position", str(caught.exception))
        self.assertEqual([], self.rec.out)

    def test_a_resumed_run_keeps_checkpointing_by_absolute_position(self):
        self.job.run_stream(ListSource(events(1, 2, 3, 4, 5, 6)), self.rec, self.rec, config(),
                            checkpoint_every=3, resume_from=Checkpoint(2, 2, 2, 0))
        self.assertEqual(Checkpoint(6, 6, 6, 0), self.job.last_checkpoint)

    def test_recovery_replays_only_the_records_after_the_last_checkpoint(self):
        times = [10, 20, 30, 40, 50]

        class Crashing(Recorder):
            def process(self, value, event_time):
                if value == "e40" and not getattr(self, "recovered", False):
                    raise RuntimeError("crash")
                return super().process(value, event_time)

        crashing = Crashing()
        with self.assertRaises(RuntimeError):
            self.job.run_stream(ListSource(events(*times)), crashing, crashing, config(), checkpoint_every=2)
        self.assertEqual(Checkpoint(2, 20, 2, 0), self.job.last_checkpoint)
        self.assertEqual(["out-e10", "out-e20", "out-e30"], crashing.out)
        crashing.recovered = True
        result = self.job.run_stream(ListSource(events(*times)), crashing, crashing, config(),
                                     checkpoint_every=2, resume_from=self.job.last_checkpoint)
        self.assertEqual(["out-e10", "out-e20", "out-e30", "out-e30", "out-e40", "out-e50"], crashing.out)
        self.assertEqual(5, result.processed)


if __name__ == "__main__":
    unittest.main()
