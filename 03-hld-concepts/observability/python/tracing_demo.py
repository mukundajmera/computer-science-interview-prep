"""Runnable demo for distributed-tracing-opentelemetry.md.

Covers the doc's concepts with deterministic stand-ins, no SDK and no
wall time: W3C TraceContext traceparent format/parse, span propagation
across services as a parent-child DAG, head-based sampling decided from
the trace id at the request head, and tail-based sampling that buffers a
completed trace and keeps it when it holds an error or breaches a
latency threshold.
"""

from typing import Dict, List, Optional

TRACEPARENT_VERSION = "00"


class SpanContext:
    """The propagation unit: trace id, span id, sampled flag."""

    def __init__(self, trace_id: str, span_id: str, sampled: bool):
        self.trace_id = trace_id
        self.span_id = span_id
        self.sampled = sampled

    def format_traceparent(self) -> str:
        """W3C: version-traceid-spanid-flags (flags 01 when sampled)."""
        flags = "01" if self.sampled else "00"
        return "%s-%s-%s-%s" % (TRACEPARENT_VERSION, self.trace_id, self.span_id, flags)

    @staticmethod
    def parse_traceparent(header: str) -> "SpanContext":
        parts = header.split("-")
        if len(parts) != 4 or parts[0] != TRACEPARENT_VERSION:
            raise ValueError("not a W3C traceparent header: %r" % header)
        _, trace_id, span_id, flags = parts
        if len(trace_id) != 32 or len(span_id) != 16:
            raise ValueError("bad id lengths in traceparent: %r" % header)
        return SpanContext(trace_id, span_id, flags == "01")


class Span:
    def __init__(self, name: str, context: SpanContext, parent_span_id: Optional[str]):
        self.name = name
        self.context = context
        self.parent_span_id = parent_span_id
        self.error = False
        self.duration_ms = 0
        self.ended = False

    def record_error(self) -> None:
        self.error = True

    def end(self, duration_ms: int) -> None:
        self.duration_ms = duration_ms
        self.ended = True


class IdGenerator:
    """Deterministic ids from a counter, so tests are reproducible."""

    def __init__(self, seed: int = 0):
        self._counter = seed

    def trace_id(self) -> str:
        self._counter += 1
        return "%032x" % self._counter

    def span_id(self) -> str:
        self._counter += 1
        return "%016x" % self._counter


class HeadSampler:
    """Decides at the request head from the trace id; the decision rides
    downstream in the traceparent flags, so every service agrees."""

    def __init__(self, percent: int):
        if percent < 0 or percent > 100:
            raise ValueError("percent must be in [0, 100]")
        self.percent = percent

    def is_sampled(self, trace_id: str) -> bool:
        return int(trace_id, 16) % 100 < self.percent


class TailSampler:
    """Decides after the trace completes: keep when any span errored or
    the trace's critical-path latency breaches the threshold."""

    def __init__(self, latency_threshold_ms: int):
        self.latency_threshold_ms = latency_threshold_ms

    def should_keep(self, spans: List[Span]) -> bool:
        if not spans:
            return False
        if any(span.error for span in spans):
            return True
        critical_path = max(span.duration_ms for span in spans)
        return critical_path > self.latency_threshold_ms


class Service:
    """A microservice stand-in: continues traces from inbound headers."""

    def __init__(self, name: str, ids: IdGenerator, head_sampler: HeadSampler):
        self.name = name
        self.ids = ids
        self.head_sampler = head_sampler
        self.finished_spans: List[Span] = []

    def start_request(self, operation: str, traceparent: Optional[str] = None) -> Span:
        if traceparent is not None:
            parent = SpanContext.parse_traceparent(traceparent)
            context = SpanContext(parent.trace_id, self.ids.span_id(), parent.sampled)
            span = Span(operation, context, parent.span_id)
        else:
            trace_id = self.ids.trace_id()
            context = SpanContext(trace_id, self.ids.span_id(), self.head_sampler.is_sampled(trace_id))
            span = Span(operation, context, None)
        return span

    def call_downstream(self, downstream: "Service", operation: str, parent: Span) -> Span:
        # Propagation: the parent's context travels in the header.
        return downstream.start_request(operation, parent.context.format_traceparent())

    def finish(self, span: Span, duration_ms: int) -> None:
        span.end(duration_ms)
        self.finished_spans.append(span)


def main() -> None:
    ids = IdGenerator()
    sampler = HeadSampler(percent=10)
    gateway = Service("gateway", ids, sampler)
    orders = Service("orders", ids, sampler)

    root = gateway.start_request("POST /checkout")
    child = gateway.call_downstream(orders, "create-order", root)
    orders.finish(child, duration_ms=120)
    gateway.finish(root, duration_ms=240)

    print("traceparent seen downstream:", root.context.format_traceparent())
    print("child trace matches:", child.context.trace_id == root.context.trace_id)
    print("child parent is root:", child.parent_span_id == root.context.span_id)

    tail = TailSampler(latency_threshold_ms=200)
    print("tail keeps slow trace:", tail.should_keep([root, child]))

    child2 = gateway.call_downstream(orders, "charge-card", root)
    child2.record_error()
    orders.finish(child2, duration_ms=5)
    print("tail keeps error trace:", tail.should_keep([child2]))


if __name__ == "__main__":
    main()
