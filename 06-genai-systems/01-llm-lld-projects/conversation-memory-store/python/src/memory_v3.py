"""v3-optimized memory strategies: bounded storage, thread safety, streaming.

The Version Roadmap (PROBLEM.md) names v3 as "thread-safe strategies,
token-aware compression, streaming context assembly". v1's
TokenLimitedMemory keeps every message forever and re-scans the full
history on every read, so memory grows without bound and each read is
O(history). This module, following the existing src/ layout:

- ``BoundedTokenMemory``: token-aware compression with truly bounded
  memory. The oldest messages are evicted on write once the retained
  token total exceeds the budget (the newest message is always kept),
  and a running token counter makes budget checks O(1) - no read-time
  scan of dropped history.
- ``SynchronizedMemory``: a thread-safe wrapper giving any strategy
  atomic add/read/clear under one lock.
- ``iter_context``: streaming context assembly - yields one formatted
  message at a time so a caller can stream context without building the
  whole joined string first.

Semantics differ from v1's TokenLimitedMemory by design: v1 selects a
newest-fitting subset at read time (a large middle message can be
skipped while an older small one survives); v3 evicts strictly
oldest-first at write time, which is what bounded memory requires. When
nothing has been evicted, both return identical context. v1 and v2 are
untouched.
"""

import threading
from typing import Iterator, List

from memory import MemoryStrategy
from message import Message


class BoundedTokenMemory(MemoryStrategy):
    """Token-budgeted memory with bounded storage and O(1) budget checks.

    Complexity:
        add_message  - amortized O(1) (each message evicted at most once)
        get_messages - O(k) over the k retained messages only
        get_context  - O(k)
    """

    def __init__(self, max_tokens: int = 1000) -> None:
        if max_tokens < 1:
            raise ValueError("max_tokens must be at least 1")
        self._max_tokens = max_tokens
        self._messages: List[Message] = []
        self._retained_tokens = 0
        self._lock = threading.RLock()
        self._evictions = 0

    def add_message(self, message: Message) -> None:
        with self._lock:
            self._messages.append(message)
            self._retained_tokens += message.token_count()
            # Evict oldest-first until within budget; always keep the newest.
            while len(self._messages) > 1 and self._retained_tokens > self._max_tokens:
                evicted = self._messages.pop(0)
                self._retained_tokens -= evicted.token_count()
                self._evictions += 1

    def get_messages(self) -> List[Message]:
        with self._lock:
            return list(self._messages)

    def get_context(self) -> str:
        with self._lock:
            return "\n".join(str(m) for m in self._messages)

    def iter_context(self) -> Iterator[str]:
        """Stream one formatted message at a time; joining with newlines
        reproduces get_context() exactly."""
        with self._lock:
            snapshot = [str(m) for m in self._messages]
        yield from snapshot

    def clear(self) -> None:
        with self._lock:
            self._messages = []
            self._retained_tokens = 0

    @property
    def retained_tokens(self) -> int:
        """O(1): the retained token total is a maintained counter."""
        with self._lock:
            return self._retained_tokens

    @property
    def eviction_count(self) -> int:
        with self._lock:
            return self._evictions


class SynchronizedMemory(MemoryStrategy):
    """Thread-safe wrapper: every strategy method runs under one lock, and
    reads return snapshots, so concurrent writers cannot lose or tear
    updates and readers never see a half-applied mutation."""

    def __init__(self, strategy: MemoryStrategy) -> None:
        self._strategy = strategy
        self._lock = threading.RLock()

    def add_message(self, message: Message) -> None:
        with self._lock:
            self._strategy.add_message(message)

    def get_messages(self) -> List[Message]:
        with self._lock:
            return list(self._strategy.get_messages())

    def get_context(self) -> str:
        with self._lock:
            return self._strategy.get_context()

    def clear(self) -> None:
        with self._lock:
            self._strategy.clear()
