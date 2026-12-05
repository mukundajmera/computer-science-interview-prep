"""Tests for the v2 guarded phase transitions."""

import importlib.util
import os
import unittest

_PATH = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "v2-extended", "guarded_orchestrator.py")
_SPEC = importlib.util.spec_from_file_location("guarded_orchestrator_v2", _PATH)
v2 = importlib.util.module_from_spec(_SPEC)
_SPEC.loader.exec_module(v2)
Phase = v2.InterviewPhase


class TestGuardedOrchestratorV2(unittest.TestCase):
    def setUp(self) -> None:
        self.o = v2.GuardedInterviewOrchestrator()
        self.s = self.o.startSession("s", v2.InterviewFormat.STRUCTURED)

    def test_rule_table_is_exact(self) -> None:
        self.assertEqual(
            {k.value: [p.value for p in v] for k, v in v2.ALLOWED_NEXT.items()},
            {
                "orientation": ["implement"],
                "implement": ["verify"],
                "verify": ["implement", "optimize"],
                "optimize": ["verify"],
            },
        )

    def test_the_main_path_is_allowed_and_each_move_is_logged(self) -> None:
        for phase in (Phase.IMPLEMENT, Phase.VERIFY, Phase.OPTIMIZE, Phase.VERIFY):
            self.o.transitionPhase(self.s, phase)
        self.assertEqual(self.s.current_phase, Phase.VERIFY)
        self.assertEqual([e.detail for e in self.s.events], ["implement", "verify", "optimize", "verify"])

    def test_verify_can_go_back_to_implement(self) -> None:
        self.o.transitionPhase(self.s, Phase.IMPLEMENT)
        self.o.transitionPhase(self.s, Phase.VERIFY)
        self.o.transitionPhase(self.s, Phase.IMPLEMENT)
        self.assertEqual(self.o.allowedNext(self.s), ["verify"])

    def test_an_illegal_move_raises_and_changes_nothing(self) -> None:
        with self.assertRaises(ValueError) as ctx:
            self.o.transitionPhase(self.s, Phase.OPTIMIZE)
        self.assertEqual(str(ctx.exception), "illegal transition: orientation -> optimize")
        self.assertEqual(self.s.current_phase, Phase.ORIENTATION)
        self.assertEqual(self.s.events, [])

    def test_staying_in_the_same_phase_is_illegal(self) -> None:
        self.o.transitionPhase(self.s, Phase.IMPLEMENT)
        with self.assertRaises(ValueError) as ctx:
            self.o.transitionPhase(self.s, Phase.IMPLEMENT)
        self.assertEqual(str(ctx.exception), "illegal transition: implement -> implement")
        self.assertEqual(len(self.s.events), 1)

    def test_orientation_cannot_jump_to_verify_or_back(self) -> None:
        for bad in (Phase.VERIFY, Phase.ORIENTATION):
            with self.assertRaises(ValueError):
                self.o.transitionPhase(self.s, bad)
        self.o.transitionPhase(self.s, Phase.IMPLEMENT)
        with self.assertRaises(ValueError) as ctx:
            self.o.transitionPhase(self.s, Phase.ORIENTATION)
        self.assertEqual(str(ctx.exception), "illegal transition: implement -> orientation")

    def test_allowed_next_in_the_summary_and_the_v1_calls_still_work(self) -> None:
        self.o.recordAiAction(self.s, "skeleton")
        self.o.recordVerificationEvent(self.s, "ran tests")
        self.o.recordRubricObservation(self.s, v2.RubricDimension.APPROACH, 4)
        self.o.recordRubricObservation(self.s, v2.RubricDimension.CONTROL, 5)
        self.assertEqual(
            self.o.sessionSummary(self.s),
            {
                "session_id": "s",
                "format": "structured",
                "phase": "orientation",
                "events": 2,
                "rubric_average": 4.5,
                "allowed_next": ["implement"],
            },
        )

    def test_rubric_bounds(self) -> None:
        for bad in (0, 6):
            with self.assertRaises(ValueError) as ctx:
                self.o.recordRubricObservation(self.s, v2.RubricDimension.APPROACH, bad)
            self.assertEqual(str(ctx.exception), "score must be between 1 and 5")
        self.o.recordRubricObservation(self.s, v2.RubricDimension.APPROACH, 1)
        self.o.recordRubricObservation(self.s, v2.RubricDimension.APPROACH, 5)
        self.assertEqual(self.o.sessionSummary(self.s)["rubric_average"], 5.0)

    def test_enum_values_match_v1(self) -> None:
        self.assertEqual([f.value for f in v2.InterviewFormat], ["structured", "open_ended"])
        self.assertEqual([p.value for p in v2.InterviewPhase], ["orientation", "implement", "verify", "optimize"])
        self.assertEqual(
            [d.value for d in v2.RubricDimension], ["approach", "control", "verification", "communication"]
        )

    def test_rubric_average_rounds_to_two_places(self) -> None:
        for dim, score in ((v2.RubricDimension.APPROACH, 4), (v2.RubricDimension.CONTROL, 5), (v2.RubricDimension.VERIFICATION, 4)):
            self.o.recordRubricObservation(self.s, dim, score)
        self.assertEqual(self.o.sessionSummary(self.s)["rubric_average"], 4.33)

    def test_verify_summary_lists_both_exits_in_table_order(self) -> None:
        self.o.transitionPhase(self.s, Phase.IMPLEMENT)
        self.o.transitionPhase(self.s, Phase.VERIFY)
        self.assertEqual(self.o.allowedNext(self.s), ["implement", "optimize"])
        self.assertEqual(self.o.sessionSummary(self.s)["allowed_next"], ["implement", "optimize"])

    def test_event_types_and_details_are_exact(self) -> None:
        self.o.transitionPhase(self.s, Phase.IMPLEMENT)
        self.o.recordAiAction(self.s, "skeleton")
        self.o.recordVerificationEvent(self.s, "ran tests")
        self.assertEqual(
            [(e.event_type, e.detail) for e in self.s.events],
            [("phase_transition", "implement"), ("ai_action", "skeleton"), ("verification_event", "ran tests")],
        )

    def test_empty_session_average_is_zero(self) -> None:
        self.assertEqual(self.o.sessionSummary(self.s)["rubric_average"], 0.0)


if __name__ == "__main__":
    unittest.main()
