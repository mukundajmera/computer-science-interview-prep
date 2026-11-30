"""v3-optimized distributed workflow orchestrator. v1/v2 keep their own
files untouched; v3's step-ups are the ones DESIGN.md describes:

1. Durable event-sourced state: every state change is an Event appended
   to an EventStore log, and the whole engine state is rebuilt by
   replaying the log (resume). A crashed worker is modeled by building
   a new engine over the same store - the injected dict-backed store is
   the durable medium (Cassandra in production).
2. Retries with backoff: RetryPolicy computes capped exponential
   delays; a failed activity is re-scheduled as a retry event until the
   attempt budget is spent, then fails terminally.
3. Durable timers: TIMER_STARTED/TIMER_FIRED are events, so a timer
   survives a restart and can never fire twice.
4. Idempotent task completion: completing an already-completed task
   returns the recorded result without appending a duplicate event.
"""

from enum import Enum


class EventType(Enum):
    WORKFLOW_STARTED = "WORKFLOW_STARTED"
    ACTIVITY_SCHEDULED = "ACTIVITY_SCHEDULED"
    ACTIVITY_COMPLETED = "ACTIVITY_COMPLETED"
    ACTIVITY_FAILED = "ACTIVITY_FAILED"
    ACTIVITY_RETRY_SCHEDULED = "ACTIVITY_RETRY_SCHEDULED"
    TIMER_STARTED = "TIMER_STARTED"
    TIMER_FIRED = "TIMER_FIRED"
    WORKFLOW_COMPLETED = "WORKFLOW_COMPLETED"


class Event:
    def __init__(self, event_type: EventType, event_id: str, payload=None):
        self.event_type = event_type
        self.event_id = event_id
        self.payload = payload


class EventStore:
    """The durable medium: a log per workflow id that outlives any engine instance."""

    def __init__(self):
        self._logs = {}

    def append(self, workflow_id: str, event: Event) -> None:
        self._logs.setdefault(workflow_id, []).append(event)

    def get(self, workflow_id: str):
        return list(self._logs.get(workflow_id, []))

    def size(self, workflow_id: str) -> int:
        return len(self._logs.get(workflow_id, []))


class RetryPolicy:
    """Capped exponential backoff: delay(attempt) = initial * coeff^(attempt-1), capped."""

    def __init__(self, max_attempts: int, initial_interval_ms: int,
                 backoff_coefficient: float, maximum_interval_ms: int):
        self.max_attempts = max_attempts
        self.initial_interval_ms = initial_interval_ms
        self.backoff_coefficient = backoff_coefficient
        self.maximum_interval_ms = maximum_interval_ms

    def delay_for_attempt(self, attempt: int) -> int:
        delay = self.initial_interval_ms * (self.backoff_coefficient ** (attempt - 1))
        return int(min(self.maximum_interval_ms, delay))


class ActivityState:
    def __init__(self, task_id: str, activity_name: str):
        self.task_id = task_id
        self.activity_name = activity_name
        self.attempts = 0
        self.status = "PENDING"
        self.result = None
        self.next_retry_at_ms = 0


class WorkflowEngine:
    """The event-sourced engine. All state here is a replay cache of the log."""

    def __init__(self, store: EventStore, workflow_id: str, clock):
        self._store = store
        self._workflow_id = workflow_id
        self._clock = clock
        self._activities = {}
        self._timers = {}
        self._fired_timers = set()
        self._completed = False
        for event in store.get(workflow_id):
            self._apply(event)

    @classmethod
    def start(cls, store: EventStore, workflow_id: str, clock) -> "WorkflowEngine":
        """Start a fresh workflow (appends WORKFLOW_STARTED)."""
        engine = cls(store, workflow_id, clock)
        engine._append(EventType.WORKFLOW_STARTED, f"wf:{workflow_id}:start", None)
        return engine

    @classmethod
    def resume(cls, store: EventStore, workflow_id: str, clock) -> "WorkflowEngine":
        """Crash-recovery: rebuild an engine over the durable log."""
        return cls(store, workflow_id, clock)

    def _apply(self, event: Event) -> None:
        eid = event.event_id
        t = event.event_type
        if t is EventType.ACTIVITY_SCHEDULED:
            task_id = eid[len("act:"):eid.rindex(":")]
            self._activities[task_id] = ActivityState(task_id, event.payload)
        elif t is EventType.ACTIVITY_COMPLETED:
            task_id = eid[len("done:"):]
            state = self._activities[task_id]
            state.status = "COMPLETED"
            state.result = event.payload
        elif t is EventType.ACTIVITY_RETRY_SCHEDULED:
            task_id = eid[len("retry:"):eid.rindex(":")]
            state = self._activities[task_id]
            state.attempts += 1
            state.status = "PENDING"
            state.next_retry_at_ms = event.payload
        elif t is EventType.ACTIVITY_FAILED:
            self._activities[eid[len("fail:"):]].status = "FAILED"
        elif t is EventType.TIMER_STARTED:
            self._timers[eid[len("timer:"):]] = event.payload
        elif t is EventType.TIMER_FIRED:
            self._fired_timers.add(eid[len("fired:"):])
        elif t is EventType.WORKFLOW_COMPLETED:
            self._completed = True

    def _append(self, event_type: EventType, event_id: str, payload) -> Event:
        event = Event(event_type, event_id, payload)
        self._store.append(self._workflow_id, event)
        self._apply(event)
        return event

    def _has_event(self, event_id: str) -> bool:
        return any(e.event_id == event_id for e in self._store.get(self._workflow_id))

    def schedule_activity(self, task_id: str, activity_name: str) -> None:
        """Replay-safe: scheduling the same task twice appends nothing."""
        event_id = f"act:{task_id}:schedule"
        if self._has_event(event_id):
            return
        self._append(EventType.ACTIVITY_SCHEDULED, event_id, activity_name)

    def complete_activity(self, task_id: str, result):
        """Idempotent completion: a duplicate completion returns the recorded
        result and appends no event (a redelivered worker response is safe)."""
        event_id = f"done:{task_id}"
        if self._has_event(event_id):
            return self._activities[task_id].result
        self._append(EventType.ACTIVITY_COMPLETED, event_id, result)
        return result

    def fail_activity(self, task_id: str, policy: RetryPolicy) -> str:
        """Failure with backoff: re-schedule until max_attempts, then terminal failure."""
        state = self._activities[task_id]
        next_attempt = state.attempts + 1
        if next_attempt >= policy.max_attempts:
            self._append(EventType.ACTIVITY_FAILED, f"fail:{task_id}", None)
            return "FAILED"
        retry_at = self._clock() + policy.delay_for_attempt(next_attempt + 1)
        self._append(EventType.ACTIVITY_RETRY_SCHEDULED, f"retry:{task_id}:{next_attempt}", retry_at)
        return f"RETRY_AT:{retry_at}"

    def start_timer(self, timer_id: str, delay_ms: int) -> int:
        """Durable timer: TIMER_STARTED is an event, so restart never double-schedules."""
        event_id = f"timer:{timer_id}"
        if self._has_event(event_id):
            return self._timers[timer_id]
        fire_at = self._clock() + delay_ms
        self._append(EventType.TIMER_STARTED, event_id, fire_at)
        return fire_at

    def poll_expired_timers(self, now_ms: int):
        """Fire due timers; TIMER_FIRED in the log guarantees exactly-once firing."""
        fired = []
        for timer_id, fire_at in self._timers.items():
            if fire_at <= now_ms and timer_id not in self._fired_timers:
                self._append(EventType.TIMER_FIRED, f"fired:{timer_id}", None)
                fired.append(timer_id)
        return fired

    def complete_workflow(self) -> None:
        if self._completed:
            return
        self._append(EventType.WORKFLOW_COMPLETED, f"wf:{self._workflow_id}:complete", None)

    def get_activity(self, task_id: str) -> ActivityState:
        return self._activities[task_id]

    def is_completed(self) -> bool:
        return self._completed

    def event_count(self) -> int:
        return self._store.size(self._workflow_id)

    def timer_ids(self):
        return set(self._timers.keys())
