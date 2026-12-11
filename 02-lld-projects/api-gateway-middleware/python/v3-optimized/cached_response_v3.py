"""A stored response snapshot: status, headers, body and the store timestamp."""

from typing import Dict, Optional


class CachedResponse:
    """Immutable copy of a response as it looked when it was cached.

    Headers are copied on the way in and on the way out, so a caller that
    mutates a served response cannot rewrite the cached copy.

    Time Complexity: O(H) to copy H headers, O(1) per accessor.
    Space Complexity: O(H + B) for a body of B characters.
    """

    __slots__ = ("_status_code", "_headers", "_body", "_stored_at_ms")

    def __init__(
        self,
        status_code: int,
        headers: Optional[Dict[str, str]],
        body: str,
        stored_at_ms: int,
    ) -> None:
        self._status_code = status_code
        self._headers = dict(headers or {})
        self._body = body or ""
        self._stored_at_ms = stored_at_ms

    @classmethod
    def from_response(cls, response, now_ms: int) -> "CachedResponse":
        return cls(response.status_code, response.headers, response.body, now_ms)

    @property
    def status_code(self) -> int:
        return self._status_code

    @property
    def headers(self) -> Dict[str, str]:
        return dict(self._headers)

    @property
    def body(self) -> str:
        return self._body

    @property
    def stored_at_ms(self) -> int:
        return self._stored_at_ms

    def copy_into(self, target) -> None:
        """Write this snapshot into a live response, leaving other headers alone."""
        target.status_code = self._status_code
        for name, value in self._headers.items():
            target.set_header(name, value)
        target.body = self._body
