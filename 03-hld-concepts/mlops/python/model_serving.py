"""Runnable demo for model-inference-serving.md.

Covers the doc's three ideas with exact counts, never wall time:
KV cache memory math (the LLaMA 2 70B worked example), static vs
continuous batching slot utilization, and PagedAttention-style block
allocation versus contiguous pre-allocation.
"""

import math
from typing import List, Tuple

KV_FACTOR_KEY_AND_VALUE = 2
LLAMA_70B_LAYERS = 80
LLAMA_70B_HEADS = 64
LLAMA_70B_HEAD_DIM = 128
FP16_BYTES = 2
DEFAULT_BLOCK_SIZE = 16


def kv_cache_bytes_per_token(layers: int, heads: int, head_dim: int, precision_bytes: int = FP16_BYTES) -> int:
    """2 x Layers x Heads x Head Dimension x Precision, per the doc."""
    return KV_FACTOR_KEY_AND_VALUE * layers * heads * head_dim * precision_bytes


def simulate_static_batching(output_lengths: List[int], batch_size: int) -> Tuple[int, int]:
    """Fixed batches; each batch waits for its longest request.

    Returns (busy_slot_iterations, idle_slot_iterations): a slot is busy
    while its request still has tokens to generate, idle while it waits.
    """
    busy = idle = 0
    for start in range(0, len(output_lengths), batch_size):
        batch = output_lengths[start:start + batch_size]
        longest = max(batch)
        for length in batch:
            busy += length
            idle += longest - length
    return busy, idle


def simulate_continuous_batching(output_lengths: List[int], batch_size: int) -> Tuple[int, int]:
    """Iteration-level scheduling (ORCA): completed requests are evicted
    and waiting ones injected at every token-generation step."""
    queue = list(output_lengths)
    active: List[int] = []
    busy = idle = 0
    while active or queue:
        while len(active) < batch_size and queue:
            active.append(queue.pop(0))
        generated = len(active)
        active = [remaining - 1 for remaining in active]
        active = [remaining for remaining in active if remaining > 0]
        busy += generated
        idle += batch_size - generated
    return busy, idle


def paged_blocks_needed(tokens: int, block_size: int = DEFAULT_BLOCK_SIZE) -> int:
    """Blocks allocated on demand; internal waste is under one block."""
    if tokens < 0 or block_size < 1:
        raise ValueError("tokens >= 0 and block_size >= 1 required")
    return math.ceil(tokens / block_size) if tokens else 0


def contiguous_slots_reserved(max_sequence_length: int) -> int:
    """Classic pre-allocation reserves the maximum for every request."""
    return max_sequence_length


def main() -> None:
    per_token = kv_cache_bytes_per_token(LLAMA_70B_LAYERS, LLAMA_70B_HEADS, LLAMA_70B_HEAD_DIM)
    print("KV cache bytes per token (LLaMA 2 70B, fp16):", per_token)
    requests = [4, 1, 1, 1]
    print("static  (busy, idle):", simulate_static_batching(requests, 2))
    print("continuous (busy, idle):", simulate_continuous_batching(requests, 2))
    tokens, max_seq = 33, 2048
    blocks = paged_blocks_needed(tokens)
    print("paged blocks for 33 tokens:", blocks,
          "slots used:", blocks * DEFAULT_BLOCK_SIZE,
          "vs contiguous reserved:", contiguous_slots_reserved(max_seq))


if __name__ == "__main__":
    main()
