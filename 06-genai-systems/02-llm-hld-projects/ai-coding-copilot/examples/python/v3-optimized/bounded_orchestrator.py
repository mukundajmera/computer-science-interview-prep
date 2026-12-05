"""Interview session orchestrator v3: a bounded event log with running totals.

v1 keeps every event forever and recomputes the rubric average from scratch. A long
drill therefore grows without limit. v3 keeps at most `max_events` recent events (the
oldest are dropped and counted) and keeps running totals, so a summary costs the same
after ten events or ten thousand:

- `events_total`: every event ever recorded, dropped or not.
- `events_retained` and `events_dropped`: the log now, and what fell off the front.
- per-type counts of everything recorded, and a rubric sum updated on each score change.

Phase rules from v2 are not part of this version; transitions are unguarded like v1.
This file is self contained: the models are copied from v1 so the folder runs alone.
"""

from collections import deque
from dataclasses import dataclass, field
from enum import Enum
from typing import Deque, Dict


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
class BoundedSession:
    session_id: str
    interview_format: InterviewFormat
    current_phase: InterviewPhase
    events: Deque[SessionEvent]
    events_total: int = 0
    events_dropped: int = 0
    type_counts: Dict[str, int] = field(default_factory=dict)
    scores: Dict[RubricDimension, int] = field(default_factory=dict)
    score_sum: int = 0


class BoundedInterviewOrchestrator:
    def __init__(self, max_events: int = 100):
        if max_events < 1:
            raise ValueError("max_events must be at least 1")
        self.max_events = max_events

    def startSession(self, session_id: str, interview_format: InterviewFormat) -> BoundedSession:
        return BoundedSession(
            session_id, interview_format, InterviewPhase.ORIENTATION, deque(maxlen=self.max_events)
        )

    def _log(self, session: BoundedSession, event_type: str, detail: str) -> None:
        if len(session.events) == self.max_events:
            session.events_dropped += 1
        session.events.append(SessionEvent(event_type, detail))
        session.events_total += 1
        session.type_counts[event_type] = session.type_counts.get(event_type, 0) + 1

    def transitionPhase(self, session: BoundedSession, next_phase: InterviewPhase) -> None:
        session.current_phase = next_phase
        self._log(session, "phase_transition", next_phase.value)

    def recordAiAction(self, session: BoundedSession, prompt_summary: str) -> None:
        self._log(session, "ai_action", prompt_summary)

    def recordVerificationEvent(self, session: BoundedSession, verification_summary: str) -> None:
        self._log(session, "verification_event", verification_summary)

    def recordRubricObservation(self, session: BoundedSession, dimension: RubricDimension, score: int) -> None:
        if score < 1 or score > 5:
            raise ValueError("score must be between 1 and 5")
        session.score_sum += score - session.scores.get(dimension, 0)
        session.scores[dimension] = score

    def sessionSummary(self, session: BoundedSession) -> Dict[str, object]:
        average = session.score_sum / len(session.scores) if session.scores else 0.0
        return {
            "session_id": session.session_id,
            "format": session.interview_format.value,
            "phase": session.current_phase.value,
            "events": session.events_total,
            "events_retained": len(session.events),
            "events_dropped": session.events_dropped,
            "type_counts": dict(session.type_counts),
            "rubric_average": round(average, 2),
        }


if __name__ == "__main__":
    orchestrator = BoundedInterviewOrchestrator(max_events=3)
    demo = orchestrator.startSession("demo-3", InterviewFormat.OPEN_ENDED)
    for n in range(5):
        orchestrator.recordAiAction(demo, "prompt %d" % n)
    orchestrator.recordRubricObservation(demo, RubricDimension.CONTROL, 4)
    print(orchestrator.sessionSummary(demo))
