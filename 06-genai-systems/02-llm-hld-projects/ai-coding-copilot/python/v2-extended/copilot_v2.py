"""v2-extended: the dual-path copilot server from DESIGN.md on top of v1.

Adds the design's components around v1's FIM/post-processing core: the
context ranker with its documented scoring weights, the dual fast/rich
paths (inline completions vs streaming chat), the model fallback chains,
the three-stage safety pipeline, and feedback telemetry.

Models and storage sit behind ABCs with deterministic fakes. No network,
no SDK, no wall-clock behaviour.
"""

import re
from abc import ABC, abstractmethod
from typing import Any, Dict, Iterator, List, Optional, Tuple

# Constants from DESIGN.md (verbatim values).
LATENCY_BUDGET_MS = 300
LATENCY_BREAKDOWN_MS = {
    "network_client_to_server": 50,
    "auth_routing": 5,
    "context_ranking": 20,
    "model_inference": 155,
    "safety_check": 10,
    "network_server_to_client": 50,
    "buffer": 10,
}
INLINE_CONTEXT_TOKEN_BUDGET = 4000   # "< 4K tokens"
CHAT_CONTEXT_TOKEN_BUDGET = 16000    # "< 16K tokens"
FAST_MAX_OUTPUT_TOKENS = 50
# Fast: Codestral -> GPT-4o-mini -> timeout (show nothing)
FAST_FALLBACK_CHAIN = ("codestral", "gpt-4o-mini")
# Rich: GPT-4o -> Claude 3.5 -> GPT-4o-mini (degraded quality warning)
RICH_FALLBACK_CHAIN = ("gpt-4o", "claude-3.5", "gpt-4o-mini")
# relevance = 0.4 x import_distance + 0.3 x edit_recency
#           + 0.2 x type_overlap + 0.1 x path_similarity
RANKING_WEIGHTS = {
    "import_distance": 0.4,
    "edit_recency": 0.3,
    "type_overlap": 0.2,
    "path_similarity": 0.1,
}
# 50% prefix/suffix, 30% related, 20% project
CONTEXT_BUDGET_SPLIT = {"prefix_suffix": 0.5, "related": 0.3, "project": 0.2}
# Verbatim match > 50 tokens -> block
LICENSE_VERBATIM_BLOCK_TOKENS = 50


def total_latency_budget_ms():
    return sum(LATENCY_BREAKDOWN_MS.values())


def estimate_tokens(text):
    # Deterministic whitespace estimate; no tokenizer dependency.
    return len(text.split())


class CompletionModel(ABC):
    """Fast-path FIM model (non-streaming)."""

    name = ""

    @abstractmethod
    def generate(self, context, max_output_tokens):
        # type: (str, int) -> str
        """Return a single-shot completion."""


class ChatModel(ABC):
    """Rich-path chat model (streaming)."""

    name = ""

    @abstractmethod
    def stream(self, context):
        # type: (str) -> Iterator[str]
        """Return a token iterator (raises eagerly when unavailable)."""


class FakeCompletionModel(CompletionModel):
    """Deterministic fast model; scriptable outputs and outages."""

    def __init__(self, name, output="    return True", available=True):
        self.name = name
        self.output = output
        self.available = available
        self.calls = 0
        self.last_context = None

    def generate(self, context, max_output_tokens):
        if not self.available:
            raise RuntimeError("%s unavailable" % self.name)
        self.calls += 1
        self.last_context = context
        return self.output


class FakeChatModel(ChatModel):
    """Deterministic rich model streaming fixed tokens."""

    def __init__(self, name, tokens=("Here", " is", " the", " answer."),
                 available=True):
        self.name = name
        self.tokens = tuple(tokens)
        self.available = available
        self.calls = 0

    def stream(self, context):
        if not self.available:
            raise RuntimeError("%s unavailable" % self.name)
        self.calls += 1
        return iter(self.tokens)


class ContextChunk(object):
    """A candidate related-file chunk with ranker features (0.0-1.0)."""

    def __init__(self, path, text, import_distance=0.0, edit_recency=0.0,
                 type_overlap=0.0, path_similarity=0.0, kind="related"):
        self.path = path
        self.text = text
        self.import_distance = import_distance
        self.edit_recency = edit_recency
        self.type_overlap = type_overlap
        self.path_similarity = path_similarity
        self.kind = kind  # "related" or "project"

    @property
    def tokens(self):
        return estimate_tokens(self.text)


class ContextRanker(object):
    """DESIGN.md section 3: score, then fill the documented budget split."""

    def score(self, chunk):
        return (RANKING_WEIGHTS["import_distance"] * chunk.import_distance
                + RANKING_WEIGHTS["edit_recency"] * chunk.edit_recency
                + RANKING_WEIGHTS["type_overlap"] * chunk.type_overlap
                + RANKING_WEIGHTS["path_similarity"] * chunk.path_similarity)

    def select(self, chunks, total_budget=INLINE_CONTEXT_TOKEN_BUDGET):
        selected = []
        for kind, share in CONTEXT_BUDGET_SPLIT.items():
            if kind == "prefix_suffix":
                continue  # the current file's budget is handled by the caller
            budget = int(total_budget * share)
            ranked = sorted((c for c in chunks if c.kind == kind),
                            key=self.score, reverse=True)
            used = 0
            for chunk in ranked:
                if used + chunk.tokens > budget:
                    continue
                selected.append(chunk)
                used += chunk.tokens
        return selected


_SECRET_PATTERNS = (
    re.compile(r"sk-[A-Za-z0-9]{4,}"),
    re.compile(r"(?i)(password|passwd|secret|token)\s*=\s*['\"][^'\"]+['\"]"),
    re.compile(r"\b\d{3}-\d{2}-\d{4}\b"),  # SSN
    re.compile(r"\b[\w.+-]+@[\w-]+\.[\w.]+\b"),  # email
)
_SECURITY_PATTERNS = (
    ("eval/exec usage", re.compile(r"\b(eval|exec)\s*\(")),
    ("SQL injection pattern", re.compile(
        r"(?i)(drop\s+table|'\s*or\s*'1'\s*=\s*'1)")),
    ("hardcoded credentials", re.compile(
        r"(?i)(api_key|password)\s*=\s*['\"][^'\"]+['\"]")),
)


class SafetyPipeline(object):
    """DESIGN.md section 5: pre-send sanitization + post-generation scan."""

    def __init__(self, licensed_snippets=()):
        # Bloom filter stand-in: exact verbatim snippet store.
        self._licensed = [s for s in licensed_snippets if
                          estimate_tokens(s) > LICENSE_VERBATIM_BLOCK_TOKENS]
        self.blocked = 0

    def sanitize(self, context):
        for pattern in _SECRET_PATTERNS:
            context = pattern.sub("<redacted>", context)
        return context

    def check(self, completion, validate_syntax=True):
        # validate_syntax=False for chat replies (prose + markdown, not code).
        reasons = []
        for snippet in self._licensed:
            if snippet in completion:
                reasons.append("verbatim licensed code > %d tokens"
                               % LICENSE_VERBATIM_BLOCK_TOKENS)
        for label, pattern in _SECURITY_PATTERNS:
            if pattern.search(completion):
                reasons.append(label)
        if validate_syntax and not _valid_python_fragment(completion):
            reasons.append("syntax validation failed")
        if reasons:
            self.blocked += 1
        return SafetyVerdict(not reasons, reasons)


def _valid_python_fragment(fragment):
    # A completion is usually an indented fragment continuing the prefix,
    # so validate it bare and as a function body.
    import ast
    import textwrap
    candidates = [
        fragment,
        "def _fragment():\n" + textwrap.indent(
            textwrap.dedent(fragment), "    "),
    ]
    for source in candidates:
        try:
            ast.parse(source)
            return True
        except (SyntaxError, ValueError):
            continue
    return False


class SafetyVerdict(object):
    def __init__(self, passed, reasons):
        self.passed = passed
        self.reasons = list(reasons)


class ConversationStore(object):
    """In-memory stand-in for the chat history PostgreSQL store."""

    def __init__(self):
        self._history = {}  # conversation_id -> [messages]

    def load(self, conversation_id):
        return list(self._history.get(conversation_id, []))

    def append(self, conversation_id, message):
        self._history.setdefault(conversation_id, []).append(message)


class FeedbackService(object):
    """DESIGN.md section 6: shown/accepted telemetry."""

    def __init__(self):
        self.shown = 0
        self.accepted = 0
        self.keystrokes_saved = 0

    def record_shown(self):
        self.shown += 1

    def record_accepted(self, completion):
        self.accepted += 1
        self.keystrokes_saved += len(completion)

    def acceptance_rate(self):
        if not self.shown:
            return 0.0
        return self.accepted / float(self.shown)


class DualPathCopilotService(object):
    """Fast inline path + rich chat path (DESIGN.md section 2)."""

    def __init__(self, fast_models, rich_models, ranker, safety, store,
                 feedback):
        # fast_models/rich_models: ordered along the fallback chains.
        self.fast_models = list(fast_models)
        self.rich_models = list(rich_models)
        self.ranker = ranker
        self.safety = safety
        self.store = store
        self.feedback = feedback

    def inline_completion(self, prefix, suffix, chunks=()):
        selected = self.ranker.select(list(chunks))
        context_parts = ["<|related|>"] + [c.text for c in selected]
        context_parts.append("<|fim_prefix|>\n%s\n<|fim_suffix|>\n%s\n"
                             "<|fim_middle|>" % (prefix, suffix))
        context = self.safety.sanitize("\n".join(context_parts))
        for model in self.fast_models:  # fallback chain order
            try:
                completion = model.generate(context, FAST_MAX_OUTPUT_TOKENS)
            except RuntimeError:
                continue
            verdict = self.safety.check(completion)
            if not verdict.passed:
                return None  # blocked suggestions are never shown
            self.feedback.record_shown()
            return completion
        return None  # DESIGN: timeout -> show nothing

    def chat(self, conversation_id, message):
        history = self.store.load(conversation_id)
        context = "\n".join(history + [message])
        if estimate_tokens(context) > CHAT_CONTEXT_TOKEN_BUDGET:
            raise ValueError("chat context exceeds %d tokens"
                             % CHAT_CONTEXT_TOKEN_BUDGET)
        for index, model in enumerate(self.rich_models):
            try:
                tokens = model.stream(context)
            except RuntimeError:
                continue
            degraded = index > 0  # fell back along the rich chain
            return self._stream_checked(tokens, conversation_id, message,
                                        degraded)
        raise RuntimeError("all rich models unavailable")

    def _stream_checked(self, tokens, conversation_id, message, degraded):
        accumulated = []
        for token in tokens:
            accumulated.append(token)
            # Incremental scan: pattern checks only; full syntax validation
            # applies to code completions, not prose chat replies.
            verdict = self.safety.check("".join(accumulated),
                                        validate_syntax=False)
            if not verdict.passed:
                return  # stop streaming; partial answer is discarded
            yield {"token": token, "degraded": degraded}
        reply = "".join(accumulated)
        self.store.append(conversation_id, message)
        self.store.append(conversation_id, reply)
