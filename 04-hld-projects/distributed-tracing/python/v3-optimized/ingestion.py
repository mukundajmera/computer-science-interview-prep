"""v3-optimized ingestion path: trace-partitioned routing + durable writer.

Two optimizations the docs name:

1. Partition by trace_id (PITFALLS "Partitioning Kafka Randomly Instead of
   by trace_id", FOLLOW-UPS #2): TracePartitioner routes every span of a
   trace to the same ingestion worker (md5 of trace_id, stable across
   processes), so each worker's local tail-sampling buffer always sees the
   whole trace and sampling decisions never fragment.

2. Durable buffered writer between sampling and storage (PITFALLS
   "Writing Spans Directly from Collectors to ClickHouse Without a
   Buffer"): kept spans are appended to a spool and flushed by
   flush_to_storage(); when storage degrades (failure injection) the
   spans stay spooled and drain on recovery - no telemetry loss. The
   spool stands in for a durable log (Kafka): it is in-memory here, so a
   worker crash loses the spooled spans; the design point is that a
   STORAGE outage never loses them.
   SpanStore deduplicates on (trace_id, span_id) at write time, the
   ReplacingMergeTree stand-in, so an at-least-once replay of the spool
   never double-writes.
"""
import hashlib
from typing import Callable, Dict, List, Optional, Tuple

from .models import Span
from .tail_sampler import TailSampler


class StorageUnavailableError(Exception):
    pass


class SpanStore:
    """Columnar-store stand-in with write-time dedup on (trace_id, span_id)
    (ReplacingMergeTree semantics: replayed flushes replace, not duplicate)."""

    def __init__(self):
        self._spans: Dict[Tuple[str, str], Span] = {}
        self._fail_next = 0

    def inject_failures(self, count: int) -> None:
        self._fail_next = count

    def write_batch(self, spans: List[Span]) -> None:
        if self._fail_next > 0:
            self._fail_next -= 1
            raise StorageUnavailableError("simulated storage degradation")
        for span in spans:
            self._spans[(span.trace_id, span.span_id)] = span

    def all_spans(self) -> List[Span]:
        return list(self._spans.values())

    def count(self) -> int:
        return len(self._spans)


class BufferedSpanWriter:
    """The durable Kafka-buffer stand-in between the sampler and storage:
    a spool that survives storage outages and drains on recovery."""

    def __init__(self, store: SpanStore):
        self.store = store
        self._spool: List[Span] = []
        self.flushed_span_count = 0

    def append(self, spans: List[Span]) -> None:
        self._spool.extend(spans)

    def spool_depth(self) -> int:
        return len(self._spool)

    def flush_to_storage(self) -> int:
        """Writes every spooled span. On a storage outage nothing is dropped:
        the unwritten remainder stays spooled for the next attempt."""
        remaining = list(self._spool)
        written = 0
        try:
            self.store.write_batch(remaining)
            written = len(remaining)
            remaining = []
        except StorageUnavailableError:
            written = 0
        self._spool = remaining
        self.flushed_span_count += written
        return written


class TracePartitioner:
    """Stable md5(trace_id) -> partition routing: every span of a trace
    lands on the same worker, whatever process routes it (never Python's
    salted hash())."""

    def __init__(self, partition_count: int):
        if partition_count < 1:
            raise ValueError("partition_count must be positive")
        self.partition_count = partition_count

    def partition_for(self, trace_id: str) -> int:
        digest = hashlib.md5(trace_id.encode("utf-8")).digest()
        return int.from_bytes(digest[:4], "big") % self.partition_count


class IngestionWorker:
    """One consumer-group member: a v3 bounded tail sampler plus a durable
    writer. ingest() routes-buffer-evaluates; flush_expired() closes due
    windows into the spool; flush_to_storage() drains the spool."""

    def __init__(self, worker_id: int, sampler: TailSampler, writer: BufferedSpanWriter):
        self.worker_id = worker_id
        self.sampler = sampler
        self.writer = writer

    def ingest(self, span: Span) -> bool:
        accepted = self.sampler.ingest(span)
        # A bounded sampler force-flushes the oldest window when the bound
        # is hit; the kept spans must reach the writer, never be lost.
        forced = self.sampler.drain_forced_kept()
        if forced:
            self.writer.append(forced)
        return accepted

    def flush_expired(self) -> int:
        kept = 0
        for trace_id, spans in self.sampler.flush_expired().items():
            self.writer.append(spans)
            kept += len(spans)
        return kept


class IngestionPipeline:
    """The partitioned worker fleet: route each span to its trace's worker."""

    def __init__(self, partition_count: int, latency_threshold_ns: int,
                 window_ns: int = 30_000_000_000,
                 clock: Optional[Callable[[], int]] = None,
                 max_buffered_spans_per_worker: Optional[int] = None,
                 store: Optional[SpanStore] = None):
        self.partitioner = TracePartitioner(partition_count)
        self.store = store if store is not None else SpanStore()
        self.writer = BufferedSpanWriter(self.store)
        self.workers: List[IngestionWorker] = [
            IngestionWorker(i, TailSampler(latency_threshold_ns, window_ns, clock,
                                           max_buffered_spans_per_worker),
                            self.writer)
            for i in range(partition_count)
        ]

    def worker_for(self, trace_id: str) -> IngestionWorker:
        return self.workers[self.partitioner.partition_for(trace_id)]

    def ingest(self, span: Span) -> bool:
        return self.worker_for(span.trace_id).ingest(span)

    def flush_expired(self) -> int:
        return sum(worker.flush_expired() for worker in self.workers)

    def flush_to_storage(self) -> int:
        return self.writer.flush_to_storage()
