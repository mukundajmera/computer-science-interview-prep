"""Tests for the v3 bounded event log and running totals."""

import importlib.util
import os
import unittest

_PATH = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "v3-optimized", "bounded_orchestrator.py")
_SPEC = importlib.util.spec_from_file_location("bounded_orchestrator_v3", _PATH)
v3 = importlib.util.module_from_spec(_SPEC)
_SPEC.loader.exec_module(v3)
Dim = v3.RubricDimension


class TestBoundedOrchestratorV3(unittest.TestCase):
    def make(self, max_events: int = 3):
        o = v3.BoundedInterviewOrchestrator(max_events=max_events)
        return o, o.startSession("s", v3.InterviewFormat.OPEN_ENDED)

    def test_the_log_keeps_only_the_newest_events_and_counts_the_rest(self) -> None:
        o, s = self.make(3)
        for n in range(5):
            o.recordAiAction(s, "p%d" % n)
        self.assertEqual([e.detail for e in s.events], ["p2", "p3", "p4"])
        summary = o.sessionSummary(s)
        self.assertEqual((summary["events"], summary["events_retained"], summary["events_dropped"]), (5, 3, 2))

    def test_nothing_is_dropped_up_to_the_limit(self) -> None:
        o, s = self.make(3)
        for n in range(3):
            o.recordAiAction(s, "p%d" % n)
        self.assertEqual(s.events_dropped, 0)
        o.recordAiAction(s, "p3")
        self.assertEqual(s.events_dropped, 1)

    def test_type_counts_include_dropped_events(self) -> None:
        o, s = self.make(2)
        o.recordAiAction(s, "a")
        o.recordVerificationEvent(s, "v")
        o.transitionPhase(s, v3.InterviewPhase.IMPLEMENT)
        o.recordAiAction(s, "b")
        self.assertEqual(o.sessionSummary(s)["type_counts"], {"ai_action": 2, "verification_event": 1, "phase_transition": 1})
        self.assertEqual([e.event_type for e in s.events], ["phase_transition", "ai_action"])

    def test_phase_changes_are_unguarded_like_v1(self) -> None:
        o, s = self.make()
        o.transitionPhase(s, v3.InterviewPhase.OPTIMIZE)
        self.assertEqual(o.sessionSummary(s)["phase"], "optimize")
        self.assertEqual([(e.event_type, e.detail) for e in s.events], [("phase_transition", "optimize")])

    def test_rubric_average_uses_a_running_sum_and_rescoring_replaces(self) -> None:
        o, s = self.make()
        o.recordRubricObservation(s, Dim.APPROACH, 4)
        o.recordRubricObservation(s, Dim.CONTROL, 5)
        self.assertEqual(o.sessionSummary(s)["rubric_average"], 4.5)
        o.recordRubricObservation(s, Dim.APPROACH, 2)
        self.assertEqual(s.score_sum, 7)
        self.assertEqual(o.sessionSummary(s)["rubric_average"], 3.5)

    def test_empty_session_summary(self) -> None:
        o, s = self.make()
        self.assertEqual(
            o.sessionSummary(s),
            {
                "session_id": "s",
                "format": "open_ended",
                "phase": "orientation",
                "events": 0,
                "events_retained": 0,
                "events_dropped": 0,
                "type_counts": {},
                "rubric_average": 0.0,
            },
        )

    def test_a_limit_of_one_keeps_the_last_event(self) -> None:
        o, s = self.make(1)
        o.recordAiAction(s, "a")
        o.recordAiAction(s, "b")
        self.assertEqual([e.detail for e in s.events], ["b"])
        self.assertEqual(s.events_dropped, 1)

    def test_validation(self) -> None:
        with self.assertRaises(ValueError) as ctx:
            v3.BoundedInterviewOrchestrator(max_events=0)
        self.assertEqual(str(ctx.exception), "max_events must be at least 1")
        o, s = self.make()
        for bad in (0, 6):
            with self.assertRaises(ValueError) as ctx:
                o.recordRubricObservation(s, Dim.APPROACH, bad)
            self.assertEqual(str(ctx.exception), "score must be between 1 and 5")
        self.assertEqual(s.score_sum, 0)

    def test_summary_type_counts_is_a_copy(self) -> None:
        o, s = self.make()
        o.recordAiAction(s, "a")
        o.sessionSummary(s)["type_counts"]["ai_action"] = 99
        self.assertEqual(s.type_counts, {"ai_action": 1})

    def test_enum_values_match_v1(self) -> None:
        self.assertEqual([f.value for f in v3.InterviewFormat], ["structured", "open_ended"])
        self.assertEqual([p.value for p in v3.InterviewPhase], ["orientation", "implement", "verify", "optimize"])
        self.assertEqual(
            [d.value for d in v3.RubricDimension], ["approach", "control", "verification", "communication"]
        )

    def test_score_bounds_are_inclusive(self) -> None:
        o, s = self.make()
        o.recordRubricObservation(s, Dim.APPROACH, 1)
        o.recordRubricObservation(s, Dim.CONTROL, 5)
        self.assertEqual((s.scores[Dim.APPROACH], s.scores[Dim.CONTROL], s.score_sum), (1, 5, 6))

    def test_rubric_average_rounds_to_two_places(self) -> None:
        o, s = self.make()
        for dim, score in ((Dim.APPROACH, 4), (Dim.CONTROL, 5), (Dim.VERIFICATION, 4)):
            o.recordRubricObservation(s, dim, score)
        self.assertEqual(o.sessionSummary(s)["rubric_average"], 4.33)

    def test_verification_event_detail_and_default_limit(self) -> None:
        o = v3.BoundedInterviewOrchestrator()
        self.assertEqual(o.max_events, 100)
        s = o.startSession("d", v3.InterviewFormat.STRUCTURED)
        o.recordVerificationEvent(s, "ran tests")
        self.assertEqual([(e.event_type, e.detail) for e in s.events], [("verification_event", "ran tests")])
        for n in range(100):
            o.recordAiAction(s, "p%d" % n)
        self.assertEqual((s.events_total, len(s.events), s.events_dropped), (101, 100, 1))
        self.assertEqual(s.events[0].detail, "p0")

    def test_rescoring_replaces_the_stored_score(self) -> None:
        o, s = self.make()
        o.recordRubricObservation(s, Dim.APPROACH, 4)
        o.recordRubricObservation(s, Dim.APPROACH, 2)
        self.assertEqual(s.scores[Dim.APPROACH], 2)
        self.assertEqual(s.score_sum, 2)
        self.assertEqual(o.sessionSummary(s)["rubric_average"], 2.0)


if __name__ == "__main__":
    unittest.main()
