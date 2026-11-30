"""v2-extended: the real retrieval pipeline from DESIGN.md on top of v1.

v1 supplies DocumentChunk, ingestion with replace semantics, and the
single-stage pre-retrieval ACL filter. v2 replaces v1's no-op stages
with the design's actual components: deterministic dense embeddings and
BM25 behind the hybrid search, real Reciprocal Rank Fusion, a
cross-encoder reranker behind an ABC, the section 8 output check that
re-verifies tenant_id before prompt construction, ingestion retries
with exponential backoff (counted, never slept) plus a Dead Letter
Queue with replay, pre-ingestion PII redaction, and the evaluation
metrics the design names (MRR, nDCG) with per-tenant query counters
for noisy-neighbor monitoring.

No network, no SDK, no wall-clock behaviour.
"""

import importlib.util
import math
import os
import re
import sys
from abc import ABC, abstractmethod
from collections import defaultdict
from typing import Any, Dict, List, Optional


def _load_v1():
    # v1's package __init__ uses a relative import, so load the module
    # file directly under a stable shared name.
    name = "enterprise_rag_v1"
    if name in sys.modules:
        return sys.modules[name]
    path = os.path.abspath(os.path.join(
        os.path.dirname(__file__), "..", "v1-basic", "enterprise_rag.py"))
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)
    return module


v1 = _load_v1()

# Constants from DESIGN.md (verbatim values).
RRF_K = 60                     # "score = 1/(60 + rank)"
RETRY_MAX_ATTEMPTS = 3         # "exponential backoff and automatic retry"
GLOBAL_CANDIDATES = 100        # fixture: "retrieve the top 100 closest"
RETRIEVAL_TOP_K = 5            # fixture: "The top 5 chunks are selected"
VECTOR_DIMS = 1536             # "Vector embeddings: 1536 dims"

_PII_PATTERNS = (
    re.compile(r"\b\d{3}-\d{2}-\d{4}\b"),
    re.compile(r"\b[\w.+-]+@[\w-]+\.[\w.]+\b"),
)


def redact_pii(text):
    """Pre-ingestion PII redaction (DESIGN.md section 7)."""
    for pattern in _PII_PATTERNS:
        text = pattern.sub("<redacted>", text)
    return text


class EmbeddingModel(ABC):
    """Dense embedding model (DESIGN.md section 7)."""

    @abstractmethod
    def embed(self, text):
        # type: (str) -> List[float]
        """Return the text's vector."""


class FakeEmbeddingModel(EmbeddingModel):
    """Deterministic char-frequency embedding; scriptable outages."""

    def __init__(self, failures_before_success=0, always_fail=False):
        self.calls = 0
        self._failures_left = failures_before_success
        self._always_fail = always_fail

    def embed(self, text):
        self.calls += 1
        if self._always_fail:
            raise RuntimeError("embedding model unavailable")
        if self._failures_left > 0:
            self._failures_left -= 1
            raise RuntimeError("embedding model transient failure")
        vec = [0.0] * 26
        for char in text.lower():
            if "a" <= char <= "z":
                vec[ord(char) - ord("a")] += 1.0
        norm = math.sqrt(sum(v * v for v in vec))
        if norm:
            vec = [v / norm for v in vec]
        return vec


def cosine_similarity(a, b):
    if not a or not b:
        return 0.0
    return sum(x * y for x, y in zip(a, b))


class RetryingEmbedder(object):
    """DESIGN.md section 6: exponential backoff, automatic retry.

    Backoff is counted in attempts, never slept: the simulator cares
    about retry behaviour, not wall time.
    """

    def __init__(self, model, max_attempts=RETRY_MAX_ATTEMPTS):
        self.model = model
        self.max_attempts = max_attempts
        self.attempts = 0

    def embed(self, text):
        for attempt in range(1, self.max_attempts + 1):
            self.attempts += 1
            try:
                return self.model.embed(text)
            except RuntimeError:
                if attempt == self.max_attempts:
                    raise
        raise RuntimeError("unreachable")


class BM25Index(object):
    """Keyword half of the hybrid search (k1=1.5, b=0.75)."""

    def __init__(self):
        self.doc_freqs = defaultdict(int)
        self.doc_lengths = {}
        self.doc_term_freqs = {}
        self.avg_doc_len = 0.0
        self.k1 = 1.5
        self.b = 0.75

    def add(self, chunk_id, text):
        terms = re.findall(r"\w+", text.lower())
        self.doc_lengths[chunk_id] = len(terms)
        freqs = defaultdict(int)
        for term in terms:
            freqs[term] += 1
        self.doc_term_freqs[chunk_id] = freqs
        for term in freqs:
            self.doc_freqs[term] += 1
        total = len(self.doc_lengths)
        self.avg_doc_len = sum(self.doc_lengths.values()) / float(total)

    def remove(self, chunk_id):
        freqs = self.doc_term_freqs.pop(chunk_id, None)
        if freqs is None:
            return
        for term in freqs:
            self.doc_freqs[term] -= 1
            if self.doc_freqs[term] <= 0:
                del self.doc_freqs[term]
        del self.doc_lengths[chunk_id]
        total = len(self.doc_lengths)
        self.avg_doc_len = (sum(self.doc_lengths.values()) / float(total)
                            if total else 0.0)

    def search(self, query, candidate_ids):
        terms = re.findall(r"\w+", query.lower())
        scores = defaultdict(float)
        total = len(self.doc_lengths)
        for term in terms:
            if term not in self.doc_freqs:
                continue
            idf = math.log((total - self.doc_freqs[term] + 0.5)
                           / (self.doc_freqs[term] + 0.5) + 1.0)
            for chunk_id in candidate_ids:
                tf = self.doc_term_freqs.get(chunk_id, {}).get(term, 0)
                if not tf:
                    continue
                doc_len = self.doc_lengths[chunk_id]
                numerator = tf * (self.k1 + 1)
                denominator = tf + self.k1 * (
                    1 - self.b + self.b * (doc_len / (self.avg_doc_len or 1)))
                scores[chunk_id] += idf * (numerator / denominator)
        return scores


def reciprocal_rank_fusion(rankings, k=RRF_K):
    """DESIGN.md: score = sum over lists of 1/(60 + rank)."""
    scores = defaultdict(float)
    for ranked_ids in rankings:
        for rank, chunk_id in enumerate(ranked_ids, 1):
            scores[chunk_id] += 1.0 / (k + rank)
    return sorted(scores.items(), key=lambda item: item[1], reverse=True)


class CrossEncoderReranker(ABC):
    """Lightweight reranker (DESIGN.md section 7, e.g. bge-reranker-base)."""

    @abstractmethod
    def rerank(self, query, chunks, top_k=RETRIEVAL_TOP_K):
        """Return the top_k chunks, best first."""


class FakeCrossEncoderReranker(CrossEncoderReranker):
    """Deterministic: query-term occurrence count per chunk."""

    def __init__(self):
        self.calls = 0

    def rerank(self, query, chunks, top_k=RETRIEVAL_TOP_K):
        self.calls += 1
        terms = query.lower().split()
        scored = []
        for chunk in chunks:
            words = chunk.content.lower().split()
            score = sum(words.count(term) for term in terms)
            scored.append((score, chunk))
        scored.sort(key=lambda item: item[0], reverse=True)
        return [chunk for _, chunk in scored[:top_k]]


class DeadLetterQueue(object):
    """DESIGN.md section 6: failed chunks can be replayed after fixes."""

    def __init__(self):
        self.entries = []  # list of chunks
        self.replays = 0

    def add(self, chunk, error):
        self.entries.append((chunk, str(error)))

    def replay(self, pipeline):
        self.replays += 1
        pending = self.entries
        self.entries = []
        succeeded = 0
        for chunk, _ in pending:
            if pipeline.ingest_chunk(chunk):
                succeeded += 1
        return succeeded


class IngestionPipeline(object):
    """CDC-style ingestion: redact -> embed (with retry) -> index."""

    def __init__(self, embedder, index):
        self.embedder = embedder
        self.index = index
        self.dlq = DeadLetterQueue()
        self.ingested = 0

    def ingest_chunk(self, chunk):
        chunk.content = redact_pii(chunk.content)
        try:
            chunk.embedding = self.embedder.embed(chunk.content)
        except RuntimeError as exc:
            self.dlq.add(chunk, exc)
            return False
        self.index.add(chunk)
        self.ingested += 1
        return True


class ChunkIndex(object):
    """Vector + keyword store with pre-retrieval ACL filtering (v1 logic)."""

    def __init__(self):
        self.chunks = {}  # chunk_id -> DocumentChunk
        self.bm25 = BM25Index()
        self.distance_computations = 0
        self.chunks_examined = 0

    def add(self, chunk):
        existing = self.chunks.get(chunk.chunk_id)
        if existing is not None:
            self.bm25.remove(chunk.chunk_id)
        self.chunks[chunk.chunk_id] = chunk
        self.bm25.add(chunk.chunk_id, chunk.content)

    def acl_filter(self, tenant_id, user_acls):
        # Single-stage pre-retrieval filter: exactly v1's trust boundary.
        self.chunks_examined += len(self.chunks)
        return [c for c in self.chunks.values()
                if c.tenant_id == tenant_id and not c.is_deleted
                and any(acl in user_acls for acl in c.acl_list)]

    def dense_scores(self, query_vector, candidate_ids):
        self.distance_computations += len(candidate_ids)
        return {cid: cosine_similarity(query_vector,
                                       self.chunks[cid].embedding)
                for cid in candidate_ids}


class TenantIsolationError(Exception):
    """The output check found a chunk from another tenant."""


class EnterpriseRAGService(object):
    """The section 8 fixture as a service: filter -> hybrid -> RRF ->
    rerank -> output tenant check -> prompt construction."""

    def __init__(self, index, embedder, reranker, top_k=RETRIEVAL_TOP_K):
        self.index = index
        self.embedder = embedder
        self.reranker = reranker
        self.top_k = top_k
        self.queries_by_tenant = defaultdict(int)  # noisy-neighbor metric

    def retrieve(self, query, tenant_id, user_acls):
        self.queries_by_tenant[tenant_id] += 1
        candidates = self.index.acl_filter(tenant_id, user_acls)
        candidate_ids = [c.chunk_id for c in candidates]
        query_vector = self.embedder.embed(query)
        dense = self.index.dense_scores(query_vector, candidate_ids)
        dense_ranked = [cid for cid, _ in sorted(
            dense.items(), key=lambda item: item[1], reverse=True)]
        keyword = self.index.bm25.search(query, candidate_ids)
        keyword_ranked = [cid for cid, _ in sorted(
            keyword.items(), key=lambda item: item[1], reverse=True)]
        fused = reciprocal_rank_fusion([dense_ranked, keyword_ranked])
        by_id = {c.chunk_id: c for c in candidates}
        fused_chunks = [by_id[cid] for cid, _ in fused[:GLOBAL_CANDIDATES]]
        top = self.reranker.rerank(query, fused_chunks, self.top_k)
        self._output_check(top, tenant_id)
        return top

    def _output_check(self, chunks, tenant_id):
        # Section 8.3: re-verify tenant_id before prompt construction.
        for chunk in chunks:
            if chunk.tenant_id != tenant_id:
                raise TenantIsolationError(
                    "chunk %s escaped tenant boundary" % chunk.chunk_id)

    def build_prompt(self, query, chunks, tenant_id):
        # Injection containment (section 8.4): the context window only
        # ever holds chunks that passed the ACL filter and output check.
        self._output_check(chunks, tenant_id)
        parts = ["Use only the following authorized context.\n"]
        for index, chunk in enumerate(chunks, 1):
            parts.append("[Source %d] %s" % (index, chunk.content))
        parts.append("\nQUESTION: %s\nANSWER:" % query)
        return "\n".join(parts)


def mean_reciprocal_rank(ranked_id_lists, relevant_id_sets):
    """MRR: mean of 1/rank of the first relevant result per query."""
    total = 0.0
    for ranked, relevant in zip(ranked_id_lists, relevant_id_sets):
        for rank, chunk_id in enumerate(ranked, 1):
            if chunk_id in relevant:
                total += 1.0 / rank
                break
    return total / float(len(ranked_id_lists)) if ranked_id_lists else 0.0


def ndcg(ranked_ids, graded_relevance, k=RETRIEVAL_TOP_K):
    """nDCG@k with graded relevance scores."""
    dcg = 0.0
    for rank, chunk_id in enumerate(ranked_ids[:k], 1):
        relevance = graded_relevance.get(chunk_id, 0)
        dcg += (2 ** relevance - 1) / math.log2(rank + 1)
    ideal = sorted(graded_relevance.values(), reverse=True)[:k]
    idcg = sum((2 ** relevance - 1) / math.log2(rank + 1)
               for rank, relevance in enumerate(ideal, 1))
    return dcg / idcg if idcg else 0.0
