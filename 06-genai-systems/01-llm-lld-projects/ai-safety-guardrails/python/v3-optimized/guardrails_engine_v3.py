"""v3-optimized guardrails engine: bounded result caching with telemetry.

The project's Version Roadmap (PROBLEM.md) names v3 as "Caching, semantic
similarity stubs, detailed tracing and telemetry". This track implements
the caching and telemetry parts with no external libraries:

- **Per-guardrail result caching.** Guardrail evaluation is deterministic
  for a (guardrail, text, context-fingerprint) triple, so results are
  memoized. Caching per guardrail rather than per pipeline keeps composed
  pipelines correct: a REDACT from an early guardrail changes the text
  the next guardrail sees, and each stage's cache key is the text it
  actually received.
- **Bounded memory.** The cache is an LRU with a hard capacity; the
  least-recently-used entries are evicted, so memory stays bounded no
  matter how many distinct texts flow through.
- **Tracing and telemetry.** The engine counts evaluations (cache
  misses), hits and evictions per guardrail, so the measurable effect of
  the cache is observable in operation counts rather than wall time.

v1 and v2 are untouched. Semantics (action precedence, BLOCK short-circuit,
REDACT composition) are the v1 pipeline's, unchanged.
"""

import importlib.util
import os
import sys
from collections import OrderedDict

# Share one v1 module instance with any test/app that already loaded it,
# so the GuardrailAction enum identity is unique across the process.
_v1 = sys.modules.get("guardrails_engine_v1")
if _v1 is None:
    _module_path = os.path.abspath(os.path.join(
        os.path.dirname(__file__), '..', 'v1-basic', 'guardrails_engine.py'))
    _spec = importlib.util.spec_from_file_location("guardrails_engine_v1", _module_path)
    _v1 = importlib.util.module_from_spec(_spec)
    sys.modules["guardrails_engine_v1"] = _v1
    _spec.loader.exec_module(_v1)

GuardrailAction = _v1.GuardrailAction
ValidationContext = _v1.ValidationContext
GuardrailResult = _v1.GuardrailResult
Guardrail = _v1.Guardrail
PIIRedactor = _v1.PIIRedactor
PromptInjectionDetector = _v1.PromptInjectionDetector
ToxicityClassifierStub = _v1.ToxicityClassifierStub
HallucinationGroundingChecker = _v1.HallucinationGroundingChecker


def _context_fingerprint(context: ValidationContext):
    """The part of the context that can change a guardrail's verdict."""
    metadata = context.metadata or {}
    return (context.tenant_id, context.source_context,
            tuple(sorted((str(k), str(v)) for k, v in metadata.items())))


class GuardrailTelemetry:
    """Operation counters: evaluations are real guardrail runs (misses)."""

    def __init__(self):
        self.evaluations = 0
        self.hits = 0
        self.evictions = 0

    def snapshot(self):
        return {"evaluations": self.evaluations, "hits": self.hits,
                "evictions": self.evictions}


class CachedGuardrailsEngine:
    """v1 pipeline semantics plus a bounded LRU result cache per guardrail."""

    def __init__(self, cache_capacity: int = 1024):
        if cache_capacity < 1:
            raise ValueError("cache_capacity must be >= 1")
        self.pre_guardrails = []
        self.post_guardrails = []
        self.cache_capacity = cache_capacity
        self._cache = OrderedDict()  # (guardrail name, text, fingerprint) -> GuardrailResult
        self._telemetry = {}         # guardrail name -> GuardrailTelemetry

    def add_pre_guardrail(self, guardrail):
        self.pre_guardrails.append(guardrail)
        self._telemetry.setdefault(guardrail.name, GuardrailTelemetry())

    def add_post_guardrail(self, guardrail):
        self.post_guardrails.append(guardrail)
        self._telemetry.setdefault(guardrail.name, GuardrailTelemetry())

    def telemetry(self):
        return {name: t.snapshot() for name, t in self._telemetry.items()}

    def cache_size(self):
        return len(self._cache)

    def _evaluate_cached(self, guardrail, text, context, fingerprint):
        key = (guardrail.name, text, fingerprint)
        telemetry = self._telemetry[guardrail.name]
        if key in self._cache:
            self._cache.move_to_end(key)
            telemetry.hits += 1
            return self._cache[key]
        result = guardrail.evaluate(text, context)
        telemetry.evaluations += 1
        self._cache[key] = result
        if len(self._cache) > self.cache_capacity:
            self._cache.popitem(last=False)
            telemetry.evictions += 1
        return result

    def _run_pipeline(self, guardrails, text, context, passed_reason):
        fingerprint = _context_fingerprint(context)
        current_text = text
        final_action = GuardrailAction.ALLOW
        for guardrail in guardrails:
            result = self._evaluate_cached(guardrail, current_text, context, fingerprint)
            if result.action == GuardrailAction.BLOCK:
                return result
            elif result.action == GuardrailAction.REDACT:
                final_action = GuardrailAction.REDACT
                current_text = result.text
        return GuardrailResult(final_action, current_text, passed_reason)

    def validate_input(self, text: str, context: ValidationContext) -> GuardrailResult:
        if not text:
            return GuardrailResult(GuardrailAction.BLOCK, "", "Empty input provided.")
        return self._run_pipeline(self.pre_guardrails, text, context, "Input validation passed.")

    def validate_output(self, text: str, context: ValidationContext) -> GuardrailResult:
        return self._run_pipeline(self.post_guardrails, text, context, "Output validation passed.")

    def validate_input_batch(self, texts, context: ValidationContext):
        """Batch API: repeated texts in the batch cost one evaluation each."""
        return [self.validate_input(text, context) for text in texts]
