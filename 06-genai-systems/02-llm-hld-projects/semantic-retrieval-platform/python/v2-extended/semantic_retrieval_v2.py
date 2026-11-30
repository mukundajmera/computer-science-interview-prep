"""v2-extended track: hybrid retrieval on top of the untouched v1 pipeline.

Implements the DESIGN.md steps that v1 leaves out:

- Section 5.2 hybrid search: a real BM25 sparse index beside the dense
  vector search, fused with Reciprocal Rank Fusion
  (``RRF_Score = 1 / (k + rank_in_list)``, ``RRF_K = 60``).
- Section 5.1 single-stage ACL filtering: the ACL bitset is evaluated
  during retrieval for both the dense and the sparse leg, so an
  unauthorized chunk can never become a candidate (post-filtering is
  kept only in the tests, to demonstrate its catastrophic recall drop).
- Section 8.12 cache invalidation: the semantic cache is scoped by
  tenant and ACL groups and carries a strict ``CACHE_TTL_SECONDS = 300``
  TTL. v1's cache is unscoped, which leaks one tenant's results to
  another; v2 fixes that.
- Section 8.1 cost-based quotas: a token bucket per tenant deducts
  tokens proportional to the computational cost of the query
  (``top_k * RERANK_COST_MULTIPLIER`` when the cross-encoder is used).
- Section 8.9 request validation: ``top_k <= TOP_K_MAX`` and query
  length <= ``QUERY_MAX_CHARS``.
- Section 8.14: reranking is optional and disabled by default.
- Section 8.17: ``max_tokens_budget`` truncates the ranked list once
  the cumulative ``token_count`` metadata would exceed the budget.

Everything model- or network-shaped is a deterministic fake; time is an
injected logical clock, never wall time.
"""

import importlib.util
import math
import os
import sys
from abc import ABC, abstractmethod
from typing import Any, Callable, Dict, List, Optional, Sequence, Tuple

_V1_PATH = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    "v1-basic",
    "retrieval_platform.py",
)


def load_v1():
    """Load the untouched v1 pipeline once, as a shared module instance."""
    existing = sys.modules.get("retrieval_platform")
    if existing is not None:
        return existing
    spec = importlib.util.spec_from_file_location("retrieval_platform", _V1_PATH)
    module = importlib.util.module_from_spec(spec)
    sys.modules["retrieval_platform"] = module
    spec.loader.exec_module(module)
    return module


v1 = load_v1()

# Design constants (verbatim where the design gives numbers).
RRF_K = 60
CACHE_TTL_SECONDS = 300
CACHE_SIMILARITY_THRESHOLD = 0.98
TOP_K_DEFAULT = 20
TOP_K_MAX = 100
QUERY_MAX_CHARS = 4096
RERANK_COST_MULTIPLIER = 10
BM25_K1 = 1.5
BM25_B = 0.75


class RateLimitExceeded(Exception):
    """Raised when a tenant's cost-based token bucket cannot pay for a query."""


def _tokenize(text: str) -> List[str]:
    return text.lower().split()


class BM25Index:
    """Deterministic BM25 sparse index over ACL-filtered chunks."""

    def __init__(self, k1: float = BM25_K1, b: float = BM25_B):
        self.k1 = k1
        self.b = b
        self._docs: Dict[str, List[str]] = {}
        self._df: Dict[str, int] = {}
        self._avg_len = 0.0

    def add(self, chunk_id: str, text: str) -> None:
        terms = _tokenize(text)
        if chunk_id in self._docs:
            old = self._docs[chunk_id]
            for term in set(old):
                self._df[term] -= 1
        self._docs[chunk_id] = terms
        for term in set(terms):
            self._df[term] = self._df.get(term, 0) + 1
        total = sum(len(t) for t in self._docs.values())
        self._avg_len = total / len(self._docs) if self._docs else 0.0

    def search(self, query: str, allowed_ids: Sequence[str], top_k: int) -> List[Tuple[str, float]]:
        """Score only the ACL-authorized subset (single-stage filter)."""
        query_terms = _tokenize(query)
        n_docs = len(self._docs)
        scored: List[Tuple[str, float]] = []
        for chunk_id in allowed_ids:
            terms = self._docs.get(chunk_id)
            if terms is None:
                continue
            tf: Dict[str, int] = {}
            for term in terms:
                tf[term] = tf.get(term, 0) + 1
            score = 0.0
            for term in query_terms:
                if term not in tf:
                    continue
                df = self._df.get(term, 0)
                # Non-negative IDF so every match contributes positively.
                idf = math.log(1.0 + (n_docs - df + 0.5) / (df + 0.5))
                length_norm = 1.0 - self.b + self.b * (len(terms) / self._avg_len if self._avg_len else 1.0)
                score += idf * (tf[term] * (self.k1 + 1.0)) / (tf[term] + self.k1 * length_norm)
            scored.append((chunk_id, score))
        scored.sort(key=lambda item: (-item[1], item[0]))
        return scored[:top_k]


def reciprocal_rank_fusion(ranked_lists: Sequence[Sequence[str]], k: int = RRF_K) -> List[Tuple[str, float]]:
    """Combine ranked lists with RRF_Score = 1 / (k + rank_in_list).

    Matches the DESIGN.md section 5.2 worked example exactly. Ties break
    on chunk id so the output is deterministic.
    """
    scores: Dict[str, float] = {}
    for ranked in ranked_lists:
        for rank, chunk_id in enumerate(ranked, start=1):
            scores[chunk_id] = scores.get(chunk_id, 0.0) + 1.0 / (k + rank)
    return sorted(scores.items(), key=lambda item: (-item[1], item[0]))


class ScopedSemanticCache:
    """Semantic cache scoped by tenant and ACL groups with a strict TTL.

    v1's cache answers any tenant from any other tenant's entry; here an
    entry is visible only to the same (tenant_id, acl_groups) scope and
    only for CACHE_TTL_SECONDS of logical time.
    """

    def __init__(
        self,
        threshold: float = CACHE_SIMILARITY_THRESHOLD,
        ttl_seconds: int = CACHE_TTL_SECONDS,
        clock: Callable[[], float] = lambda: 0.0,
    ):
        self.threshold = threshold
        self.ttl_seconds = ttl_seconds
        self._clock = clock
        self._entries: List[Tuple[Tuple[str, Tuple[str, ...]], List[float], float, List[Any]]] = []
        self.hits = 0
        self.misses = 0

    @staticmethod
    def _scope(tenant_id: str, acl_groups: Sequence[str]) -> Tuple[str, Tuple[str, ...]]:
        return (tenant_id, tuple(sorted(acl_groups)))

    def get(self, tenant_id: str, acl_groups: Sequence[str], query_emb: List[float]) -> Optional[List[Any]]:
        scope = self._scope(tenant_id, acl_groups)
        now = self._clock()
        best_score = -1.0
        best_result = None
        for entry_scope, emb, stored_at, results in self._entries:
            if entry_scope != scope or now - stored_at > self.ttl_seconds:
                continue
            score = v1.cosine_similarity(query_emb, emb)
            if score >= self.threshold and score > best_score:
                best_score = score
                best_result = results
        if best_result is not None:
            self.hits += 1
        else:
            self.misses += 1
        return best_result

    def put(self, tenant_id: str, acl_groups: Sequence[str], query_emb: List[float], results: List[Any]) -> None:
        self._entries.append((self._scope(tenant_id, acl_groups), query_emb, self._clock(), list(results)))
        if len(self._entries) > 1000:
            self._entries.pop(0)


class CostBasedRateLimiter:
    """Per-tenant token bucket deducting the query's computational cost.

    Section 8.1: a cross-encoder rerank over a large top-K consumes
    vastly more compute than a plain semantic search, so the bucket
    deducts ``top_k * RERANK_COST_MULTIPLIER`` for reranked queries and
    ``top_k`` for plain ones. Refill uses the injected logical clock.
    """

    def __init__(self, capacity: int, refill_per_second: float, clock: Callable[[], float] = lambda: 0.0):
        self.capacity = float(capacity)
        self.refill_per_second = refill_per_second
        self._clock = clock
        self._buckets: Dict[str, Tuple[float, float]] = {}

    @staticmethod
    def query_cost(top_k: int, rerank: bool) -> int:
        return top_k * (RERANK_COST_MULTIPLIER if rerank else 1)

    def allow(self, tenant_id: str, cost: int) -> bool:
        now = self._clock()
        tokens, last = self._buckets.get(tenant_id, (self.capacity, now))
        tokens = min(self.capacity, tokens + (now - last) * self.refill_per_second)
        if tokens < cost:
            self._buckets[tenant_id] = (tokens, now)
            return False
        self._buckets[tenant_id] = (tokens - cost, now)
        return True


class CrossEncoderReranker(ABC):
    """Section 8.14: optional cross-encoder, off by default."""

    @abstractmethod
    def rerank(self, query: str, candidates: List[Any], top_k: int) -> List[Any]:
        ...


class FakeCrossEncoderReranker(CrossEncoderReranker):
    """Deterministic word-overlap stand-in that counts its invocations."""

    def __init__(self):
        self.calls = 0

    def rerank(self, query: str, candidates: List[Any], top_k: int) -> List[Any]:
        self.calls += 1
        query_words = set(_tokenize(query))
        rescored = []
        for result in candidates:
            overlap = len(query_words.intersection(_tokenize(result.text)))
            rescored.append(v1.RetrievalResult(
                chunk_id=result.chunk_id,
                text=result.text,
                score=result.score + overlap * 0.1,
                metadata=result.metadata,
            ))
        rescored.sort(key=lambda r: (-r.score, r.chunk_id))
        return rescored[:top_k]


class HybridRetrievalService:
    """v2 retrieval service: hybrid dense+sparse, scoped TTL cache,
    cost-based quotas, optional rerank, context-budget truncation."""

    def __init__(
        self,
        cache: Optional[ScopedSemanticCache] = None,
        rate_limiter: Optional[CostBasedRateLimiter] = None,
        reranker: Optional[CrossEncoderReranker] = None,
    ):
        self.embedder = v1.EmbeddingService()
        self._chunks: Dict[str, v1.DocumentChunk] = {}
        self._bm25 = BM25Index()
        self.cache = cache if cache is not None else ScopedSemanticCache()
        self.rate_limiter = rate_limiter
        self.reranker = reranker if reranker is not None else FakeCrossEncoderReranker()

    def ingest(self, tenant_id: str, text: str, metadata: Dict[str, Any], acl_groups: Optional[List[str]] = None,
               chunk_id: Optional[str] = None) -> str:
        chunk_id = chunk_id or "chunk-%d" % (len(self._chunks) + 1)
        chunk = v1.DocumentChunk(
            chunk_id=chunk_id,
            tenant_id=tenant_id,
            text=text,
            embedding=self.embedder.embed_text(text),
            metadata=dict(metadata),
            acl_groups=list(acl_groups or []),
        )
        self._chunks[chunk_id] = chunk
        self._bm25.add(chunk_id, text)
        return chunk_id

    @staticmethod
    def _validate_request(query: str, top_k: int) -> None:
        if top_k < 1 or top_k > TOP_K_MAX:
            raise ValueError("top_k must be between 1 and %d" % TOP_K_MAX)
        if len(query) > QUERY_MAX_CHARS:
            raise ValueError("query exceeds %d characters" % QUERY_MAX_CHARS)

    def _authorized_ids(self, tenant_id: str, acl_groups: Sequence[str]) -> List[str]:
        groups = set(acl_groups)
        return [
            cid for cid, chunk in self._chunks.items()
            if chunk.tenant_id == tenant_id and (not chunk.acl_groups or groups.intersection(chunk.acl_groups))
        ]

    def retrieve(
        self,
        tenant_id: str,
        query: str,
        acl_groups: Sequence[str],
        top_k: int = TOP_K_DEFAULT,
        rerank: bool = False,
        max_tokens_budget: Optional[int] = None,
        use_cache: bool = True,
    ) -> List[Any]:
        self._validate_request(query, top_k)
        if self.rate_limiter is not None and not self.rate_limiter.allow(
            tenant_id, CostBasedRateLimiter.query_cost(top_k, rerank)
        ):
            raise RateLimitExceeded("tenant %s quota exhausted" % tenant_id)

        query_emb = self.embedder.embed_text(query)
        if use_cache:
            cached = self.cache.get(tenant_id, acl_groups, query_emb)
            if cached is not None:
                return self._apply_budget(cached[:top_k], max_tokens_budget)

        # Single-stage ACL filter: both legs search only the authorized subset.
        allowed = self._authorized_ids(tenant_id, acl_groups)
        candidate_k = max(top_k, TOP_K_DEFAULT)

        dense_scored = sorted(
            (
                (cid, v1.cosine_similarity(query_emb, self._chunks[cid].embedding))
                for cid in allowed
            ),
            key=lambda item: (-item[1], item[0]),
        )[:candidate_k]
        sparse_scored = self._bm25.search(query, allowed, candidate_k)

        fused = reciprocal_rank_fusion(
            [[cid for cid, _ in dense_scored], [cid for cid, _ in sparse_scored]]
        )[:candidate_k]
        candidates = [
            v1.RetrievalResult(
                chunk_id=cid,
                text=self._chunks[cid].text,
                score=score,
                metadata=self._chunks[cid].metadata,
            )
            for cid, score in fused
        ]

        if rerank and candidates:
            results = self.reranker.rerank(query, candidates, top_k)
        else:
            results = candidates[:top_k]

        if use_cache and results:
            self.cache.put(tenant_id, acl_groups, query_emb, results)
        return self._apply_budget(results, max_tokens_budget)

    @staticmethod
    def _apply_budget(results: List[Any], max_tokens_budget: Optional[int]) -> List[Any]:
        """Section 8.17: truncate once cumulative token_count exceeds budget."""
        if max_tokens_budget is None:
            return results
        kept: List[Any] = []
        used = 0
        for result in results:
            tokens = int(result.metadata.get("token_count", 0))
            if kept and used + tokens > max_tokens_budget:
                break
            kept.append(result)
            used += tokens
        return kept
