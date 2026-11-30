"""v3-optimized: the Tool Gateway's own optimizations from DESIGN.md.

The design's Tool Gateway box names two runtime optimizations that v2
omits:

  3. Check idempotency key (Redis) -> If duplicate: return cached result
  Circuit breaker: per-tool (open after 5 failures)

Both are measured with exact operation counts (underlying tool
invocations), never wall time.
"""

from typing import Any, Dict

import importlib.util
import os
import sys


def _load_v2():
    # One shared sys.modules instance: tests load the same name.
    name = "orchestrator_v2"
    if name in sys.modules:
        return sys.modules[name]
    path = os.path.abspath(os.path.join(
        os.path.dirname(__file__), "..", "v2-extended", "orchestrator_v2.py"))
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)
    return module


v2 = _load_v2()

# DESIGN.md, Tool Gateway: "Circuit breaker: per-tool (open after 5 failures)".
CIRCUIT_BREAKER_THRESHOLD = 5
IDEMPOTENCY_CACHE_CAPACITY = 1000


class CircuitOpenError(Exception):
    """The per-tool circuit is open; the call never reaches the tool."""


class IdempotencyCache(object):
    """Bounded idempotency store (DESIGN.md: Redis; in-memory here).

    Insertion-order eviction keeps the newest `capacity` results.
    """

    def __init__(self, capacity=IDEMPOTENCY_CACHE_CAPACITY):
        self.capacity = capacity
        self._entries = {}  # type: Dict[str, Any]
        self.hits = 0

    def get(self, tool_call_id):
        if tool_call_id in self._entries:
            self.hits += 1
            return True, self._entries[tool_call_id]
        return False, None

    def put(self, tool_call_id, result):
        if tool_call_id in self._entries:
            return
        while len(self._entries) >= self.capacity:
            self._entries.pop(next(iter(self._entries)))
        self._entries[tool_call_id] = result


class ResilientToolGateway(v2.ToolGateway):
    """v2 gateway + idempotency cache + per-tool circuit breaker."""

    def __init__(self, tools, max_retries=v2.DEFAULT_TOOL_RETRIES,
                 cache_capacity=IDEMPOTENCY_CACHE_CAPACITY):
        super(ResilientToolGateway, self).__init__(tools, max_retries)
        self.cache = IdempotencyCache(cache_capacity)
        self._consecutive_failures = {}  # tool_name -> int
        self._open_circuits = set()      # tool_name
        self.circuit_short_circuits = 0

    def execute(self, tool_call_id, tool_name, parameters):
        found, cached = self.cache.get(tool_call_id)
        if found:
            return cached  # duplicate call: never reaches the tool
        if tool_name in self._open_circuits:
            self.circuit_short_circuits += 1
            raise CircuitOpenError("circuit open for %s" % tool_name)
        try:
            result = super(ResilientToolGateway, self).execute(
                tool_call_id, tool_name, parameters)
        except Exception:
            failures = self._consecutive_failures.get(tool_name, 0) + 1
            self._consecutive_failures[tool_name] = failures
            if failures >= CIRCUIT_BREAKER_THRESHOLD:
                self._open_circuits.add(tool_name)
            raise
        self._consecutive_failures[tool_name] = 0
        self.cache.put(tool_call_id, result)
        return result
