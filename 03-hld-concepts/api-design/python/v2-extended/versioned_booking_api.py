"""Booking API v2: a retry with the same key but a different request is rejected.

v1 returns the first booking for any reuse of an idempotency key, even when the
second request asks for a different event or user. That hides a client bug.
v2 remembers what the first request asked for and raises when a reused key
arrives with a different event or user.
"""

from dataclasses import dataclass
from threading import Lock
from typing import Dict, List, Optional, Tuple


class IdempotencyConflictError(ValueError):
    """The idempotency key was already used for a different request."""


@dataclass(frozen=True)
class Booking:
    booking_id: str
    event_id: str
    user_id: str


class VersionedBookingApi:
    def __init__(self) -> None:
        self._bookings: List[Booking] = []
        self._by_key: Dict[str, Booking] = {}
        self._sequence = 1
        self._lock = Lock()

    def post_v1_events_event_id_bookings(self, event_id: str, user_id: str, idempotency_key: str) -> Booking:
        if not idempotency_key or idempotency_key.isspace():
            raise ValueError("idempotency_key must not be blank")

        # The lookup, the comparison and the insert share one lock, so two
        # concurrent first requests with the same key create one booking.
        with self._lock:
            existing = self._by_key.get(idempotency_key)
            if existing is not None:
                if existing.event_id != event_id or existing.user_id != user_id:
                    raise IdempotencyConflictError(
                        "idempotency key %r was used for a different request" % idempotency_key
                    )
                return existing

            booking = Booking(
                booking_id="b-%d" % self._sequence,
                event_id=event_id,
                user_id=user_id,
            )
            self._sequence += 1
            self._bookings.append(booking)
            self._by_key[idempotency_key] = booking
            return booking

    def get_v1_bookings_offset(self, offset: int, limit: int) -> List[Booking]:
        with self._lock:
            start = max(0, min(offset, len(self._bookings)))
            end = max(start, min(start + limit, len(self._bookings)))
            return self._bookings[start:end]

    def get_v1_bookings_cursor(self, cursor: Optional[str], limit: int) -> Tuple[List[Booking], Optional[str], bool]:
        with self._lock:
            start = int(cursor) if cursor is not None else 0
            end = max(start, min(start + limit, len(self._bookings)))
            items = self._bookings[start:end]
            has_more = end < len(self._bookings)
            next_cursor = str(end) if has_more else None
            return items, next_cursor, has_more


if __name__ == "__main__":
    api = VersionedBookingApi()
    print("Create 1:", api.post_v1_events_event_id_bookings("e-100", "u-1", "req-1"))
    print("Create 1 retry:", api.post_v1_events_event_id_bookings("e-100", "u-1", "req-1"))
    try:
        api.post_v1_events_event_id_bookings("e-999", "u-1", "req-1")
    except IdempotencyConflictError as error:
        print("Conflict:", error)
