"""v3-optimized context window manager: indexed counters and compile caching.

v1's hot paths are scans: `requires_summarization` walks every segment on
each call, and `_evict_to_fit` does O(N) list-membership checks inside an
O(N) filter (O(N^2) overall). This track keeps v1's exact semantics but
moves the bookkeeping to indexes maintained on write:

- **Running counters**: total tokens and per-priority token sums are
  updated on add/remove, so `requires_summarization` and the budget check
  are O(1) instead of O(N) scans.
- **Per-priority FIFO buckets**: eviction pops from per-priority deques
  in the same order v1 uses (HISTORY, then RAG_CONTEXT, then TOOL_DEF),
  and survivors are filtered with a set lookup, not a list scan.
- **Compile caching**: the compiled output is memoized and invalidated by
  any mutation, so a repeated `compile()` of unchanged state costs no
  eviction or reorder work.

The class exposes `operation_counts` (tokenizer calls, segment visits for
summarization checks, eviction runs) so the difference is measurable in
operation counts, not wall time. v1 and v2 are untouched.
"""

import importlib.util
import os
import sys
from collections import deque

# Share one v1 module instance with any test/app that already loaded it,
# so enum and exception identity is unique across the process.
_v1 = sys.modules.get("context_manager_v1")
if _v1 is None:
    _module_path = os.path.abspath(os.path.join(
        os.path.dirname(__file__), '..', 'v1-basic', 'context_manager.py'))
    _spec = importlib.util.spec_from_file_location("context_manager_v1", _module_path)
    _v1 = importlib.util.module_from_spec(_spec)
    sys.modules["context_manager_v1"] = _v1
    _spec.loader.exec_module(_v1)

Priority = _v1.Priority
TokenizerInterface = _v1.TokenizerInterface
FallbackTokenizer = _v1.FallbackTokenizer
ContextOverflowError = _v1.ContextOverflowError
ContextSegment = _v1.ContextSegment

_EVICTION_ORDER = (Priority.HISTORY, Priority.RAG_CONTEXT, Priority.TOOL_DEF)
_MANDATORY = (Priority.SYSTEM, Priority.USER_QUERY)


class IndexedContextWindowManager:
    """v1-compatible context window manager with O(1) budget checks."""

    def __init__(self, total_budget: int, soft_limit_ratio: float = 0.8,
                 tokenizer: TokenizerInterface = None):
        self._total_budget = total_budget
        self._soft_limit_ratio = soft_limit_ratio
        self._tokenizer = tokenizer if tokenizer is not None else FallbackTokenizer()
        self._segments = []                      # insertion order, survivors and all
        self._by_priority = {p: deque() for p in Priority}
        self._tokens_by_priority = {p: 0 for p in Priority}
        self._total_tokens = 0
        self._is_cancelled = False
        self._compile_cache = None
        self._counts = {"tokenizer_calls": 0, "summarization_segment_visits": 0,
                        "eviction_runs": 0}

    def operation_counts(self):
        return dict(self._counts)

    def cancel(self) -> None:
        self._is_cancelled = True
        self._compile_cache = None

    def add_segment(self, text: str, priority: Priority, id: str) -> None:
        estimated_tokens = self._tokenizer.estimate_tokens(text)
        self._counts["tokenizer_calls"] += 1
        segment = ContextSegment(id=id, text=text, priority=priority, token_count=estimated_tokens)
        self._segments.append(segment)
        self._by_priority[priority].append(segment)
        self._tokens_by_priority[priority] += estimated_tokens
        self._total_tokens += estimated_tokens
        self._compile_cache = None

    def remove_segment(self, id: str) -> bool:
        for index, segment in enumerate(self._segments):
            if segment.id == id:
                del self._segments[index]
                self._by_priority[segment.priority].remove(segment)
                self._tokens_by_priority[segment.priority] -= segment.token_count
                self._total_tokens -= segment.token_count
                self._compile_cache = None
                return True
        return False

    def requires_summarization(self) -> bool:
        """O(1): the HISTORY token sum is a maintained counter, not a scan."""
        history_tokens = self._tokens_by_priority[Priority.HISTORY]
        return history_tokens > self._total_budget * self._soft_limit_ratio

    def _evict_to_fit(self):
        """Same survivors and order as v1, found with counters and buckets."""
        self._counts["eviction_runs"] += 1
        if self._total_tokens <= self._total_budget:
            return list(self._segments)

        mandatory_total = sum(self._tokens_by_priority[p] for p in _MANDATORY)
        if mandatory_total > self._total_budget:
            raise ContextOverflowError(
                "Mandatory context (System + User Query) exceeds total token budget.")

        buckets = {p: deque(self._by_priority[p]) for p in Priority}
        remaining_tokens = self._total_tokens
        for priority in _EVICTION_ORDER:
            bucket = buckets[priority]
            while bucket and remaining_tokens > self._total_budget:
                remaining_tokens -= bucket.popleft().token_count

        surviving_ids = set()
        for bucket in buckets.values():
            surviving_ids.update(id(segment) for segment in bucket)
        return [segment for segment in self._segments if id(segment) in surviving_ids]

    def _reorder_for_attention(self, remaining):
        if not remaining:
            return []
        sys_segs = [s for s in remaining if s.priority == Priority.SYSTEM]
        query_segs = [s for s in remaining if s.priority == Priority.USER_QUERY]
        mid_segs = [s for s in remaining if s.priority not in _MANDATORY]
        return sys_segs + mid_segs + query_segs

    def compile(self):
        """Same output as v1; a repeat of unchanged state reuses the cache."""
        if self._is_cancelled:
            raise _v1.asyncio.CancelledError("Context assembly cancelled")
        if self._compile_cache is not None:
            return list(self._compile_cache)
        fitted_segments = self._evict_to_fit()
        attention_ordered = self._reorder_for_attention(fitted_segments)
        self._compile_cache = [seg.text for seg in attention_ordered]
        return list(self._compile_cache)
