"""Sliding-window log rate-limiting filter with an injectable millisecond clock."""

from collections import deque
import threading
import time
from typing import Callable, Deque, Dict, Optional

from authentication_filter_v3 import AuthenticationFilter
from context_v3 import HttpContext, RequestContext
from filter_chain_v3 import Filter, FilterChain


def _default_clock_ms() -> int:
    return int(time.time() * 1000)


class RateLimitingFilter(Filter):
    """Sliding-window log rate limiter keyed per client.

    Accepts an injectable millisecond clock so tests deterministically advance
    time and verify window recovery without sleeping.

    Thread Safety: Protects per-client timestamp deques with a lock while
    executing downstream filters outside the lock.

    Time Complexity: O(1) amortized per request.
    Space Complexity: O(C * max_requests) for C active clients.
    """

    def __init__(
        self,
        max_requests: int,
        window_ms: int,
        clock: Optional[Callable[[], int]] = None,
    ) -> None:
        if max_requests <= 0:
            raise ValueError("max_requests must be positive")
        if window_ms <= 0:
            raise ValueError("window_ms must be positive")
        self._max_requests: int = max_requests
        self._window_ms: int = window_ms
        self._clock: Callable[[], int] = clock if clock is not None else _default_clock_ms
        self._lock = threading.Lock()
        self._request_logs: Dict[str, Deque[int]] = {}

    def do_filter(self, context: HttpContext, chain: FilterChain) -> None:
        client_key = self._resolve_client_key(context.request)
        with self._lock:
            timestamps = self._request_logs.setdefault(client_key, deque())
            now = self._clock()
            cutoff = now - self._window_ms
            while timestamps and timestamps[0] <= cutoff:
                timestamps.popleft()

            if len(timestamps) >= self._max_requests:
                context.response.status_code = 429
                context.response.set_header("Content-Type", "application/json")
                context.response.set_header("X-RateLimit-Remaining", "0")
                context.response.body = '{"error":"Too Many Requests","status":429}'
                return

            timestamps.append(now)
            remaining = self._max_requests - len(timestamps)

        context.response.set_header("X-RateLimit-Remaining", str(remaining))
        chain.do_filter(context)

    @staticmethod
    def _resolve_client_key(request: RequestContext) -> str:
        client_id = request.get_header("X-Client-Id")
        if client_id and client_id.strip():
            return client_id
        auth = request.get_header(AuthenticationFilter.DEFAULT_HEADER)
        if auth and auth.strip():
            return auth
        return "anonymous"
