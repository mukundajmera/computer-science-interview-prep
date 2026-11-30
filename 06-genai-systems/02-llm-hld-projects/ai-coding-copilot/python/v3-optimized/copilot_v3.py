"""v3-optimized: the IDE extension's client-side optimizations.

DESIGN.md section 1 lists the key client optimizations; v3 implements the
two that change server load measurably:

  - Debouncer: wait 30-50ms, reset on each keystroke
  - Client-side LRU prefix tree completion cache (same prefix -> same
    result; a continued keystroke sequence is answered from the cached
    completion without a server roundtrip)

Everything is measured with exact operation counts (server calls, model
invocations, cache hits), never wall time; timestamps are logical inputs.
"""

from typing import Dict, Optional, Tuple

# DESIGN.md IDE extension: "Debouncer: Wait 30-50ms (reset on each keystroke)".
DEBOUNCE_MIN_MS = 30
DEBOUNCE_MAX_MS = 50
CLIENT_CACHE_CAPACITY = 1000


class Debouncer(object):
    """Logical-clock debouncer within the design's 30-50ms window."""

    def __init__(self, window_ms=DEBOUNCE_MIN_MS):
        if not DEBOUNCE_MIN_MS <= window_ms <= DEBOUNCE_MAX_MS:
            raise ValueError("window %dms outside the design's 30-50ms"
                             % window_ms)
        self.window_ms = window_ms
        self._last_keystroke_at = None
        self._pending = False
        self.suppressed = 0  # keystrokes that reset the timer

    def keystroke(self, now_ms):
        if self._pending:
            self.suppressed += 1  # previous candidate never fired
        self._last_keystroke_at = now_ms
        self._pending = True

    def due(self, now_ms):
        """True when the quiet period elapsed with a request pending."""
        if not self._pending or self._last_keystroke_at is None:
            return False
        return now_ms - self._last_keystroke_at >= self.window_ms

    def fire(self):
        self._pending = False


class PrefixTreeCache(object):
    """LRU prefix-tree completion cache (DESIGN.md section 1).

    A lookup for prefix P succeeds when a cached prefix C is a prefix of P
    and the cached completion starts with the text typed since C: the user
    is typing through a completion the server already returned, so no
    roundtrip is needed.
    """

    def __init__(self, capacity=CLIENT_CACHE_CAPACITY):
        self.capacity = capacity
        self._trie = {}  # char -> child dict; completions under None key
        self._lru = []   # cached prefixes, oldest first
        self.hits = 0

    def put(self, prefix, completion):
        node = self._trie
        for char in prefix:
            node = node.setdefault(char, {})
        if None not in node:
            self._lru.append(prefix)
        node[None] = completion
        while len(self._lru) > self.capacity:
            self._evict(self._lru.pop(0))

    def _evict(self, prefix):
        node = self._trie
        for char in prefix:
            node = node.get(char, {})
        node.pop(None, None)

    def _touch(self, prefix):
        if prefix in self._lru:
            self._lru.remove(prefix)
            self._lru.append(prefix)

    def lookup(self, prefix):
        node = self._trie
        for index, char in enumerate(prefix):
            cached = node.get(None)
            if cached is not None:
                # The cached prefix is prefix[:index]; the user typed
                # prefix[index:] since. If the cached completion starts
                # with that, they are typing through it: no roundtrip.
                typed_since = prefix[index:]
                if cached.startswith(typed_since):
                    self.hits += 1
                    self._touch(prefix[:index])
                    return cached[len(typed_since):]
            if char not in node:
                return None
            node = node[char]
        cached = node.get(None)
        if cached is not None:
            self.hits += 1
            self._touch(prefix)
            return cached
        return None


class CopilotClient(object):
    """IDE extension lifecycle: keystroke -> debounce -> cache -> server."""

    def __init__(self, server_complete, cache=None, debouncer=None):
        # server_complete: callable(prefix) -> Optional[str]
        self.server_complete = server_complete
        self.cache = cache if cache is not None else PrefixTreeCache()
        self.debouncer = debouncer if debouncer is not None else Debouncer()
        self.current_prefix = ""
        self.server_calls = 0

    def keystroke(self, char, now_ms):
        self.current_prefix += char
        self.debouncer.keystroke(now_ms)

    def flush(self, now_ms):
        """Called by the IDE timer; returns the ghost text if one is due."""
        if not self.debouncer.due(now_ms):
            return None
        self.debouncer.fire()
        remaining = self.cache.lookup(self.current_prefix)
        if remaining is not None:
            return remaining  # answered locally, no roundtrip
        self.server_calls += 1
        completion = self.server_complete(self.current_prefix)
        if completion is None:
            return None  # graceful degradation: no ghost text
        self.cache.put(self.current_prefix, completion)
        return completion
