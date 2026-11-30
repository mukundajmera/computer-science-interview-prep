"""v2-extended: the full serving loop from DESIGN.md on top of v1.

v1 supplies the paged KV block manager and a recompute-only batcher.
v2 adds the design's serving components around them: the tokenizing
gateway, the prefill/decode scheduler with FCFS or shortest-job-first
admission, the tensor-parallel worker pool fake (counting forward
passes, tokens, and AllReduce operations), the streaming SSE handler
with TTFT, and CPU swap-out/swap-in preemption alongside v1's recompute
policy.

Everything is a deterministic CPU reference. No GPU, no network, no
wall-clock behaviour; latencies are counted in scheduler iterations.
"""

import importlib.util
import math
import os
import sys
from abc import ABC, abstractmethod
from typing import Dict, List, Optional


def _load(name, relpath):
    # One shared sys.modules instance per v1 module: v1's
    # continuous_batcher does a plain `from block_manager import ...`,
    # so block_manager must be registered under that exact name first.
    if name in sys.modules:
        return sys.modules[name]
    path = os.path.abspath(os.path.join(
        os.path.dirname(__file__), "..", "v1-basic", relpath))
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)
    return module


block_manager = _load("block_manager", "block_manager.py")
continuous_batcher = _load("continuous_batcher", "continuous_batcher.py")

# Constants from DESIGN.md (verbatim values).
BLOCK_TOKENS = 16          # "divides VRAM into blocks (e.g., 16 tokens)"
TENSOR_PARALLEL_SIZE = 8   # "weights are sharded across multiple GPUs (8x)"
ADMISSION_FCFS = "fcfs"
ADMISSION_SJF = "shortest-job-first"  # named policy in section 2.2
PREEMPT_SWAP = "swap"       # "swapping their KV cache to CPU RAM"
PREEMPT_RECOMPUTE = "recompute"  # v1's policy


class Tokenizer(ABC):
    """DESIGN.md 2.1: tokenize on the CPU before scheduling."""

    @abstractmethod
    def tokenize(self, text):
        # type: (str) -> List[str]
        """Return the prompt's tokens."""


class WordTokenizer(Tokenizer):
    """Deterministic whitespace tokenizer."""

    def tokenize(self, text):
        return text.split()


class EngineRequest(object):
    def __init__(self, request_id, prompt_text, prompt_tokens,
                 max_output_tokens):
        self.request_id = request_id
        self.prompt_text = prompt_text
        self.prompt_tokens = list(prompt_tokens)
        self.max_output_tokens = max_output_tokens
        self.generated_tokens = []      # token strings, in order
        self.logical_blocks = []        # physical block ids
        self.prefilled = False
        self.completed = False
        self.admitted_iteration = None
        self.first_token_iteration = None


class Gateway(object):
    """Entry point: tokenize, then enqueue (DESIGN.md 2.1)."""

    def __init__(self, tokenizer):
        self.tokenizer = tokenizer
        self._next_id = 0

    def submit(self, prompt_text, max_output_tokens):
        self._next_id += 1
        tokens = self.tokenizer.tokenize(prompt_text)
        if not prompt_text:
            raise ValueError("prompt must not be empty")
        if max_output_tokens < 1:
            raise ValueError("max_output_tokens must be >= 1")
        return EngineRequest("cmpl-%d" % self._next_id, prompt_text,
                             tokens, max_output_tokens)


class WorkerPool(object):
    """Fake tensor-parallel GPU group (DESIGN.md 2.3).

    Counts the work instead of performing it: one forward pass per
    scheduler-issued execution, one AllReduce per pass (row-parallel
    aggregation), and every processed token.
    """

    def __init__(self, tensor_parallel_size=TENSOR_PARALLEL_SIZE):
        self.tensor_parallel_size = tensor_parallel_size
        self.forward_passes = 0
        self.tokens_processed = 0
        self.allreduces = 0
        self._token_counter = 0

    def forward_pass(self, num_tokens):
        if num_tokens < 1:
            raise ValueError("a pass processes at least one token")
        self.forward_passes += 1
        self.tokens_processed += num_tokens
        self.allreduces += 1  # row-parallel aggregation per pass
        produced = []
        for _ in range(num_tokens):
            self._token_counter += 1
            produced.append("tok%d" % self._token_counter)
        return produced


class StreamingHandler(object):
    """SSE handler (DESIGN.md 2.4): one chunk per generated token."""

    def __init__(self):
        self.events = []  # {"id": ..., "choices": [{"text": ...}]}

    def push(self, request_id, text):
        self.events.append({"id": request_id, "choices": [{"text": text}]})


class SwapPool(object):
    """CPU RAM stand-in holding swapped-out request state."""

    def __init__(self):
        self._saved = {}  # request_id -> list of generated token strings
        self.saves = 0
        self.restores = 0

    def save(self, request):
        self._saved[request.request_id] = list(request.generated_tokens)
        self.saves += 1

    def restore(self, request):
        tokens = self._saved.pop(request.request_id, None)
        if tokens is None:
            raise KeyError("no swapped state for %s" % request.request_id)
        self.restores += 1
        return tokens


class SchedulerV2(object):
    """Continuous batching with prefill/decode phases (DESIGN.md 2.2)."""

    def __init__(self, block_mgr, worker_pool, streamer,
                 admission_policy=ADMISSION_FCFS,
                 preemption_policy=PREEMPT_SWAP):
        self.block_manager = block_mgr
        self.worker_pool = worker_pool
        self.streamer = streamer
        self.admission_policy = admission_policy
        self.preemption_policy = preemption_policy
        self.swap_pool = SwapPool()
        self.waiting = []   # type: List[EngineRequest]
        self.running = []   # type: List[EngineRequest]
        self.iteration = 0
        self.prefill_passes = 0
        self.prefill_tokens = 0
        self.decode_passes = 0
        self.preemptions = 0
        self._needs_prefill = set()  # request ids admitted but not prefilled

    def add_request(self, request):
        self.waiting.append(request)

    def _ordered_waiting(self):
        if self.admission_policy == ADMISSION_SJF:
            return sorted(self.waiting, key=lambda r: len(r.prompt_tokens))
        return list(self.waiting)

    def _blocks_needed(self, request):
        total = len(request.prompt_tokens) + len(request.generated_tokens) + 1
        return int(math.ceil(total / float(self.block_manager.block_size)))

    def _admit(self):
        for request in self._ordered_waiting():
            needed = self._blocks_needed(request)
            if not self.block_manager.can_allocate(needed):
                break  # head-of-line blocking, as in v1's policy
            for _ in range(needed):
                request.logical_blocks.append(self.block_manager.allocate())
            self.waiting.remove(request)
            self.running.append(request)
            request.admitted_iteration = self.iteration
            swapped = self.swap_pool._saved.pop(request.request_id, None)
            if swapped is not None:
                # Swap-in: restore progress, no recomputation.
                self.swap_pool.restores += 1
                request.generated_tokens = swapped
                request.prefilled = True
            else:
                self._needs_prefill.add(request.request_id)

    def _preempt(self, request):
        self.preemptions += 1
        self.running.remove(request)
        for block_id in request.logical_blocks:
            self.block_manager.free(block_id)
        request.logical_blocks = []
        if self.preemption_policy == PREEMPT_SWAP:
            self.swap_pool.save(request)
        else:  # recompute: all progress is discarded (v1's policy)
            request.generated_tokens = []
            request.prefilled = False
        request.first_token_iteration = None
        self.waiting.insert(0, request)

    def _run_one_iteration(self, request):
        if request.request_id in self._needs_prefill:
            # Pre-fill: the whole prompt in one pass, plus the first token.
            self._needs_prefill.discard(request.request_id)
            self.prefill_passes += 1
            self.prefill_tokens += len(request.prompt_tokens)
            produced = self.worker_pool.forward_pass(
                len(request.prompt_tokens))
            request.prefilled = True
            first = produced[-1]
        else:
            produced = self.worker_pool.forward_pass(1)
            self.decode_passes += 1
            first = produced[0]
        request.generated_tokens.append(first)
        if request.first_token_iteration is None:
            request.first_token_iteration = self.iteration
        self.streamer.push(request.request_id, first)
        if len(request.generated_tokens) >= request.max_output_tokens:
            request.completed = True

    def step(self):
        self.iteration += 1
        self._admit()
        for request in list(self.running):
            if request.completed:
                continue
            if self._blocks_needed(request) > len(request.logical_blocks):
                if self.block_manager.can_allocate(1):
                    request.logical_blocks.append(
                        self.block_manager.allocate())
                else:
                    self._preempt(request)
                    continue
            self._run_one_iteration(request)
        self._cleanup()

    def _cleanup(self):
        for request in list(self.running):
            if request.completed:
                for block_id in request.logical_blocks:
                    self.block_manager.free(block_id)
                request.logical_blocks = []
                self.running.remove(request)

    def time_to_first_token_iterations(self, request):
        # TTFT in scheduler iterations (admission -> first streamed token).
        if request.first_token_iteration is None:
            return None
        return request.first_token_iteration - request.admitted_iteration + 1


class ServingEngine(object):
    """Facade: gateway -> scheduler -> worker pool -> SSE stream."""

    def __init__(self, num_blocks, block_size=BLOCK_TOKENS,
                 admission_policy=ADMISSION_FCFS,
                 preemption_policy=PREEMPT_SWAP):
        self.block_manager = block_manager.BlockManager(
            num_blocks, block_size)
        self.worker_pool = WorkerPool()
        self.streamer = StreamingHandler()
        self.gateway = Gateway(WordTokenizer())
        self.scheduler = SchedulerV2(
            self.block_manager, self.worker_pool, self.streamer,
            admission_policy, preemption_policy)

    def submit(self, prompt_text, max_output_tokens):
        request = self.gateway.submit(prompt_text, max_output_tokens)
        self.scheduler.add_request(request)
        return request

    def run_until_done(self, max_iterations=10000):
        iterations = 0
        while (self.scheduler.waiting or self.scheduler.running) \
                and iterations < max_iterations:
            self.scheduler.step()
            iterations += 1
        return iterations
