"""v3-optimized: RadixTree prefix caching from DESIGN.md section 4.

The design's request lifecycle ends with: "KV cache blocks freed (or
retained in RadixTree for prefix caching)". v3 retains prompt blocks in
a radix tree keyed by token sequences; a later request whose prompt
shares a prefix reuses those blocks (PagedAttention reference counting,
via v1's acquire_shared) and pre-fills only the divergent suffix.

The measurable difference is exact operation counts: pre-fill tokens
processed by the worker pool and blocks newly allocated, counted
directly, never wall time.
"""

import importlib.util
import math
import os
import sys


def _load(name, relpath):
    if name in sys.modules:
        return sys.modules[name]
    path = os.path.abspath(os.path.join(os.path.dirname(__file__), relpath))
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)
    return module


block_manager = _load("block_manager", "../v1-basic/block_manager.py")
v2 = _load("serving_engine_v2", "../v2-extended/serving_engine_v2.py")


class RadixNode(object):
    __slots__ = ("children", "blocks")

    def __init__(self):
        self.children = {}   # token -> RadixNode
        self.blocks = None   # physical block ids covering the path here


class RadixPrefixCache(object):
    """Token radix tree holding retained prompt blocks."""

    def __init__(self):
        self.root = RadixNode()
        self.inserts = 0
        self.tokens_reused = 0
        self.blocks_reused = 0

    def insert(self, tokens, blocks, block_size):
        self.inserts += 1
        node = self.root
        for index, token in enumerate(tokens):
            node = node.children.setdefault(token, RadixNode())
            covering = (index + 1 + block_size - 1) // block_size
            node.blocks = list(blocks[:covering])

    def match(self, tokens, block_size):
        """Return (reusable_token_count, shared_block_ids).

        Reuse is block-granular (PagedAttention): only fully covered
        blocks can be shared.
        """
        node = self.root
        depth = 0
        last_blocks = []
        for token in tokens:
            if token not in node.children:
                break
            node = node.children[token]
            depth += 1
            if node.blocks is not None:
                last_blocks = node.blocks
        full_blocks = depth // block_size
        return full_blocks * block_size, list(last_blocks[:full_blocks])


class CachedSchedulerV2(v2.SchedulerV2):
    """v2 scheduler with RadixTree prompt-prefix reuse."""

    def __init__(self, *args, **kwargs):
        super(CachedSchedulerV2, self).__init__(*args, **kwargs)
        self.prefix_cache = RadixPrefixCache()
        self._reuse_plan = {}  # request_id -> (reused_tokens, shared_blocks)

    def _admit(self):
        for request in self._ordered_waiting():
            reused, shared = self.prefix_cache.match(
                request.prompt_tokens, self.block_manager.block_size)
            remaining = len(request.prompt_tokens) - reused
            needed = int(math.ceil(
                (remaining + len(request.generated_tokens) + 1)
                / float(self.block_manager.block_size)))
            if not self.block_manager.can_allocate(needed):
                break
            for block_id in shared:
                self.block_manager.acquire_shared(block_id)
            new_blocks = [self.block_manager.allocate()
                          for _ in range(needed)]
            request.logical_blocks = list(shared) + new_blocks
            self._reuse_plan[request.request_id] = (reused, shared)
            self.prefix_cache.tokens_reused += reused
            self.prefix_cache.blocks_reused += len(shared)
            self.waiting.remove(request)
            self.running.append(request)
            request.admitted_iteration = self.iteration
            swapped = self.swap_pool._saved.pop(request.request_id, None)
            if swapped is not None:
                self.swap_pool.restores += 1
                request.generated_tokens = swapped
                request.prefilled = True
            else:
                self._needs_prefill.add(request.request_id)

    def _run_one_iteration(self, request):
        if request.request_id in self._needs_prefill:
            reused, _ = self._reuse_plan.get(request.request_id, (0, []))
            prompt = request.prompt_tokens
            # Keep at least the final prompt token: its logits produce the
            # first generated token.
            suffix = prompt[reused:] if reused < len(prompt) else prompt[-1:]
            self._needs_prefill.discard(request.request_id)
            self.prefill_passes += 1
            self.prefill_tokens += len(suffix)
            produced = self.worker_pool.forward_pass(len(suffix))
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

    def _cleanup(self):
        for request in list(self.running):
            if request.completed:
                # Retain prompt blocks in the radix tree instead of
                # freeing them (DESIGN.md section 4).
                prompt_blocks = int(math.ceil(
                    len(request.prompt_tokens)
                    / float(self.block_manager.block_size)))
                retained = request.logical_blocks[:prompt_blocks]
                # The tree takes its own reference on blocks it does not
                # already hold (shared prefix blocks are already its).
                _, already_shared = self._reuse_plan.get(
                    request.request_id, (0, []))
                held = set(already_shared)
                for block_id in retained:
                    if block_id not in held:
                        self.block_manager.acquire_shared(block_id)
                self.prefix_cache.insert(request.prompt_tokens, retained,
                                         self.block_manager.block_size)
                for block_id in request.logical_blocks:
                    self.block_manager.free(block_id)
                request.logical_blocks = []
                self._reuse_plan.pop(request.request_id, None)
                self.running.remove(request)


class CachedServingEngine(v2.ServingEngine):
    """Serving engine whose scheduler has the RadixTree prefix cache."""

    def __init__(self, num_blocks, block_size=v2.BLOCK_TOKENS,
                 admission_policy=v2.ADMISSION_FCFS,
                 preemption_policy=v2.PREEMPT_SWAP):
        self.block_manager = block_manager.BlockManager(
            num_blocks, block_size)
        self.worker_pool = v2.WorkerPool()
        self.streamer = v2.StreamingHandler()
        self.gateway = v2.Gateway(v2.WordTokenizer())
        self.scheduler = CachedSchedulerV2(
            self.block_manager, self.worker_pool, self.streamer,
            admission_policy, preemption_policy)
