"""
LLM Inference Serving Platform - v3-optimized: queue-depth autoscaling.

The smallest in-memory version of the platform in DESIGN.md:

    tenant request -> API gateway (token-bucket quota)
                   -> model/prefix-aware router (canary weights)
                   -> continuous-batching scheduler
                   -> GPU workers with paged KV blocks

Covered design components: continuous (iteration-level) batching with
slot injection and EOS eviction (2.1), paged KV allocation with prefix
sharing (2.2), per-tenant token-bucket rate limiting (2.4), worker
failure detection with retry on a healthy worker (2.5), and weighted
canary routing (2.6). Autoscaling/cold starts (2.3) are documented but
not simulated in v1; v3 simulates queue-depth scale-out (not cold starts).

The model itself sits behind a small interface, and the bundled engine
is a deterministic fake: no network, no provider SDK, no GPU, standard
library only, Python 3.8-safe. The fake makes no quality claims; it
exists so routing, batching, paging, quotas, retries and streaming are
executable and testable offline. Nothing here serves a real model.

v3 adds ONE capability over v1: a QueueDepthAutoscaler (DESIGN 2.3: "the
autoscaler monitors the depth of the Global Queue"). Each evaluate() call
compares queued-plus-running requests per live worker with
scale_out_depth; above it, and below max_workers, it builds one worker
with the factory and adds it to the router with weight 1. It adds at most
one worker per call. Known limits: scale-in is not implemented, there is
no cooldown, and new workers only receive requests that are routed after
they are added (queued requests are not moved). Priorities are v2 and are
not part of this version.
"""

import hashlib
from abc import ABC, abstractmethod
from dataclasses import dataclass, field
from typing import Callable, Dict, List, Optional, Tuple

KV_BLOCK_SIZE = 16  # tokens per paged KV block (DESIGN 2.2)


class PlatformError(Exception):
    """Base error surfaced by the platform."""


class QuotaExceeded(PlatformError):
    """The tenant's token bucket is empty; the request is rejected."""


class WorkerError(PlatformError):
    """A worker crashed mid-request; the request must be retried."""


@dataclass
class InferenceRequest:
    """One generation request."""
    id: str
    tenant_id: str
    prompt: str
    model: str = "fake-7b"
    max_tokens: int = 16


@dataclass
class InferenceResult:
    """The completed generation."""
    request_id: str
    text: str
    tokens: List[str]
    retries: int = 0


# --- Model interface (fake is deterministic, offline) ------------------------


class ModelEngine(ABC):
    """GPU worker model interface: prefill, then decode token by token."""

    @abstractmethod
    def prefill(self, request: InferenceRequest) -> object:
        """Starts a sequence; returns an opaque decode handle."""

    @abstractmethod
    def decode_step(self, handle: object) -> Optional[str]:
        """Returns the next token, or None for EOS."""


class FakeModelEngine(ModelEngine):
    """
    Fake engine: the response is a deterministic function of the prompt
    (a short canned sentence), emitted one word per decode step.
    """

    def prefill(self, request: InferenceRequest) -> object:
        digest = hashlib.sha256(request.prompt.encode("utf-8")).hexdigest()
        words = ("fake response %s for prompt" % digest[:8]).split(" ")
        return {"words": words[:request.max_tokens], "pos": 0}

    def decode_step(self, handle: object) -> Optional[str]:
        state = handle  # type: ignore[assignment]
        if state["pos"] >= len(state["words"]):
            return None
        token = state["words"][state["pos"]]
        state["pos"] += 1
        return token


# --- Paged KV cache (DESIGN 2.2) ---------------------------------------------


class KVBlockPool:
    """
    Fixed-size paged KV blocks with prefix sharing: sequences whose
    prompts share a 16-token prefix share the prefix blocks.
    """

    def __init__(self, total_blocks: int = 64):
        if total_blocks <= 0:
            raise ValueError("total_blocks must be positive")
        self._total = total_blocks
        self._free = total_blocks
        self._prefix_blocks: Dict[str, int] = {}  # prefix hash -> refs
        self.allocated_blocks = 0

    def _prefix_key(self, request: InferenceRequest) -> str:
        words = request.prompt.split(" ")[:KV_BLOCK_SIZE]
        return request.model + ":" + " ".join(words)

    def acquire(self, request: InferenceRequest) -> Tuple[int, bool]:
        """
        Allocates the blocks one sequence needs; returns (blocks, shared)
        where shared is True when the prefix block already existed.
        """
        key = self._prefix_key(request)
        if key in self._prefix_blocks:
            self._prefix_blocks[key] += 1
            return 0, True
        blocks_needed = 1 + (len(request.prompt.split()) + request.max_tokens) // KV_BLOCK_SIZE
        if blocks_needed > self._free:
            raise PlatformError("out of KV blocks")
        self._free -= blocks_needed
        self._prefix_blocks[key] = 1
        self.allocated_blocks += blocks_needed
        return blocks_needed, False

    def release(self, request: InferenceRequest) -> None:
        key = self._prefix_key(request)
        refs = self._prefix_blocks.get(key)
        if refs is None:
            return
        if refs > 1:
            self._prefix_blocks[key] = refs - 1
            return
        del self._prefix_blocks[key]
        blocks = 1 + (len(request.prompt.split()) + request.max_tokens) // KV_BLOCK_SIZE
        self._free = min(self._total, self._free + blocks)


# --- Token bucket quota (DESIGN 2.4) -----------------------------------------


class TokenBucket:
    """Per-tenant token bucket: capacity tokens, refilled per window."""

    def __init__(self, capacity: int, refill_per_window: int):
        if capacity <= 0 or refill_per_window <= 0:
            raise ValueError("capacity and refill must be positive")
        self.capacity = capacity
        self.refill_per_window = refill_per_window
        self._tokens = capacity

    def allow(self) -> bool:
        if self._tokens <= 0:
            return False
        self._tokens -= 1
        return True

    def refill_window(self) -> None:
        self._tokens = min(self.capacity, self._tokens + self.refill_per_window)


# --- Worker + continuous-batching scheduler (DESIGN 2.1, 2.5) -----------------


class Worker:
    """One GPU worker: a model engine plus its paged KV pool."""

    def __init__(self, name: str, engine: ModelEngine,
                 kv_pool: Optional[KVBlockPool] = None):
        self.name = name
        self.engine = engine
        self.kv_pool = kv_pool if kv_pool is not None else KVBlockPool()
        self.alive = True


@dataclass
class _Running:
    request: InferenceRequest
    handle: object
    tokens: List[str] = field(default_factory=list)
    retries: int = 0


class ContinuousBatchingScheduler:
    """
    Iteration-level scheduler: each step decodes one token per running
    sequence, evicts sequences at EOS, and injects queued requests into
    freed slots immediately (DESIGN 2.1).
    """

    def __init__(self, max_batch_size: int = 4):
        if max_batch_size <= 0:
            raise ValueError("max_batch_size must be positive")
        self.max_batch_size = max_batch_size
        self._waiting: List[Tuple[Worker, InferenceRequest, int]] = []
        self._running: Dict[Worker, List[_Running]] = {}
        self.completed: List[Tuple[Worker, _Running]] = []
        # Sequences whose worker crashed this iteration, awaiting retry.
        self.failed: List[Tuple[Worker, _Running]] = []

    def submit(self, worker: Worker, request: InferenceRequest, retries: int = 0) -> None:
        self._waiting.append((worker, request, retries))

    def _inject(self) -> None:
        still_waiting = []
        for worker, request, retries in self._waiting:
            if not worker.alive:
                # The worker died while this request was queued: fail it over
                # instead of running it on a dead worker (which never drained).
                self.failed.append((worker, _Running(
                    request=request, handle=None, retries=retries)))
                continue
            running = self._running.setdefault(worker, [])
            if len(running) < self.max_batch_size:
                try:
                    handle = worker.engine.prefill(request)
                except WorkerError:
                    self._kill_worker(worker)
                    # Re-route through the platform's retry path instead of
                    # retrying the prefill on this dead worker forever.
                    self.failed.append((worker, _Running(
                        request=request, handle=None, retries=retries)))
                    continue
                running.append(_Running(request=request, handle=handle,
                                        retries=retries))
            else:
                still_waiting.append((worker, request, retries))
        self._waiting = still_waiting

    def _kill_worker(self, worker: Worker) -> None:
        """Marks a crashed worker dead and fails its running sequences."""
        worker.alive = False
        for seq in self._running.pop(worker, []):
            self.failed.append((worker, seq))

    def step(self) -> bool:
        """
        Runs one iteration: inject waiting requests into open slots,
        decode one token per running sequence, evict at EOS. Returns
        True while work remains.
        """
        self._inject()
        for worker in list(self._running.keys()):
            running = self._running[worker]
            still_running = []
            finished = []
            for seq in running:
                try:
                    token = worker.engine.decode_step(seq.handle)
                except WorkerError:
                    # Sequences already completed this step are done: only the
                    # unfinished ones fail over, or they would complete twice.
                    self._running[worker] = [
                        s for s in running
                        if all(s is not done for done in finished)]
                    self._kill_worker(worker)
                    still_running = []
                    break
                if token is None:
                    worker.kv_pool.release(seq.request)
                    self.completed.append((worker, seq))
                    finished.append(seq)
                else:
                    seq.tokens.append(token)
                    still_running.append(seq)
            if worker.alive:
                self._running[worker] = still_running
        return bool(self._waiting) or any(self._running.values())

    def pending_count(self) -> int:
        return len(self._waiting) + sum(len(r) for r in self._running.values())


# --- Router (DESIGN 1.2, 2.6) --------------------------------------------------


class Router:
    """
    Model/prefix-aware routing with weighted canary splits: requests
    whose prompt prefix matches a live worker's cached prefix go there;
    otherwise a deterministic hash of (request id) picks the worker
    according to the configured weights (e.g. 99/1 canary).
    """

    def __init__(self) -> None:
        self._routes: List[Tuple[Worker, int]] = []  # (worker, weight)

    def add_route(self, worker: Worker, weight: int) -> None:
        if weight <= 0:
            raise ValueError("weight must be positive")
        self._routes.append((worker, weight))

    def route(self, request: InferenceRequest) -> Worker:
        live = [(worker, weight) for worker, weight in self._routes if worker.alive]
        if not live:
            raise PlatformError("no live workers")
        # Prefix-aware: prefer a worker already holding this prefix.
        for worker, _ in live:
            if request and worker.kv_pool._prefix_key(request) in worker.kv_pool._prefix_blocks:
                return worker
        total = sum(weight for _, weight in live)
        slot = int(hashlib.sha256(request.id.encode("utf-8")).hexdigest(), 16) % total
        for worker, weight in live:
            if slot < weight:
                return worker
            slot -= weight
        return live[-1][0]


# --- Platform facade ------------------------------------------------------------


class ServingPlatform:
    """
    API gateway + router + scheduler + workers. Enforces tenant quotas,
    routes, batches, streams, and retries a request on a healthy worker
    when its worker crashes (DESIGN 2.5).
    """

    def __init__(self, scheduler: Optional[ContinuousBatchingScheduler] = None,
                 router: Optional[Router] = None,
                 quota_capacity: int = 100, quota_refill: int = 100,
                 max_retries: int = 1):
        self.scheduler = scheduler if scheduler is not None else ContinuousBatchingScheduler()
        self.router = router if router is not None else Router()
        self._buckets: Dict[str, TokenBucket] = {}
        self._quota_capacity = quota_capacity
        self._quota_refill = quota_refill
        self._max_retries = max_retries

    def _bucket(self, tenant_id: str) -> TokenBucket:
        bucket = self._buckets.get(tenant_id)
        if bucket is None:
            bucket = TokenBucket(self._quota_capacity, self._quota_refill)
            self._buckets[tenant_id] = bucket
        return bucket

    def submit(self, request: InferenceRequest) -> Tuple[Worker, InferenceRequest]:
        """Quota check, then route and enqueue. Raises QuotaExceeded."""
        if not request.prompt or not request.tenant_id:
            raise ValueError("prompt and tenant_id are required")
        if request.max_tokens <= 0:
            raise ValueError("max_tokens must be positive")
        if not self._bucket(request.tenant_id).allow():
            raise QuotaExceeded("tenant %s quota exceeded" % request.tenant_id)
        worker = self.router.route(request)
        worker.kv_pool.acquire(request)
        self.scheduler.submit(worker, request)
        return worker, request

    def run(self) -> List[Tuple[Worker, _Running]]:
        """
        Pumps iterations until every queued request completes. When a
        worker crashes, its in-flight requests are retried on a healthy
        worker up to ``max_retries`` times (DESIGN 2.5: prefill re-runs
        because the local KV cache is lost).
        """
        while self.scheduler.step() or self.scheduler.failed:
            for dead, seq in self.scheduler.failed:
                if seq.retries >= self._max_retries:
                    raise WorkerError(
                        "request %s failed after %d retries"
                        % (seq.request.id, seq.retries))
                seq.retries += 1
                worker = self.router.route(seq.request)  # dead worker excluded
                worker.kv_pool.acquire(seq.request)
                self.scheduler.submit(worker, seq.request, retries=seq.retries)
            self.scheduler.failed = []
        return list(self.scheduler.completed)


# --- Queue-depth autoscaler (DESIGN 2.3) -----------------------------------------


class QueueDepthAutoscaler:
    """Scales out one worker at a time when requests per live worker run high."""

    def __init__(self, worker_factory: Callable[[str], Worker],
                 scale_out_depth: int = 4, max_workers: int = 4):
        if scale_out_depth <= 0:
            raise ValueError("scale_out_depth must be positive")
        if max_workers <= 0:
            raise ValueError("max_workers must be positive")
        self._factory = worker_factory
        self.scale_out_depth = scale_out_depth
        self.max_workers = max_workers
        self.scale_outs = 0

    def evaluate(self, platform: ServingPlatform) -> Optional[Worker]:
        """Adds and returns a worker when scaling out, else None."""
        live = [worker for worker, _ in platform.router._routes if worker.alive]
        if len(live) >= self.max_workers:
            return None
        depth = platform.scheduler.pending_count()
        if depth <= self.scale_out_depth * len(live):
            return None
        self.scale_outs += 1
        worker = self._factory("auto-%d" % self.scale_outs)
        platform.router.add_route(worker, 1)
        return worker
