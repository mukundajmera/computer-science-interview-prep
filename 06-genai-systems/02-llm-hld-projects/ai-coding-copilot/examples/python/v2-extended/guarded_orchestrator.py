"""Interview session orchestrator v2: phase transitions follow a rule table.

v1 lets a caller jump to any phase, so a session can go from orientation straight to
optimize with no implement or verify step in the log. v2 allows only these moves:

    orientation -> implement
    implement   -> verify
    verify      -> implement or optimize
    optimize    -> verify

Any other move raises ValueError, changes nothing and logs nothing. This file is self
contained: the models are copied from v1 so the folder runs alone.
"""

from dataclasses import dataclass, field
from enum import Enum
from typing import Dict, List


class InterviewFormat(Enum):
    STRUCTURED = "structured"
    OPEN_ENDED = "open_ended"


class InterviewPhase(Enum):
    ORIENTATION = "orientation"
    IMPLEMENT = "implement"
    VERIFY = "verify"
    OPTIMIZE = "optimize"


class RubricDimension(Enum):
    APPROACH = "approach"
    CONTROL = "control"
    VERIFICATION = "verification"
    COMMUNICATION = "communication"


@dataclass
class SessionEvent:
    event_type: str
    detail: str


@dataclass
class InterviewSession:
    session_id: str
    interview_format: InterviewFormat
    current_phase: InterviewPhase
    events: List[SessionEvent] = field(default_factory=list)
    scores: Dict[RubricDimension, int] = field(default_factory=dict)


ALLOWED_NEXT = {
    InterviewPhase.ORIENTATION: (InterviewPhase.IMPLEMENT,),
    InterviewPhase.IMPLEMENT: (InterviewPhase.VERIFY,),
    InterviewPhase.VERIFY: (InterviewPhase.IMPLEMENT, InterviewPhase.OPTIMIZE),
    InterviewPhase.OPTIMIZE: (InterviewPhase.VERIFY,),
}


class GuardedInterviewOrchestrator:
    """Same calls as the v1 orchestrator, plus a guarded transitionPhase."""

    def startSession(self, session_id: str, interview_format: InterviewFormat) -> InterviewSession:
        return InterviewSession(session_id, interview_format, InterviewPhase.ORIENTATION)

    def allowedNext(self, session: InterviewSession) -> List[str]:
        """Phase names the session may move to now, in rule-table order."""
        return [phase.value for phase in ALLOWED_NEXT[session.current_phase]]

    def transitionPhase(self, session: InterviewSession, next_phase: InterviewPhase) -> None:
        if next_phase not in ALLOWED_NEXT[session.current_phase]:
            raise ValueError(
                "illegal transition: %s -> %s" % (session.current_phase.value, next_phase.value)
            )
        session.current_phase = next_phase
        session.events.append(SessionEvent("phase_transition", next_phase.value))

    def recordAiAction(self, session: InterviewSession, prompt_summary: str) -> None:
        session.events.append(SessionEvent("ai_action", prompt_summary))

    def recordVerificationEvent(self, session: InterviewSession, verification_summary: str) -> None:
        session.events.append(SessionEvent("verification_event", verification_summary))

    def recordRubricObservation(self, session: InterviewSession, dimension: RubricDimension, score: int) -> None:
        if score < 1 or score > 5:
            raise ValueError("score must be between 1 and 5")
        session.scores[dimension] = score

    def sessionSummary(self, session: InterviewSession) -> Dict[str, object]:
        average = sum(session.scores.values()) / len(session.scores) if session.scores else 0.0
        return {
            "session_id": session.session_id,
            "format": session.interview_format.value,
            "phase": session.current_phase.value,
            "events": len(session.events),
            "rubric_average": round(average, 2),
            "allowed_next": self.allowedNext(session),
        }


if __name__ == "__main__":
    orchestrator = GuardedInterviewOrchestrator()
    demo = orchestrator.startSession("demo-2", InterviewFormat.STRUCTURED)
    orchestrator.transitionPhase(demo, InterviewPhase.IMPLEMENT)
    try:
        orchestrator.transitionPhase(demo, InterviewPhase.OPTIMIZE)
    except ValueError as error:
        print(error)
    orchestrator.transitionPhase(demo, InterviewPhase.VERIFY)
    print(orchestrator.sessionSummary(demo))
