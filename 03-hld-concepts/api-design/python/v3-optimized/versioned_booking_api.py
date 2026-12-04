"""Booking API v3: opaque keyset cursor pagination.

v2 hands out the list position as the cursor ("2"), so clients can guess or
forge it and the server must trust any integer. v3 encodes "the last booking
sequence number the client has seen" as an opaque token and returns the
bookings after it, found with a binary search. A token the server did not
issue is rejected. The v2 idempotency conflict check is kept.
"""

import base64
import re
from dataclasses import dataclass
from threading import Lock
from typing import Dict, List, Optional, Tuple

_CURSOR_PREFIX = "after:"
_DIGITS = re.compile(r"[0-9]{1,18}")


class IdempotencyConflictError(ValueError):
    """The idempotency key was already used for a different request."""


class InvalidCursorError(ValueError):
    """The cursor is not a token issued by this API."""


@dataclass(frozen=True)
class Booking:
    booking_id: str
    event_id: str
    user_id: str
    sequence: int


def encode_cursor(last_sequence: int) -> str:
    raw = (_CURSOR_PREFIX + str(last_sequence)).encode("ascii")
    return base64.urlsafe_b64encode(raw).decode("ascii").rstrip("=")


def decode_cursor(cursor: str) -> int:
    if not isinstance(cursor, str):
        raise InvalidCursorError("cursor is not valid")
    try:
        padded = cursor + "=" * (-len(cursor) % 4)
        text = base64.b64decode(padded.encode("ascii"), altchars=b"-_", validate=True).decode("ascii")
    except (ValueError, UnicodeError):
        raise InvalidCursorError("cursor is not valid")
    if not text.startswith(_CURSOR_PREFIX) or not _DIGITS.fullmatch(text[len(_CURSOR_PREFIX):]):
        raise InvalidCursorError("cursor is not valid")
    value = int(text[len(_CURSOR_PREFIX):])
    if encode_cursor(value) != cursor:
        raise InvalidCursorError("cursor is not valid")
    return value


class VersionedBookingApi:
    def __init__(self) -> None:
        self._bookings: List[Booking] = []
        self._by_key: Dict[str, Booking] = {}
        self._sequence = 1
        self._lock = Lock()

    def post_v1_events_event_id_bookings(self, event_id: str, user_id: str, idempotency_key: str) -> Booking:
        if not idempotency_key or idempotency_key.isspace():
            raise ValueError("idempotency_key must not be blank")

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
                sequence=self._sequence,
            )
            self._sequence += 1
            self._bookings.append(booking)
            self._by_key[idempotency_key] = booking
            return booking

    def get_v1_bookings_cursor(self, cursor: Optional[str], limit: int) -> Tuple[List[Booking], Optional[str], bool]:
        if limit < 1:
            raise ValueError("limit must be at least 1")
        after = decode_cursor(cursor) if cursor is not None else 0

        with self._lock:
            # Binary search for the first booking whose sequence is greater than `after`.
            low, high = 0, len(self._bookings)
            while low < high:
                mid = (low + high) // 2
                if self._bookings[mid].sequence <= after:
                    low = mid + 1
                else:
                    high = mid
            start = low
            end = min(start + limit, len(self._bookings))
            items = self._bookings[start:end]
            has_more = end < len(self._bookings)
            next_cursor = encode_cursor(items[-1].sequence) if has_more else None
            return items, next_cursor, has_more


if __name__ == "__main__":
    api = VersionedBookingApi()
    for number in range(1, 4):
        api.post_v1_events_event_id_bookings("e-%d" % number, "u-%d" % number, "req-%d" % number)
    items, next_cursor, has_more = api.get_v1_bookings_cursor(None, 2)
    print("Page 1:", items, next_cursor, has_more)
    print("Page 2:", api.get_v1_bookings_cursor(next_cursor, 2))
