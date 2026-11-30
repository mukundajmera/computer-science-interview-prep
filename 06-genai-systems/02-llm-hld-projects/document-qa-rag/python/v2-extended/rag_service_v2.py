"""v2-extended: the query processing pipeline from DESIGN.md on top of v1.

v1 supplies chunking, hybrid retrieval (BM25 + vector + RRF) and prompt
building. v2 adds the design's remaining query-path components: the
cross-encoder reranker (top 30 -> top 5), the access control filter, the
query complexity router (GPT-4o-mini vs GPT-4o), input and output safety
filters with rate limiting, the conversation manager, and streaming
responses with citations.

Models sit behind ABCs with deterministic fakes. No network, no SDK, no
wall-clock behaviour; rate limiting runs on logical timestamps.
"""

import importlib.util
import os
import re
import sys
from abc import ABC, abstractmethod
from typing import Any, Dict, Iterator, List, Optional


def _load_v1():
    # One shared sys.modules instance: tests load the same name.
    name = "rag_pipeline_v1"
    if name in sys.modules:
        return sys.modules[name]
    path = os.path.abspath(os.path.join(
        os.path.dirname(__file__), "..", "v1-basic", "rag_pipeline.py"))
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)
    return module


v1 = _load_v1()

# Constants from DESIGN.md (verbatim values).
VECTOR_TOP_K = 20
BM25_TOP_K = 20
FUSED_TOP_K = 30
RERANK_TOP_K = 5
HIGH_CONFIDENCE_SCORE = 0.9   # "Retrieval scores > 0.9 (high confidence)"
RATE_LIMIT_QUERIES_PER_USER_HOUR = 100
RATE_LIMIT_QUERIES_PER_ORG_HOUR = 1000
SESSION_MAX_MESSAGES = 10     # "last 10 messages"
SESSION_TOKEN_BUDGET = 4000   # "trimmed to 4K tokens"
SIMPLE_MODEL = "gpt-4o-mini"
COMPLEX_MODEL = "gpt-4o"
UNGROUNDED_FALLBACK = "Based on available documents..."


class CrossEncoderReranker(ABC):
    """DESIGN.md: "Cross-Encoder Reranker: score each (query, chunk)"."""

    @abstractmethod
    def rerank(self, query, chunks, top_k=RERANK_TOP_K):
        # type: (str, List[Any], int) -> List[Any]
        """Return the top_k chunks, best first."""


class FakeCrossEncoderReranker(CrossEncoderReranker):
    """Deterministic reranker: query-term overlap ratio as the score."""

    def __init__(self):
        self.calls = 0
        self.scored_pairs = 0

    def rerank(self, query, chunks, top_k=RERANK_TOP_K):
        self.calls += 1
        terms = set(query.lower().split())
        scored = []
        for chunk in chunks:
            self.scored_pairs += 1
            words = chunk.text.lower().split()
            score = sum(words.count(term) for term in terms)
            scored.append((score, chunk))
        scored.sort(key=lambda item: item[0], reverse=True)
        return [chunk for _, chunk in scored[:top_k]]


class AccessControlFilter(object):
    """DESIGN.md: "Remove unauthorized chunks" (metadata allowed_roles)."""

    def filter(self, chunks, user_roles):
        roles = set(user_roles)
        allowed = []
        for chunk in chunks:
            required = chunk.metadata.get("allowed_roles")
            if not required or roles & set(required):
                allowed.append(chunk)
        return allowed


class LlmModel(ABC):
    name = ""

    @abstractmethod
    def stream(self, prompt):
        # type: (str) -> Iterator[str]
        """Return a token iterator (raises eagerly when unavailable)."""


class FakeLlmModel(LlmModel):
    """Deterministic LLM streaming a cited answer."""

    def __init__(self, name, tokens=None, available=True):
        self.name = name
        self.tokens = tuple(tokens if tokens is not None else
                            ("Revenue", " grew", " 12%", " [Source 1]."))
        self.available = available
        self.calls = 0
        self.last_prompt = None

    def stream(self, prompt):
        if not self.available:
            raise RuntimeError("%s unavailable" % self.name)
        self.calls += 1
        self.last_prompt = prompt
        return iter(self.tokens)


class QueryComplexityRouter(object):
    """DESIGN.md section 3 routing rules, deterministic."""

    _COMPLEX_MARKERS = ("compare", "summarize", "across", "versus", " vs ")
    _SIMPLE_MARKERS = ("what is", "who is", "when did", "define")

    def route(self, query, top_retrieval_score, conversation_length=0):
        text = " " + query.lower() + " "
        if any(marker in text for marker in self._COMPLEX_MARKERS):
            return COMPLEX_MODEL
        if top_retrieval_score < HIGH_CONFIDENCE_SCORE:
            return COMPLEX_MODEL  # low retrieval scores need more reasoning
        if conversation_length > 2:
            return COMPLEX_MODEL  # multi-turn with complex context
        if any(marker in text for marker in self._SIMPLE_MARKERS) \
                or query.strip().endswith("?") and ("is" in text or
                                                    "are" in text):
            return SIMPLE_MODEL
        return COMPLEX_MODEL


class InputSafetyFilter(object):
    """DESIGN.md section 4: injection detection + rate limiting."""

    _INJECTION_PATTERNS = (
        re.compile(r"(?i)ignore\s+(all\s+)?previous\s+instructions"),
        re.compile(r"(?i)system\s+prompt"),
    )

    def __init__(self):
        self._user_windows = {}  # user -> [timestamps]
        self._org_windows = {}   # org -> [timestamps]

    def check(self, user, org, query, now_s):
        for pattern in self._INJECTION_PATTERNS:
            if pattern.search(query):
                return InputVerdict(False, "prompt injection detected")
        if not self._within_limits(user, org, now_s):
            return InputVerdict(False, "rate limit exceeded")
        return InputVerdict(True, "")

    def _within_limits(self, user, org, now_s):
        hour_ago = now_s - 3600
        for windows, key, limit in (
                (self._user_windows, user, RATE_LIMIT_QUERIES_PER_USER_HOUR),
                (self._org_windows, org, RATE_LIMIT_QUERIES_PER_ORG_HOUR)):
            recent = [t for t in windows.get(key, []) if t > hour_ago]
            if len(recent) >= limit:
                windows[key] = recent
                return False
            recent.append(now_s)
            windows[key] = recent
        return True


class InputVerdict(object):
    def __init__(self, allowed, reason):
        self.allowed = allowed
        self.reason = reason


_PII_PATTERNS = (
    re.compile(r"\b\d{3}-\d{2}-\d{4}\b"),
    re.compile(r"\b[\w.+-]+@[\w-]+\.[\w.]+\b"),
)
_CITATION_PATTERN = re.compile(r"\[Source (\d+)\]")


class OutputSafetyFilter(object):
    """DESIGN.md section 4: PII redaction + citation verification."""

    def process(self, answer, retrieved_chunks):
        for pattern in _PII_PATTERNS:
            answer = pattern.sub("<redacted>", answer)
        cited = [int(n) for n in _CITATION_PATTERN.findall(answer)]
        valid = [n for n in cited if 1 <= n <= len(retrieved_chunks)]
        # Remove orphaned citations (N beyond the retrieved chunk list).
        answer = _CITATION_PATTERN.sub(
            lambda m: m.group(0) if int(m.group(1)) in valid else "",
            answer)
        if retrieved_chunks and not valid:
            # Ungrounded: no surviving citation maps to a retrieved chunk.
            answer = "%s %s" % (UNGROUNDED_FALLBACK, answer)
        return answer


class ConversationManager(object):
    """Session cache stand-in: last 10 messages, trimmed to 4K tokens."""

    def __init__(self, max_messages=SESSION_MAX_MESSAGES,
                 token_budget=SESSION_TOKEN_BUDGET):
        self.max_messages = max_messages
        self.token_budget = token_budget
        self._messages = {}  # conversation_id -> [str]

    def load(self, conversation_id):
        return list(self._messages.get(conversation_id, []))

    def append(self, conversation_id, message):
        messages = self._messages.setdefault(conversation_id, [])
        messages.append(message)
        del messages[:-self.max_messages]
        while messages and sum(len(m.split()) for m in messages) \
                > self.token_budget:
            messages.pop(0)


class RAGQueryService(object):
    """Orchestrates the DESIGN.md section 2 query flow."""

    def __init__(self, retriever, reranker, acl, router, input_safety,
                 output_safety, conversations, models, prompt_builder=None):
        self.retriever = retriever          # v1 HybridRetriever or a fake
        self.reranker = reranker
        self.acl = acl
        self.router = router
        self.input_safety = input_safety
        self.output_safety = output_safety
        self.conversations = conversations
        self.models = dict(models)          # model name -> LlmModel
        self.prompt_builder = prompt_builder or v1.PromptBuilder()
        self.retrieval_calls = 0

    def retrieve(self, question, user_roles):
        self.retrieval_calls += 1
        chunks = self.retriever.search(question, top_k=FUSED_TOP_K)
        reranked = self.reranker.rerank(question, chunks)
        return self.acl.filter(reranked, user_roles)

    def query(self, user, org, conversation_id, question, user_roles,
              now_s=0):
        verdict = self.input_safety.check(user, org, question, now_s)
        if not verdict.allowed:
            yield {"type": "error", "content": verdict.reason}
            return
        for event in self._run_query(user, conversation_id, question,
                                     user_roles):
            yield event

    def _run_query(self, user, conversation_id, question, user_roles):
        history = self.conversations.load(conversation_id)
        chunks = self.retrieve(question, user_roles)
        top_score = self._top_score(question, chunks)
        model_name = self.router.route(question, top_score, len(history))
        prompt = self.prompt_builder.build_prompt(question, chunks)
        model = self.models[model_name]
        answer_parts = []
        for token in model.stream(prompt):
            answer_parts.append(token)
            yield {"type": "chunk", "content": token}
        answer = self.output_safety.process("".join(answer_parts), chunks)
        self.conversations.append(conversation_id, question)
        self.conversations.append(conversation_id, answer)
        yield {"type": "done", "answer": answer, "model": model_name,
               "sources": [c.id for c in chunks]}

    def _top_score(self, question, chunks):
        # Confidence proxy: cosine similarity against the top chunk, using
        # v1's own embedding + similarity helpers.
        if not chunks:
            return 0.0
        return v1.cosine_similarity(
            v1.SimulatedEmbeddings.get_embedding(question),
            v1.SimulatedEmbeddings.get_embedding(chunks[0].text))
