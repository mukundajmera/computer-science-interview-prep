"""v2-extended: the multi-tenant platform services from DESIGN.md.

v1 supplies encrypted sessions, per-tenant rate limiting, and streaming.
v2 adds the design's platform layer: the four-level configuration
hierarchy with prompt versioning and rollback, the two-layer policy
engine (mandatory platform checks, then configurable tenant checks,
then output checks), tier-based model routing with health fallback,
and real-time usage tracking with daily/monthly budget enforcement.

Models and classifiers sit behind ABCs with deterministic fakes. No
network, no SDK, no wall-clock behaviour; budgets run on caller-supplied
day/month keys.
"""

import re
from abc import ABC, abstractmethod
from typing import Any, Dict, Iterator, List, Optional

# Constants from DESIGN.md (verbatim values).
TOXICITY_PLATFORM_FLOOR = 0.3   # "Toxicity threshold: 0.3 (hard floor)"
CONFIG_CACHE_TTL_SECONDS = 300  # "Redis cache (TTL: 5 min)"
TIER_BASIC = "basic"
TIER_PRO = "pro"
TIER_ENTERPRISE = "enterprise"
# "Basic -> GPT-4o-mini, Pro -> GPT-4o, Enterprise -> tenant.model_config"
TIER_MODELS = {TIER_BASIC: "gpt-4o-mini", TIER_PRO: "gpt-4o"}

# Platform-layer blocked patterns (mandatory, all tenants, section 4).
_PLATFORM_INJECTION = (
    re.compile(r"(?i)ignore\s+(all\s+)?previous\s+instructions"),
    re.compile(r"(?i)reveal\s+(your\s+)?system\s+prompt"),
)
_PLATFORM_ILLEGAL = (
    re.compile(r"(?i)\billegal-content-marker\b"),  # classifier stand-in
)
_PII_PATTERNS = (
    re.compile(r"\b\d{3}-\d{2}-\d{4}\b"),
    re.compile(r"\b\d{4}[- ]?\d{4}[- ]?\d{4}[- ]?\d{4}\b"),  # card
)


class Verdict(object):
    def __init__(self, allowed, reason="", layer=""):
        self.allowed = allowed
        self.reason = reason
        self.layer = layer


class ToxicityScorer(ABC):
    """ML classifier stand-in (DESIGN.md section 4)."""

    @abstractmethod
    def score(self, text):
        # type: (str) -> float
        """Return a toxicity score in [0.0, 1.0]."""


class FakeToxicityScorer(ToxicityScorer):
    """Deterministic scorer: scripted peaks per substring."""

    def __init__(self, scores_by_substring=None, default=0.0):
        self._map = dict(scores_by_substring or {})
        self._default = default
        self.calls = 0

    def score(self, text):
        self.calls += 1
        for substring, value in self._map.items():
            if substring in text:
                return value
        return self._default


class TenantPolicy(object):
    """Tenant-layer configurable checks (DESIGN.md section 4)."""

    def __init__(self, blocked_topics=(), blocked_phrases=(),
                 toxicity_threshold=None, pii_redaction=False,
                 max_response_tokens=None):
        self.blocked_topics = tuple(blocked_topics)
        self.blocked_phrases = tuple(blocked_phrases)
        self.toxicity_threshold = toxicity_threshold  # e.g. 0.1 (stricter)
        self.pii_redaction = pii_redaction
        self.max_response_tokens = max_response_tokens


class PolicyEngine(object):
    """Platform checks -> tenant checks -> model -> output checks."""

    def __init__(self, scorer):
        self.scorer = scorer

    def evaluate_input(self, text, tenant_policy):
        # Platform layer: cannot be disabled.
        for pattern in _PLATFORM_INJECTION:
            if pattern.search(text):
                return Verdict(False, "prompt injection", "platform")
        for pattern in _PLATFORM_ILLEGAL:
            if pattern.search(text):
                return Verdict(False, "illegal content", "platform")
        floor = TOXICITY_PLATFORM_FLOOR
        if self.scorer.score(text) >= floor:
            return Verdict(False, "toxicity above platform floor",
                           "platform")
        # Tenant layer: configurable.
        lowered = text.lower()
        for topic in tenant_policy.blocked_topics:
            if topic.lower() in lowered:
                return Verdict(False, "blocked topic: %s" % topic, "tenant")
        for phrase in tenant_policy.blocked_phrases:
            if phrase.lower() in lowered:
                return Verdict(False, "blocked phrase", "tenant")
        if tenant_policy.toxicity_threshold is not None and \
                self.scorer.score(text) >= tenant_policy.toxicity_threshold:
            return Verdict(False, "toxicity above tenant threshold",
                           "tenant")
        return Verdict(True)

    def evaluate_output(self, text, tenant_policy):
        verdict = self.evaluate_input(text, tenant_policy)
        if not verdict.allowed:
            return verdict
        # Platform rule: "No PII generation (SSN, credit cards)". Tenants
        # with the redaction toggle strip it instead of blocking.
        if not tenant_policy.pii_redaction:
            for pattern in _PII_PATTERNS:
                if pattern.search(text):
                    return Verdict(False, "PII in generated output",
                                   "platform")
        return Verdict(True)

    def redact_pii(self, text):
        for pattern in _PII_PATTERNS:
            text = pattern.sub("<redacted>", text)
        return text


class PromptVersionStore(object):
    """DESIGN.md section 3: every change is a version; rollback = activate."""

    def __init__(self):
        self._versions = {}  # tenant_id -> [prompt strings, v1..vN]
        self._active = {}    # tenant_id -> version int

    def create_version(self, tenant_id, system_prompt):
        versions = self._versions.setdefault(tenant_id, [])
        versions.append(system_prompt)
        version = len(versions)
        self._active[tenant_id] = version
        return version

    def set_active(self, tenant_id, version):
        versions = self._versions.get(tenant_id, [])
        if not 1 <= version <= len(versions):
            raise KeyError("no version %d for tenant %s"
                           % (version, tenant_id))
        self._active[tenant_id] = version

    def active_prompt(self, tenant_id):
        versions = self._versions.get(tenant_id, [])
        if not versions:
            raise KeyError("no prompt versions for tenant %s" % tenant_id)
        return versions[self._active[tenant_id] - 1]

    def active_version(self, tenant_id):
        return self._active.get(tenant_id)


# Four-level configuration hierarchy (DESIGN.md section 3).
PLATFORM_DEFAULTS = {
    "max_response_tokens": 4096,
    "temperature": 0.7,
    "pii_redaction": False,
}
TIER_DEFAULTS = {
    TIER_BASIC: {"max_response_tokens": 512},
    TIER_PRO: {"max_response_tokens": 2048},
    TIER_ENTERPRISE: {},
}


def resolve_config(tier, tenant_overrides=None, runtime_overrides=None):
    """Platform < tier < tenant < runtime (later levels win)."""
    config = dict(PLATFORM_DEFAULTS)
    config.update(TIER_DEFAULTS.get(tier, {}))
    config.update(tenant_overrides or {})
    config.update(runtime_overrides or {})
    return config


class LlmModel(ABC):
    name = ""

    @abstractmethod
    def stream(self, prompt, max_tokens, temperature):
        # type: (str, int, float) -> Iterator[str]
        """Return a token iterator (raises eagerly when unhealthy)."""


class FakeLlmModel(LlmModel):
    def __init__(self, name, tokens=("Hello", " from", " the", " model."),
                 healthy=True):
        self.name = name
        self.tokens = tuple(tokens)
        self.healthy = healthy
        self.calls = 0

    def stream(self, prompt, max_tokens, temperature):
        if not self.healthy:
            raise RuntimeError("%s unhealthy" % self.name)
        self.calls += 1
        return iter(self.tokens[:max_tokens])


class ModelRouter(object):
    """DESIGN.md section 6: tier -> model, unhealthy -> fallback (tier - 1)."""

    _FALLBACK_TIER = {TIER_ENTERPRISE: TIER_PRO, TIER_PRO: TIER_BASIC}

    def __init__(self, models):
        self.models = dict(models)  # name -> LlmModel

    def route(self, tier, tenant_model=None):
        if tier == TIER_ENTERPRISE and tenant_model:
            name = tenant_model
            fallback_tier = TIER_PRO
        else:
            name = TIER_MODELS.get(tier, TIER_MODELS[TIER_BASIC])
            fallback_tier = self._FALLBACK_TIER.get(tier)
        model = self.models.get(name)
        if model is not None and model.healthy:
            return model
        if fallback_tier is not None:
            fallback = self.models.get(TIER_MODELS[fallback_tier])
            if fallback is not None and fallback.healthy:
                return fallback
        # Last resort: any healthy model.
        for candidate in self.models.values():
            if candidate.healthy:
                return candidate
        raise RuntimeError("no healthy model available")


class UsageTracker(object):
    """Real-time counters + budget enforcement (DESIGN.md section 5)."""

    def __init__(self):
        self.daily = {}    # (tenant, day) -> tokens
        self.monthly = {}  # (tenant, month) -> tokens
        self.records = []  # (tenant, model, tokens) for billing rollup

    def over_budget(self, tenant_id, day, month,
                    daily_limit=None, monthly_limit=None,
                    estimated_tokens=0):
        # DESIGN.md: "Before inference: estimate input tokens (for budget
        # check)" - the estimate counts against the budget up front.
        projected_daily = self.daily.get((tenant_id, day), 0) \
            + estimated_tokens
        projected_monthly = self.monthly.get((tenant_id, month), 0) \
            + estimated_tokens
        if daily_limit is not None and projected_daily > daily_limit:
            return True
        if monthly_limit is not None and projected_monthly > monthly_limit:
            return True
        return False

    def record(self, tenant_id, model_name, tokens, day, month):
        self.daily[(tenant_id, day)] = \
            self.daily.get((tenant_id, day), 0) + tokens
        self.monthly[(tenant_id, month)] = \
            self.monthly.get((tenant_id, month), 0) + tokens
        self.records.append((tenant_id, model_name, tokens))

    def cost_by_tenant(self, rates):
        # Billing rollup: tokens x model_rate; rates supplied by the caller.
        totals = {}
        for tenant, model, tokens in self.records:
            totals[tenant] = totals.get(tenant, 0.0) \
                + tokens * rates.get(model, 0.0)
        return totals


class ChatServiceV2(object):
    """Orchestrates the DESIGN.md section 2 chat message flow."""

    def __init__(self, policy_engine, router, usage, prompts):
        self.policy_engine = policy_engine
        self.router = router
        self.usage = usage
        self.prompts = prompts

    def chat(self, tenant_id, tier, message, tenant_policy,
             tenant_model=None, daily_limit=None, monthly_limit=None,
             day="2024-01-15", month="2024-01", runtime_overrides=None):
        estimated_input = len(message.split())  # word count, as in v1
        if self.usage.over_budget(tenant_id, day, month,
                                  daily_limit, monthly_limit,
                                  estimated_tokens=estimated_input):
            yield {"type": "error", "status": 429,
                   "content": "budget exceeded"}
            return
        verdict = self.policy_engine.evaluate_input(message, tenant_policy)
        if not verdict.allowed:
            yield {"type": "error", "layer": verdict.layer,
                   "content": verdict.reason}
            return
        config = resolve_config(tier, runtime_overrides=runtime_overrides)
        model = self.router.route(tier, tenant_model)
        system_prompt = self.prompts.active_prompt(tenant_id)
        prompt = "System: %s\nuser: %s" % (system_prompt, message)
        cap = tenant_policy.max_response_tokens or \
            config["max_response_tokens"]
        answer_parts = []
        for token in model.stream(prompt, cap, config["temperature"]):
            answer_parts.append(token)
            candidate = "".join(answer_parts)
            out = self.policy_engine.evaluate_output(candidate,
                                                     tenant_policy)
            if not out.allowed:
                yield {"type": "error", "layer": out.layer,
                       "content": out.reason}
                return
            yield {"type": "chunk", "content": token}
        answer = "".join(answer_parts)
        if tenant_policy.pii_redaction:
            answer = self.policy_engine.redact_pii(answer)
        self.usage.record(tenant_id, model.name,
                          len(answer_parts), day, month)
        yield {"type": "done", "answer": answer, "model": model.name,
               "tokens": len(answer_parts)}
