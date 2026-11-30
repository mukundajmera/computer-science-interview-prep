"""
Token Streaming Server - v3-optimized.

Keeps the v2 contract - bounded producer/consumer queue with pause/resume
signaling, heartbeat pings, budget aborts, cancellation propagation, chunking
policy, metrics - and adds the optimization the design points to:
**batched consumer draining with SSE event coalescing**.

In v2's bounded pipeline the consumer wakes per token: one
``asyncio.wait_for(queue.get())`` wakeup per token, one SSE event per
flushed chunk. For T tokens that is T consumer wakeups, and small tokens
produce many tiny SSE writes. v3's ``stream_response(...,
drain_batch_size=B)`` waits ONCE for the first token, then drains up to
B-1 already-queued tokens with ``get_nowait()`` in the same wakeup, and
coalesces the ``data:`` events produced in that wakeup into ONE SSE
event. Cost becomes ceil(T/B) consumer wakeups and one SSE write per
wakeup instead of one per chunk, with identical delivered text, order,
heartbeats, aborts and backpressure.

The difference is measurable in operation counts, not wall time:
``BatchedStreamMetrics`` (a v2 ``StreamMetrics`` with two extra counters)
reports ``consumer_wakeups`` and ``sse_events_emitted``; the tests assert
the exact wakeup and event counts for a fixed token stream at
drain_batch_size 1 vs 8 against v2's per-token behavior.

The v2 module is loaded once as a shared ``sys.modules`` instance so the
public v2 types (``LLMProvider``, ``ChunkingPolicy``, ``StreamMetrics``,
``Tokenizer``) are the same objects here and in tests. Standard library
only. Python 3.8 compatible. v1 and v2 are untouched.
"""

import asyncio
import importlib.util
import os
import sys
from typing import Any, AsyncGenerator, Callable, Dict, List, Optional

_SHARED_NAME = "token_streaming_server_v2_shared"


def _load_v2():
    if _SHARED_NAME in sys.modules:
        return sys.modules[_SHARED_NAME]
    path = os.path.abspath(os.path.join(
        os.path.dirname(__file__), "..", "v2-extended", "streaming_server_v2.py"))
    spec = importlib.util.spec_from_file_location(_SHARED_NAME, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[_SHARED_NAME] = module
    spec.loader.exec_module(module)
    return module


_v2 = _load_v2()

# Re-export the shared v2 public types so callers and tests use one identity.
LLMProvider = _v2.LLMProvider
Clock = _v2.Clock
Tokenizer = _v2.Tokenizer
ChunkingPolicy = _v2.ChunkingPolicy
StreamMetrics = _v2.StreamMetrics
HEARTBEAT_TIMEOUT = _v2.HEARTBEAT_TIMEOUT

_PING_EVENT = _v2._PING_EVENT
_DONE_EVENT = _v2._DONE_EVENT
_DATA_PREFIX = "data: "


def _rec_extra(pipe, event: str) -> None:
    """Records a v3-only counter when the metrics object supports it."""
    if isinstance(pipe.metrics, BatchedStreamMetrics):
        pipe.metrics.record(event)


class BatchedStreamMetrics(_v2.StreamMetrics):
    """v2 counters plus ``consumer_wakeups`` and ``sse_events_emitted``."""

    EVENTS = _v2.StreamMetrics.EVENTS + ("consumer_wakeups", "sse_events_emitted")


def _coalesce_data_events(events: List[str]) -> List[str]:
    """
    Joins consecutive ``data:`` events into one SSE event carrying the
    concatenated payload (one network write for the batch). Non-data
    events (ping, error, [DONE]) pass through untouched.
    """
    if len(events) <= 1:
        return events
    payloads: List[str] = []
    passthrough: List[str] = []
    for event in events:
        if event.startswith(_DATA_PREFIX) and event.endswith("\n\n"):
            payloads.append(event[len(_DATA_PREFIX):-2])
        else:
            passthrough.append(event)
    if not payloads:
        return events
    joined = _DATA_PREFIX + "".join(payloads) + "\n\n"
    # Data events always precede control events within one token's output.
    return [joined] + passthrough


async def stream_response(provider: LLMProvider, prompt: str, tenant_id: str,
                          max_tokens: Optional[int] = None,
                          heartbeat_timeout: float = HEARTBEAT_TIMEOUT,
                          chunking_policy: Optional[ChunkingPolicy] = None,
                          metrics: Optional[BatchedStreamMetrics] = None,
                          metrics_hook: Optional[Callable[[str, str], None]] = None,
                          max_buffered_tokens: int = 32,
                          drain_batch_size: int = 8,
                          coalesce_events: bool = True) -> AsyncGenerator[str, None]:
    """
    The Asynchronous Pipeline, v3: v2's bounded pipeline plus batched
    draining and SSE coalescing.

    After ONE awaited ``queue.get()`` per wakeup, up to
    ``drain_batch_size - 1`` already-queued tokens are drained with
    ``get_nowait()`` and processed in the same wakeup; the ``data:``
    events they produce are coalesced into a single SSE event when
    ``coalesce_events`` is set. ``drain_batch_size=1`` reproduces v2's
    per-token behavior exactly. Heartbeat, budget-abort, pause/resume,
    cancellation and error semantics are v2's, unchanged.

    Time Complexity: O(N) over N tokens; consumer wakeups drop from N to
    ceil(N / drain_batch_size). Space Complexity: O(M + B), same as v2.

    Raises (on first iteration):
        ValueError: On empty prompt/tenant, or non-positive limits.
    """
    _v2._validate_inputs(prompt, tenant_id, max_tokens, heartbeat_timeout,
                         max_buffered_tokens)
    if not isinstance(drain_batch_size, int) or isinstance(drain_batch_size, bool) \
            or drain_batch_size < 1:
        raise ValueError("drain_batch_size must be a positive integer")

    pipe = _v2._Pipeline(
        provider=provider,
        max_tokens=max_tokens,
        policy=chunking_policy if chunking_policy is not None else ChunkingPolicy(),
        metrics=metrics if metrics is not None else BatchedStreamMetrics(),
        metrics_hook=metrics_hook,
        tenant_id=tenant_id,
    )

    queue: "asyncio.Queue[Any]" = asyncio.Queue(maxsize=max_buffered_tokens)
    sentinel = object()
    producer_error: List[BaseException] = []

    async def produce() -> None:
        paused = False
        try:
            async for token in provider.async_generate(prompt, tenant_id):
                if queue.full() and hasattr(provider, "pause") and not paused:
                    provider.pause()
                    pipe.record("pauses")
                    paused = True
                await queue.put(token)
                if paused and not queue.full():
                    provider.resume()
                    pipe.record("resumes")
                    paused = False
        except asyncio.CancelledError:
            raise
        except Exception as exc:
            producer_error.append(exc)
        finally:
            if paused:
                try:
                    provider.resume()
                    pipe.record("resumes")
                except Exception:
                    pass
            await queue.put(sentinel)

    producer_task = asyncio.ensure_future(produce())
    try:
        while True:
            try:
                item = await asyncio.wait_for(queue.get(), timeout=heartbeat_timeout)
            except asyncio.TimeoutError:
                pipe.record("heartbeats_sent")
                _rec_extra(pipe, "sse_events_emitted")
                yield _PING_EVENT
                continue

            if item is sentinel:
                break

            # ONE wakeup, up to drain_batch_size tokens.
            _rec_extra(pipe, "consumer_wakeups")
            batch: List[Any] = [item]
            sentinel_seen = False
            while len(batch) < drain_batch_size:
                try:
                    nxt = queue.get_nowait()
                except asyncio.QueueEmpty:
                    break
                if nxt is sentinel:
                    sentinel_seen = True
                    break
                batch.append(nxt)

            stop = False
            wake_events: List[str] = []
            for token in batch:
                events, stop = pipe.process_token(token)
                wake_events.extend(events)
                if stop:
                    break
            if coalesce_events:
                wake_events = _coalesce_data_events(wake_events)
            for event in wake_events:
                _rec_extra(pipe, "sse_events_emitted")
                yield event
            if stop or sentinel_seen:
                break

        if producer_error:
            yield pipe.error_event(producer_error[0])
        else:
            for event in pipe.flush_remainder():
                _rec_extra(pipe, "sse_events_emitted")
                yield event

    except asyncio.CancelledError:
        provider.abort()
        pipe.record("aborts")
        producer_task.cancel()
        try:
            await producer_task
        except asyncio.CancelledError:
            pass
        raise
    finally:
        if not producer_task.done():
            producer_task.cancel()
            try:
                await producer_task
            except (asyncio.CancelledError, Exception):
                pass
        pipe.clear()

    yield _DONE_EVENT
