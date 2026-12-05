"""
AI Search Engine - v3-optimized: skip decomposition for simple lookups.

The smallest in-memory version of the pipeline in DESIGN.md:

    query -> decomposition -> hybrid retrieval (vector + BM25)
          -> cross-encoder rerank (Top-20 to Top-5)
          -> grounded generation with citations -> streamed answer

Every model call (decomposition LLM, embedding model, cross-encoder,
generation LLM) sits behind a small interface, and the bundled
implementations are deterministic fakes: no network, no provider SDK,
no GPU, standard library only, Python 3.8-safe. The fakes make no
quality claims; they exist so the orchestration, citation mapping,
caching and failure semantics are executable and testable offline.
Nothing here talks to a real search index or a real LLM.

v3 adds ONE capability over v1: a short query with no "and" skips the
decomposition call. DESIGN names this a production requirement because the
decomposition model call sits first in the latency budget. The skipped path
returns the same single sub-query the rule-based decomposer returns for such
a query, so answers do not change; `decomposer_calls` and `decomposition_skips`
count what was saved. The rest is the v1 code. Tenant scoping is v2 and is
not part of this version.
"""

import math
import re
from abc import ABC, abstractmethod
from collections import Counter
from dataclasses import dataclass, field
from typing import Any, Dict, Iterator, List, Optional, Tuple

MAX_SUB_QUERIES = 5      # DESIGN: hard limit to bound downstream cost
RETRIEVE_TOP_K = 20      # DESIGN: reranker takes Top-K=20...
RERANK_TOP_N = 5         # ...down to Top-N=5 for generation
SIMPLE_QUERY_MAX_TOKENS = 8  # at most this many words, and no "and", counts as simple

_WORD_RE = re.compile(r"[a-z0-9]+")


def _tokenize(text: str) -> List[str]:
    return _WORD_RE.findall(text.lower())


@dataclass
class Document:
    """One retrievable document chunk."""
    id: str
    text: str
    url: str = ""
    metadata: Dict[str, Any] = field(default_factory=dict)


@dataclass
class ScoredDocument:
    """A document with its retrieval or rerank score."""
    document: Document
    score: float


@dataclass
class SearchResult:
    """The orchestrator's final answer for one query."""
    query: str
    answer: str
    sub_queries: List[str]
    sources: List[Document]
    cached: bool = False
    error: Optional[str] = None


# --- Model-call interfaces (stubs are deterministic, offline fakes) --------


class Decomposer(ABC):
    """Query decomposition model interface."""

    @abstractmethod
    def decompose(self, query: str) -> List[str]:
        """Splits a complex query into atomic sub-queries."""


class Embedder(ABC):
    """Embedding model interface."""

    @abstractmethod
    def embed(self, text: str) -> List[float]:
        """Returns a dense vector for the text."""


class Retriever(ABC):
    """Hybrid retrieval engine interface."""

    @abstractmethod
    def retrieve(self, query: str, top_k: int) -> List[ScoredDocument]:
        """Returns up to top_k scored documents for one (sub-)query."""


class Reranker(ABC):
    """Cross-encoder reranker interface."""

    @abstractmethod
    def rerank(self, query: str, candidates: List[ScoredDocument],
               top_n: int) -> List[ScoredDocument]:
        """Re-scores the retrieval candidates and keeps the best top_n."""


class Generator(ABC):
    """Grounded generation model interface."""

    @abstractmethod
    def generate(self, query: str, contexts: List[Document]) -> Iterator[str]:
        """Yields answer tokens grounded in the given context documents."""


class SearchError(Exception):
    """A pipeline stage failed; the orchestrator surfaces it cleanly."""


# --- Deterministic fake implementations ------------------------------------


class RuleBasedDecomposer(Decomposer):
    """
    Fake decomposition: splits compound questions on coordinating
    conjunctions between capitalized/wh-ended clauses, caps the result at
    MAX_SUB_QUERIES, and leaves simple queries alone.
    """

    def decompose(self, query: str) -> List[str]:
        parts = [part.strip() for part in re.split(r"\s+and\s+(?=[A-ZWw]hat\b|\bhow\b|\bwho\b|\bwhat\b|\bwhen\b|\bwhere\b|\bwhich\b)", query)]
        parts = [part for part in (p.strip(" ?.") for p in parts) if part]
        if not parts:
            parts = [query.strip()]
        return parts[:MAX_SUB_QUERIES]


class CharFrequencyEmbedder(Embedder):
    """
    Fake embedder: 26-dim normalized letter-frequency vector, the same
    simulation trick as the document-qa-rag pack. Useful only for wiring.
    """

    def embed(self, text: str) -> List[float]:
        vec = [0.0] * 26
        for char in text.lower():
            if "a" <= char <= "z":
                vec[ord(char) - ord("a")] += 1.0
        norm = math.sqrt(sum(v * v for v in vec))
        if norm == 0:
            return vec
        return [v / norm for v in vec]


def _cosine(v1: List[float], v2: List[float]) -> float:
    dot = sum(a * b for a, b in zip(v1, v2))
    n1 = math.sqrt(sum(a * a for a in v1))
    n2 = math.sqrt(sum(b * b for b in v2))
    if n1 == 0 or n2 == 0:
        return 0.0
    return dot / (n1 * n2)


class InMemoryHybridRetriever(Retriever):
    """
    Fake hybrid retrieval over an in-memory corpus: BM25-style term
    scoring plus embedding cosine, combined with equal weights.
    """

    def __init__(self, documents: List[Document], embedder: Embedder):
        self._docs = list(documents)
        self._embedder = embedder
        self._doc_vectors = {doc.id: embedder.embed(doc.text) for doc in self._docs}
        self._doc_terms = {doc.id: Counter(_tokenize(doc.text)) for doc in self._docs}
        self._avg_len = (sum(sum(c.values()) for c in self._doc_terms.values())
                         / max(1, len(self._docs)))

    def add_document(self, doc: Document) -> None:
        self._docs.append(doc)
        self._doc_vectors[doc.id] = self._embedder.embed(doc.text)
        self._doc_terms[doc.id] = Counter(_tokenize(doc.text))
        self._avg_len = (sum(sum(c.values()) for c in self._doc_terms.values())
                         / max(1, len(self._docs)))

    def _bm25(self, query_terms: List[str], doc: Document) -> float:
        counts = self._doc_terms[doc.id]
        length = sum(counts.values()) or 1
        k1, b = 1.5, 0.75
        score = 0.0
        for term in set(query_terms):
            tf = counts.get(term, 0)
            if tf == 0:
                continue
            score += (tf * (k1 + 1)) / (tf + k1 * (1 - b + b * length / self._avg_len))
        return score

    def retrieve(self, query: str, top_k: int) -> List[ScoredDocument]:
        if top_k <= 0:
            raise ValueError("top_k must be positive")
        query_terms = _tokenize(query)
        query_vec = self._embedder.embed(query)
        scored = []
        for doc in self._docs:
            lexical = self._bm25(query_terms, doc)
            dense = _cosine(query_vec, self._doc_vectors[doc.id])
            scored.append(ScoredDocument(document=doc, score=lexical + dense))
        scored.sort(key=lambda item: (-item.score, item.document.id))
        return scored[:top_k]


class OverlapReranker(Reranker):
    """
    Fake cross-encoder: deterministic word-overlap ratio between query
    and document, breaking ties by the incoming retrieval order.
    """

    def rerank(self, query: str, candidates: List[ScoredDocument],
               top_n: int) -> List[ScoredDocument]:
        if top_n <= 0:
            raise ValueError("top_n must be positive")
        query_terms = set(_tokenize(query))

        def overlap(item: Tuple[int, ScoredDocument]) -> Tuple[float, int]:
            position, scored = item
            doc_terms = set(_tokenize(scored.document.text))
            shared = len(query_terms & doc_terms)
            return (-shared / max(1, len(query_terms)), position)

        ordered = sorted(enumerate(candidates), key=overlap)
        return [scored for _, scored in ordered[:top_n]]


class FakeGroundedGenerator(Generator):
    """
    Fake grounded generator: streams a deterministic answer that cites
    only the context documents it was given, as [1], [2], ... in context
    order. Yields one word per iteration like a token stream.
    """

    def generate(self, query: str, contexts: List[Document]) -> Iterator[str]:
        if not contexts:
            yield "I don't have enough information to answer that."
            return
        citations = " ".join("[%d]" % (i + 1) for i in range(len(contexts)))
        snippets = []
        for i, doc in enumerate(contexts):
            words = doc.text.split()
            snippet = " ".join(words[:12])
            snippets.append("%s [%d]" % (snippet, i + 1))
        answer = "Answer to '%s': %s. Sources: %s" % (query, "; ".join(snippets), citations)
        for word in answer.split(" "):
            yield word


# --- Orchestrator ------------------------------------------------------------


class SearchOrchestrator:
    """
    Wires the stages together: decompose (cached), retrieve per
    sub-query, dedupe, rerank to the final sources, generate a cited
    answer, and cache the exact-query result.
    """

    def __init__(self, decomposer: Decomposer, retriever: Retriever,
                 reranker: Reranker, generator: Generator,
                 retrieve_top_k: int = RETRIEVE_TOP_K,
                 rerank_top_n: int = RERANK_TOP_N,
                 simple_max_tokens: int = SIMPLE_QUERY_MAX_TOKENS):
        if retrieve_top_k <= 0 or rerank_top_n <= 0:
            raise ValueError("top_k and top_n must be positive")
        if simple_max_tokens < 0:
            raise ValueError("simple_max_tokens cannot be negative")
        self._simple_max_tokens = simple_max_tokens
        self.decomposer_calls = 0
        self.decomposition_skips = 0
        self._decomposer = decomposer
        self._retriever = retriever
        self._reranker = reranker
        self._generator = generator
        self._retrieve_top_k = retrieve_top_k
        self._rerank_top_n = rerank_top_n
        self._decomposition_cache: Dict[str, List[str]] = {}
        self._result_cache: Dict[str, SearchResult] = {}

    def _is_simple(self, query: str) -> bool:
        tokens = _tokenize(query)
        return len(tokens) <= self._simple_max_tokens and "and" not in tokens

    def _decompose(self, query: str) -> List[str]:
        cached = self._decomposition_cache.get(query)
        if cached is not None:
            return list(cached)
        if self._is_simple(query):
            self.decomposition_skips += 1
            return [query.strip(" ?.") or query.strip()]
        self.decomposer_calls += 1
        sub_queries = self._decomposer.decompose(query)
        self._decomposition_cache[query] = list(sub_queries)
        return sub_queries

    def search(self, query: str) -> SearchResult:
        """Runs the full pipeline once; exact repeat queries hit the cache."""
        if not query or not query.strip():
            raise ValueError("query cannot be empty")
        query = query.strip()

        cached = self._result_cache.get(query)
        if cached is not None:
            return SearchResult(query=cached.query, answer=cached.answer,
                                sub_queries=list(cached.sub_queries),
                                sources=list(cached.sources), cached=True)

        try:
            sub_queries = self._decompose(query)
            seen: Dict[str, ScoredDocument] = {}
            for sub_query in sub_queries:
                for scored in self._retriever.retrieve(sub_query, self._retrieve_top_k):
                    existing = seen.get(scored.document.id)
                    if existing is None or scored.score > existing.score:
                        seen[scored.document.id] = scored
            candidates = sorted(seen.values(),
                                key=lambda item: (-item.score, item.document.id))
            top = self._reranker.rerank(query, candidates, self._rerank_top_n)
            sources = [scored.document for scored in top]
            answer = " ".join(self._generator.generate(query, sources))
        except SearchError as exc:
            return SearchResult(query=query, answer="", sub_queries=[],
                                sources=[], error=str(exc))

        result = SearchResult(query=query, answer=answer,
                              sub_queries=sub_queries, sources=sources)
        self._result_cache[query] = result
        return result

    def stream_search(self, query: str) -> Iterator[str]:
        """
        Streams the answer token by token. Cached pipeline stages still
        run; only generation output is streamed. A SearchError from any
        stage surfaces as a terminal error token instead of a traceback.
        """
        if not query or not query.strip():
            raise ValueError("query cannot be empty")
        query = query.strip()
        try:
            sub_queries = self._decompose(query)
            seen: Dict[str, ScoredDocument] = {}
            for sub_query in sub_queries:
                for scored in self._retriever.retrieve(sub_query, self._retrieve_top_k):
                    existing = seen.get(scored.document.id)
                    if existing is None or scored.score > existing.score:
                        seen[scored.document.id] = scored
            candidates = sorted(seen.values(),
                                key=lambda item: (-item.score, item.document.id))
            top = self._reranker.rerank(query, candidates, self._rerank_top_n)
            sources = [scored.document for scored in top]
            for token in self._generator.generate(query, sources):
                yield token
        except SearchError as exc:
            yield "[error: %s]" % exc
