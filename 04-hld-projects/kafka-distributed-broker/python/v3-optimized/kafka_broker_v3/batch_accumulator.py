"""v3 producer batching with compression (PITFALLS.md "Ignoring the
Network").

At the DESIGN doc's 5M events/sec, one network request per message is the
bottleneck; real producers accumulate per-partition batches and send on a
size or linger trigger, compressed. BatchAccumulator buffers messages per
partition, flushes a zlib-compressed batch when the buffered bytes reach
batch_size_bytes or the linger window expires (injectable clock), and
refuses to buffer past max_buffered_bytes across ALL partitions with a
BackpressureError: memory stays bounded when the broker is slow, which is
the back-pressure story the pitfalls doc asks for. Flush order per
partition is append order; the compression ratio is reported so tests can
prove the bytes on the wire shrink.
"""
import zlib
from typing import Callable, Dict, List, Optional, Tuple


class BackpressureError(Exception):
    pass


class CompressedBatch:
    def __init__(self, partition_id: str, messages: List[bytes]):
        self.partition_id = partition_id
        self.messages = list(messages)
        self.uncompressed_bytes = sum(len(m) for m in self.messages)
        payload = b"".join(len(m).to_bytes(4, "big") + m for m in self.messages)
        self.compressed_payload = zlib.compress(payload)

    @property
    def compressed_bytes(self) -> int:
        return len(self.compressed_payload)

    def compression_ratio(self) -> float:
        if self.uncompressed_bytes == 0:
            return 1.0
        return self.compressed_bytes / self.uncompressed_bytes


class BatchAccumulator:
    def __init__(self, batch_size_bytes: int = 256, linger_ms: float = 100.0,
                 max_buffered_bytes: int = 65536,
                 clock: Optional[Callable[[], float]] = None):
        if batch_size_bytes < 1 or max_buffered_bytes < batch_size_bytes:
            raise ValueError("max_buffered_bytes must fit at least one batch")
        self.batch_size_bytes = batch_size_bytes
        self.linger_ms = linger_ms
        self.max_buffered_bytes = max_buffered_bytes
        self.clock = clock or (lambda: 0.0)
        # partition_id -> (messages, buffered_bytes, first_enqueue_ms)
        self._buffers: Dict[str, Tuple[list, int, float]] = {}

    def _total_buffered(self) -> int:
        return sum(b[1] for b in self._buffers.values())

    def add(self, partition_id: str, data: bytes) -> Optional[CompressedBatch]:
        """Buffers a message; returns a flushed batch when the partition's
        buffer reaches batch_size_bytes, else None."""
        now = self.clock()
        if partition_id not in self._buffers:
            self._buffers[partition_id] = ([], 0, now)
        messages, buffered, first_ms = self._buffers[partition_id]
        if self._total_buffered() + len(data) > self.max_buffered_bytes:
            raise BackpressureError(
                "accumulator byte bound reached; flush before producing more")
        messages.append(data)
        buffered += len(data)
        self._buffers[partition_id] = (messages, buffered, first_ms)
        if buffered >= self.batch_size_bytes:
            return self._flush(partition_id)
        return None

    def poll_due(self) -> List[CompressedBatch]:
        """Flushes every partition whose oldest buffered message has waited
        at least linger_ms. Size-triggered flushes don't wait."""
        now = self.clock()
        due = [pid for pid, (_, _b, first_ms) in self._buffers.items()
               if now - first_ms >= self.linger_ms]
        return [self._flush(pid) for pid in due]

    def _flush(self, partition_id: str) -> CompressedBatch:
        messages, _buffered, _first = self._buffers.pop(partition_id)
        return CompressedBatch(partition_id, messages)

    def pending_bytes(self) -> int:
        return self._total_buffered()
