"""v3-optimized speculative decoding verifier: batched steps, bounded state.

The design's speedup model assumes the target model evaluates all K draft
tokens in parallel; v1/v2 still model each sequence's verify_step as its
own target evaluation. This track adds the two optimizations the design
points to:

- **Batching**: ``verify_batch`` runs one verify step for many sequences
  under ONE target evaluation - one batched forward pass. The
  per-sequence acceptance algorithm is v2's, unchanged (accept when
  rng <= min(1, pt/pd); resample-and-halt on rejection; fallback token on
  full acceptance), so a batch produces exactly the per-sequence results
  v2 would, with S times fewer target evaluations.
- **Bounded memory**: v2's per-sequence KV table grows without bound.
  v3 caps it (LRU eviction with an explicit ``close_sequence``), so a
  long-lived engine serving many conversations stays within a fixed
  memory budget.

`operation_counts` reports target evaluations, batched sequences and
evictions, so the difference is measurable in operation counts, not wall
time. v1 and v2 are untouched.
"""

import random
from collections import OrderedDict
from typing import Any, Dict, List, Optional, Tuple


class VerifyRequest:
    """One sequence's verify-step inputs inside a batch."""

    def __init__(self, sequence_id: str, draft_tokens: List[int],
                 p_draft: List[float], p_target: List[float],
                 resample_token_id: int, fallback_token_id: int):
        self.sequence_id = sequence_id
        self.draft_tokens = draft_tokens
        self.p_draft = p_draft
        self.p_target = p_target
        self.resample_token_id = resample_token_id
        self.fallback_token_id = fallback_token_id


class BatchedSpeculativeVerifier:
    """v2-compatible verifier with batched target evaluations and bounded state."""

    def __init__(self, k: int = 4, seed: Optional[int] = None, max_sequences: int = 1024):
        if not isinstance(k, int) or isinstance(k, bool) or k <= 0:
            raise ValueError("k must be a positive integer.")
        if max_sequences < 1:
            raise ValueError("max_sequences must be at least 1")
        self.k = k
        self.max_sequences = max_sequences
        self.accepted_tokens_count = 0
        self.target_evaluations = 0
        self._rng = random.Random(seed)
        self._sequences: "OrderedDict[str, int]" = OrderedDict({"default": 0})
        self._evictions = 0
        self._draft_tokens_offered = 0
        self._draft_tokens_accepted = 0
        self._batched_sequences = 0

    @staticmethod
    def calculate_acceptance_probability(p_target: float, p_draft: float) -> float:
        if p_draft == 0.0:
            return 1.0 if p_target > 0.0 else 0.0
        return min(1.0, p_target / p_draft)

    def _validate(self, request: VerifyRequest) -> None:
        n = len(request.draft_tokens)
        if n == 0:
            raise ValueError("draft_tokens cannot be empty")
        if len(request.p_draft) != n or len(request.p_target) != n:
            raise ValueError("probability lists must match draft_tokens length")

    def _touch_sequence(self, sequence_id: str) -> None:
        if sequence_id in self._sequences:
            self._sequences.move_to_end(sequence_id)
        else:
            self._sequences[sequence_id] = 0
            while len(self._sequences) > self.max_sequences:
                self._sequences.popitem(last=False)
                self._evictions += 1

    def _verify_one(self, request: VerifyRequest) -> Tuple[List[int], int]:
        """v2's per-sequence acceptance loop, unchanged."""
        self._validate(request)
        self._touch_sequence(request.sequence_id)
        accepted = []
        for i in range(len(request.draft_tokens)):
            acc_prob = self.calculate_acceptance_probability(request.p_target[i], request.p_draft[i])
            self._draft_tokens_offered += 1
            if self._rng.random() <= acc_prob:
                accepted.append(request.draft_tokens[i])
                self.accepted_tokens_count += 1
                self._draft_tokens_accepted += 1
            else:
                accepted.append(request.resample_token_id)
                self.accepted_tokens_count += 1
                new_length = self._sequences[request.sequence_id] + len(accepted)
                self._sequences[request.sequence_id] = new_length
                return accepted, new_length
        accepted.append(request.fallback_token_id)
        self.accepted_tokens_count += 1
        new_length = self._sequences[request.sequence_id] + len(accepted)
        self._sequences[request.sequence_id] = new_length
        return accepted, new_length

    def verify_step(self, draft_tokens: List[int], p_draft: List[float],
                    p_target: List[float], resample_token_id: int,
                    fallback_token_id: int, sequence_id: str = "default"
                    ) -> Tuple[List[int], int]:
        """Single-sequence step, v2-compatible (one target evaluation)."""
        self.target_evaluations += 1
        return self._verify_one(VerifyRequest(
            sequence_id, draft_tokens, p_draft, p_target,
            resample_token_id, fallback_token_id))

    def verify_batch(self, requests: List[VerifyRequest]) -> List[Tuple[List[int], int]]:
        """One batched forward pass: all sequences verified under ONE
        target evaluation, each with v2's acceptance semantics."""
        if not requests:
            raise ValueError("requests cannot be empty")
        self.target_evaluations += 1
        self._batched_sequences += len(requests)
        return [self._verify_one(request) for request in requests]

    def close_sequence(self, sequence_id: str) -> bool:
        return self._sequences.pop(sequence_id, None) is not None

    @property
    def kv_cache_length(self) -> int:
        return self._sequences.get("default", 0)

    def get_sequence_lengths(self) -> Dict[str, int]:
        return dict(self._sequences)

    def get_speedup_ratio(self) -> float:
        if self.target_evaluations == 0:
            return 0.0
        return self.accepted_tokens_count / self.target_evaluations

    def get_acceptance_rate(self) -> float:
        if self._draft_tokens_offered == 0:
            return 0.0
        return self._draft_tokens_accepted / self._draft_tokens_offered

    def operation_counts(self) -> Dict[str, Any]:
        return {
            "target_evaluations": self.target_evaluations,
            "batched_sequences": self._batched_sequences,
            "sequence_evictions": self._evictions,
            "tracked_sequences": len(self._sequences),
        }
