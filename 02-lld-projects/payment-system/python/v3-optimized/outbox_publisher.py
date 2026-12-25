"""OutboxPublisher for payment-system (v3-optimized)."""

from dataclasses import dataclass
import threading
from typing import Any, Callable, Dict, List


@dataclass
class OutboxEvent:
    event_id: str
    topic: str
    payload: Any
    published: bool = False


class OutboxPublisher:
    """Transactional outbox ensuring at-least-once event publication."""

    def __init__(self) -> None:
        self._lock = threading.Lock()
        self._events: Dict[str, OutboxEvent] = {}

    def enqueue(self, event_id: str, topic: str, payload: Any) -> bool:
        with self._lock:
            if event_id in self._events:
                return False
            self._events[event_id] = OutboxEvent(event_id=event_id, topic=topic, payload=payload)
            return True

    def publish_pending(self, handler: Callable[[OutboxEvent], None]) -> int:
        with self._lock:
            pending = [e for e in self._events.values() if not e.published]
        count = 0
        for event in pending:
            handler(event)
            with self._lock:
                event.published = True
            count += 1
        return count

    def pending_count(self) -> int:
        with self._lock:
            return sum(1 for e in self._events.values() if not e.published)

    def published_count(self) -> int:
        with self._lock:
            return sum(1 for e in self._events.values() if e.published)

    def describe(self) -> str:
        return (
            f"OutboxPublisher:pending={self.pending_count()},"
            f"published={self.published_count()}"
        )
