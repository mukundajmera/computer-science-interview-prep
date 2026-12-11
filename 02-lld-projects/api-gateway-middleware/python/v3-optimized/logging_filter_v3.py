"""Request and response logging middleware filter with injectable clock."""

import threading
import time
from typing import Callable, List, Optional

from context_v3 import HttpContext
from filter_chain_v3 import Filter, FilterChain


def _default_clock_ms() -> int:
    return int(time.time() * 1000)


class LoggingFilter(Filter):
    """Records incoming requests during pre-processing and responses during post-processing.

    Uses an injectable millisecond clock so elapsed latency is deterministic
    in tests without sleeping.

    Thread Safety: Synchronizes appends and snapshot reads with a lock.
    Time Complexity: O(1) per log entry; O(L) to copy entries on read.
    Space Complexity: O(L) where L is the number of retained log entries.
    """

    def __init__(self, clock: Optional[Callable[[], int]] = None) -> None:
        self._clock: Callable[[], int] = clock if clock is not None else _default_clock_ms
        self._lock = threading.Lock()
        self._entries: List[str] = []

    def do_filter(self, context: HttpContext, chain: FilterChain) -> None:
        request = context.request
        start_ms = self._clock()
        self._append("REQUEST {} {}".format(request.method, request.path))

        try:
            chain.do_filter(context)
            elapsed_ms = max(0, self._clock() - start_ms)
            self._append(
                "RESPONSE {} {} -> {} ({}ms)".format(
                    request.method,
                    request.path,
                    context.response.status_code,
                    elapsed_ms,
                )
            )
        except Exception as exc:
            elapsed_ms = max(0, self._clock() - start_ms)
            self._append(
                "RESPONSE {} {} -> ERROR {} ({}ms)".format(
                    request.method,
                    request.path,
                    type(exc).__name__,
                    elapsed_ms,
                )
            )
            raise

    def _append(self, entry: str) -> None:
        with self._lock:
            self._entries.append(entry)

    def get_entries(self) -> List[str]:
        with self._lock:
            return list(self._entries)

    def clear(self) -> None:
        with self._lock:
            self._entries.clear()
