"""v3-optimized: the semantic cache from DESIGN.md section 6.

The design's caching strategy: embed the incoming query, search cached
queries by vector similarity, and on a match (cosine > 0.95) return the
cached answer and sources with no retrieval and no LLM call. Entries
carry a 1-hour TTL and are invalidated when a cited document is
re-ingested.

The measurable difference is exact operation counts: retrieval searches
and LLM calls per paraphrased repeat query drop to zero, counted
directly, never wall time.
"""

import importlib.util
import os
import sys
from typing import Any, Dict, List, Optional


def _load(name, relpath):
    if name in sys.modules:
        return sys.modules[name]
    path = os.path.abspath(os.path.join(os.path.dirname(__file__), relpath))
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)
    return module


v1 = _load("rag_pipeline_v1", "../v1-basic/rag_pipeline.py")
v2 = _load("rag_service_v2", "../v2-extended/rag_service_v2.py")

# Constants from DESIGN.md (verbatim values).
SEMANTIC_CACHE_THRESHOLD = 0.95  # "If match found (cosine > 0.95)"
CACHE_TTL_SECONDS = 3600         # "TTL: 1 hour"


class SemanticCache(object):
    """Query-embedding cache (DESIGN.md: Redis; in-memory here)."""

    def __init__(self, threshold=SEMANTIC_CACHE_THRESHOLD,
                 ttl_seconds=CACHE_TTL_SECONDS):
        self.threshold = threshold
        self.ttl_seconds = ttl_seconds
        self._entries = []  # dicts: vector, answer, sources, doc_ids, stored_at
        self.hits = 0
        self.misses = 0

    def lookup(self, query, now_s):
        vector = v1.SimulatedEmbeddings.get_embedding(query)
        best = None
        best_score = 0.0
        for entry in self._entries:
            if now_s - entry["stored_at"] >= self.ttl_seconds:
                continue  # expired
            score = v1.cosine_similarity(vector, entry["vector"])
            if score >= self.threshold and score > best_score:
                best = entry
                best_score = score
        if best is not None:
            self.hits += 1
            return best["answer"], list(best["sources"])
        self.misses += 1
        return None

    def store(self, query, answer, sources, doc_ids, now_s):
        self._entries.append({
            "vector": v1.SimulatedEmbeddings.get_embedding(query),
            "answer": answer,
            "sources": list(sources),
            "doc_ids": set(doc_ids),
            "stored_at": now_s,
        })

    def invalidate_document(self, doc_id):
        # "On document re-ingestion: clear cache entries citing that document".
        before = len(self._entries)
        self._entries = [e for e in self._entries
                         if doc_id not in e["doc_ids"]]
        return before - len(self._entries)


class CachedRAGQueryService(v2.RAGQueryService):
    """v2 query pipeline with the semantic cache in front of it."""

    def __init__(self, *args, **kwargs):
        cache = kwargs.pop("cache", None)
        super(CachedRAGQueryService, self).__init__(*args, **kwargs)
        self.cache = cache if cache is not None else SemanticCache()

    def query(self, user, org, conversation_id, question, user_roles,
              now_s=0):
        # Auth + rate limit happen before the cache (DESIGN.md query flow).
        verdict = self.input_safety.check(user, org, question, now_s)
        if not verdict.allowed:
            yield {"type": "error", "content": verdict.reason}
            return
        cached = self.cache.lookup(question, now_s)
        if cached is not None:
            answer, sources = cached
            self.conversations.append(conversation_id, question)
            self.conversations.append(conversation_id, answer)
            yield {"type": "chunk", "content": answer}
            yield {"type": "done", "answer": answer, "model": "cache",
                   "sources": sources}
            return
        done = None
        for event in self._run_query(user, conversation_id, question,
                                     user_roles):
            if event.get("type") == "done":
                done = event
            yield event
        if done is not None:
            doc_ids = {sid.rsplit("_", 1)[0] for sid in done["sources"]}
            self.cache.store(question, done["answer"], done["sources"],
                             doc_ids, now_s)
