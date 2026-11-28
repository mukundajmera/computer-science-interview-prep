"""v3-optimized tail sampler: bounded worker memory with back-pressure.

v2's tail sampler (dedup, injectable clock, windowed evaluation, late-span
fragments) is preserved. The v3 change answers PITFALLS "Ignoring
In-Memory Tail-Sampling Loss During Worker Crashes and Rebalances": the
buffer is now bounded by max_buffered_spans. When a new span would exceed
the bound, the OLDEST open window is force-evaluated early (the usual
keep/drop decision, just before its 30s elapsed) instead of dropping the
new span or growing memory without limit. forced_flush_count exposes the
back-pressure rate so an operator can alarm on it. Kept spans from a
forced flush are never discarded: they accumulate in _forced_kept and the
ingestion worker drains them into the durable writer (drain_forced_kept).

Two documented consequences. A forced flush releases the trace's dedup
memory like any evaluation, so later spans of the same trace open a fresh
fragment buffer evaluated on its own merits: a trace can legitimately be
kept in two fragments, or kept early and have a later fast fragment
dropped. And the crash-window trade-off is unchanged: spans buffered in
worker RAM are still lost on a crash; the bound caps how many.
"""
import time
from typing import Callable, Dict, List, Optional

import importlib

from .models import Span

# v2's sampler, subclassed below. The v2 package directory is hyphenated,
# so import it the same way the project tests do.
TailSamplerV2 = importlib.import_module('v2-extended.tail_sampler').TailSampler


class TailSampler(TailSamplerV2):
    def __init__(self, latency_threshold_ns: int, window_ns: int = 30_000_000_000,
                 clock: Optional[Callable[[], int]] = None,
                 max_buffered_spans: Optional[int] = None):
        super().__init__(latency_threshold_ns, window_ns, clock)
        self.max_buffered_spans = max_buffered_spans
        self.forced_flush_count = 0
        # Kept spans from forced flushes, oldest first. The ingestion
        # worker drains this into the durable writer; never discarded.
        self._forced_kept: List[Span] = []

    def buffered_span_count(self) -> int:
        return sum(len(spans) for spans in self.buffers.values())

    def ingest(self, span: Span) -> bool:
        accepted = super().ingest(span)
        if accepted:
            self._enforce_bound()
        return accepted

    def _enforce_bound(self) -> None:
        """Force-evaluates oldest windows until the buffer is back under the
        bound. Force-flushed traces get the normal keep/drop decision early
        (never silently dropped); the counter is the back-pressure signal."""
        if self.max_buffered_spans is None:
            return
        while self.buffered_span_count() > self.max_buffered_spans and self.first_seen_ns:
            oldest = min(self.first_seen_ns, key=self.first_seen_ns.get)
            kept = self.evaluate_window(oldest)
            if kept:
                self._forced_kept.extend(kept)
            self.forced_flush_count += 1

    def drain_forced_kept(self) -> List[Span]:
        """Hands the force-flushed kept spans to the caller (the ingestion
        worker appends them to the durable writer) and clears the list."""
        kept = self._forced_kept
        self._forced_kept = []
        return kept
