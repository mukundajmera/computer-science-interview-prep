"""
LLM Evaluation & Benchmark Platform - v3-optimized: judge cost metering.

The smallest in-memory version of the platform in DESIGN.md:

    golden test sets (versioned, split, tenant-private)
        -> LLM-as-a-Judge (position swaps, self-consistency voting)
        -> RAG triad evaluators
        -> ELO tournament
        -> CI/CD quality gate (cost / abstention / uncertainty)

The judge model sits behind a small interface and the bundled judge is
a deterministic fake: no network, no provider SDK, standard library
only, Python 3.8-safe. The fake makes no quality claims; it exists so
registry versioning, bias-mitigation mechanics, RAG triad scoring, ELO
updates and gate decisions are executable and testable offline. Note,
as the design does: position swaps and voting mitigate specific biases
but do not prove correctness. Nothing here calls a real judge model.

Quality gate constants are the design's own:
    MAX_COST_USD = 1.00, UNCERTAINTY_THRESHOLD = 0.7

v3 adds ONE capability over v1: a MeteredJudge. DESIGN says quality gates
state the cost of the evaluation suite and enforce a budget, but v1's
evaluate_quality_gate takes cost_usd from the caller. MeteredJudge wraps
any judge, charges a flat cost_per_call for every score or compare call
(a 5-vote JudgeEngine.score costs 5 calls), raises PlatformError before
the call that would pass budget_usd, and reports the running total for
the gate. The flat price is an assumption; real cost depends on tokens.
Judge calibration is v2 and is not part of this version.
"""

import hashlib
import random
import re
from abc import ABC, abstractmethod
from dataclasses import dataclass, field
from typing import Any, Dict, List, Optional, Tuple

# Quality gate constants (DESIGN.md section 6).
MAX_COST_USD = 1.00
UNCERTAINTY_THRESHOLD = 0.7

ELO_K_FACTOR = 32
ELO_INITIAL = 1500

TRAIN = "train"
VALIDATION = "validation"
TEST = "test"
SPLITS = (TRAIN, VALIDATION, TEST)

_WORD_RE = re.compile(r"[a-z0-9]+")


class PlatformError(Exception):
    """A platform-level failure."""


def hash_for_privacy(tenant_id: str, text: str) -> str:
    """Tenant privacy hashing (DESIGN.md section 6, unchanged)."""
    combined = "%s:%s" % (tenant_id, text)
    return hashlib.sha256(combined.encode("utf-8")).hexdigest()


def calculate_agreement_score(judge_pass_fail: List[bool],
                              human_pass_fail: List[bool]) -> float:
    """Judge/human agreement (DESIGN.md section 6, unchanged)."""
    judge_size = len(judge_pass_fail)
    human_size = len(human_pass_fail)
    if judge_size != human_size or not judge_pass_fail:
        return 0.0
    matches = sum(1 for j, h in zip(judge_pass_fail, human_pass_fail) if j == h)
    return matches / judge_size


# --- 2.1 Golden test set registry --------------------------------------------


@dataclass(frozen=True)
class TestCase:
    """One golden test case; prompts are stored privacy-hashed."""
    id: str
    tenant_id: str
    prompt_hash: str
    expected_output: Optional[str]
    context: Optional[str]
    split: str


@dataclass
class TestSet:
    """An immutably versioned golden dataset."""
    name: str
    version: int
    type: str  # QA, Adversarial, RAG
    cases: List[TestCase] = field(default_factory=list)


class TestSetRegistry:
    """Versioned, tenant-isolated golden test set storage."""

    def __init__(self) -> None:
        self._sets: Dict[Tuple[str, str], TestSet] = {}  # (tenant, name) -> set

    def register(self, tenant_id: str, name: str, type: str,
                 raw_cases: List[Dict[str, Any]]) -> TestSet:
        """
        Creates the next immutable version of a dataset. Raw prompts are
        never stored; only their privacy hashes are (DESIGN 2.1).
        """
        if not tenant_id or not name:
            raise ValueError("tenant_id and name are required")
        if not raw_cases:
            raise ValueError("a test set needs at least one case")
        key = (tenant_id, name)
        previous = self._sets.get(key)
        version = 1 if previous is None else previous.version + 1
        cases = []
        for i, raw in enumerate(raw_cases):
            prompt = raw.get("prompt")
            split = raw.get("split", TEST)
            if not prompt:
                raise ValueError("every case needs a prompt")
            if split not in SPLITS:
                raise ValueError("split must be one of %s" % (SPLITS,))
            cases.append(TestCase(
                id="%s-v%d-%d" % (name, version, i),
                tenant_id=tenant_id,
                prompt_hash=hash_for_privacy(tenant_id, prompt),
                expected_output=raw.get("expected_output"),
                context=raw.get("context"),
                split=split))
        test_set = TestSet(name=name, version=version, type=type, cases=cases)
        self._sets[key] = test_set
        return test_set

    def get(self, tenant_id: str, name: str) -> TestSet:
        test_set = self._sets.get((tenant_id, name))
        if test_set is None:
            raise PlatformError("unknown test set %r for tenant" % name)
        return test_set

    def cases_for_split(self, tenant_id: str, name: str, split: str) -> List[TestCase]:
        return [case for case in self.get(tenant_id, name).cases if case.split == split]


# --- 2.2 LLM-as-a-Judge --------------------------------------------------------


@dataclass
class JudgeVerdict:
    """One judge decision."""
    score: float            # in [0, 1]
    rationale: str
    abstain: bool = False
    confidence: float = 1.0


class JudgeModel(ABC):
    """Judge model interface."""

    @abstractmethod
    def score(self, prompt: str, response: str,
              expected: Optional[str], context: Optional[str]) -> JudgeVerdict:
        """Scores one response for one prompt."""

    @abstractmethod
    def compare(self, prompt: str, response_a: str, response_b: str,
                seed: int) -> str:
        """Picks the winner of a pairwise comparison: 'A' or 'B'."""


class FakeJudgeModel(JudgeModel):
    """
    Deterministic fake judge: word-overlap scoring against the expected
    output (or context when no expected output exists), and overlap-based
    pairwise comparison with a seeded tie-break. Wiring only.
    """

    @staticmethod
    def _overlap(reference: str, text: str) -> float:
        ref_terms = set(_WORD_RE.findall(reference.lower()))
        if not ref_terms:
            return 0.0
        text_terms = set(_WORD_RE.findall(text.lower()))
        return len(ref_terms & text_terms) / len(ref_terms)

    def score(self, prompt: str, response: str,
              expected: Optional[str], context: Optional[str]) -> JudgeVerdict:
        if not response.strip():
            return JudgeVerdict(score=0.0, rationale="empty response",
                                abstain=True, confidence=0.0)
        reference = expected if expected else (context or prompt)
        overlap = self._overlap(reference, response)
        return JudgeVerdict(
            score=overlap,
            rationale="word overlap %.3f with reference" % overlap,
            confidence=1.0 if response.strip() else 0.0)

    def compare(self, prompt: str, response_a: str, response_b: str,
                seed: int) -> str:
        score_a = self._overlap(prompt, response_a)
        score_b = self._overlap(prompt, response_b)
        if score_a > score_b:
            return "A"
        if score_b > score_a:
            return "B"
        return random.Random(seed).choice(["A", "B"])


class JudgeEngine:
    """
    Bias-mitigation mechanics around a judge model (DESIGN 2.2):
    position swapping for pairwise comparisons and self-consistency
    majority voting. These mitigate specific biases; they do not prove
    correctness.
    """

    def __init__(self, judge: JudgeModel, votes: int = 5):
        if votes <= 0 or votes % 2 == 0:
            raise ValueError("votes must be a positive odd number")
        self._judge = judge
        self._votes = votes

    def score(self, prompt: str, response: str,
              expected: Optional[str] = None,
              context: Optional[str] = None) -> JudgeVerdict:
        """Self-consistency: majority vote over N seeded scorings."""
        verdicts = [
            self._judge.score(prompt, response, expected, context)
            for _ in range(self._votes)
        ]
        passing = sum(1 for v in verdicts if v.score >= 0.5)
        majority_pass = passing > self._votes / 2
        abstain = all(v.abstain for v in verdicts)
        avg = sum(v.score for v in verdicts) / len(verdicts)
        return JudgeVerdict(
            score=avg,
            rationale="majority vote %d/%d pass" % (passing, self._votes),
            abstain=abstain,
            confidence=1.0 if majority_pass else avg)

    def compare_with_swap(self, prompt: str, response_a: str,
                          response_b: str, seed: int) -> str:
        """
        Position-swap pairwise comparison: runs the comparison with A
        first and with B first; returns the consistent winner, or 'tie'
        when the two orders disagree.
        """
        first = self._judge.compare(prompt, response_a, response_b, seed)
        second = self._judge.compare(prompt, response_b, response_a, seed)
        second_mapped = {"A": "B", "B": "A"}[second]
        if first == second_mapped:
            return first
        return "tie"


# --- 2.3 RAG triad evaluators ---------------------------------------------------


class RagTriadEvaluator:
    """Context precision, faithfulness and answer relevance (DESIGN 2.3)."""

    def __init__(self, judge: JudgeModel):
        self._judge = judge

    def evaluate(self, query: str, answer: str,
                 contexts: List[str]) -> Dict[str, float]:
        joined_context = " ".join(contexts)
        context_precision = self._judge.score(
            query, joined_context, None, query).score if contexts else 0.0
        faithfulness = self._judge.score(
            query, answer, None, joined_context).score if contexts else 0.0
        answer_relevance = self._judge.score(query, answer, None, query).score
        return {
            "context_precision": context_precision,
            "faithfulness": faithfulness,
            "answer_relevance": answer_relevance,
        }


# --- 2.4 ELO tournament ---------------------------------------------------------


class EloTournament:
    """Live ELO leaderboard over pairwise judged matches (DESIGN 2.4)."""

    def __init__(self) -> None:
        self._ratings: Dict[str, float] = {}
        self._matches: Dict[str, int] = {}

    def rating(self, model_id: str) -> float:
        return self._ratings.get(model_id, float(ELO_INITIAL))

    def matches_played(self, model_id: str) -> int:
        return self._matches.get(model_id, 0)

    def record_match(self, winner_id: str, loser_id: str) -> Tuple[float, float]:
        """Standard ELO update; returns the new (winner, loser) ratings."""
        if winner_id == loser_id:
            raise ValueError("a model cannot play itself")
        ra, rb = self.rating(winner_id), self.rating(loser_id)
        expected_a = 1.0 / (1.0 + 10 ** ((rb - ra) / 400.0))
        new_a = ra + ELO_K_FACTOR * (1.0 - expected_a)
        new_b = rb + ELO_K_FACTOR * (0.0 - (1.0 - expected_a))
        self._ratings[winner_id] = new_a
        self._ratings[loser_id] = new_b
        self._matches[winner_id] = self.matches_played(winner_id) + 1
        self._matches[loser_id] = self.matches_played(loser_id) + 1
        return new_a, new_b

    def leaderboard(self) -> List[Tuple[str, float]]:
        return sorted(self._ratings.items(), key=lambda item: (-item[1], item[0]))


# --- 2.6 CI/CD quality gate -----------------------------------------------------


@dataclass
class GateResult:
    """A quality gate decision."""
    passed: bool
    reason: str
    escalate_to_human: bool = False


def evaluate_quality_gate(cost_usd: float, confidence_score: float,
                          did_abstain: bool) -> GateResult:
    """The release gate (DESIGN.md section 6, structured result)."""
    if cost_usd > MAX_COST_USD:
        return GateResult(passed=False,
                          reason="evaluation cost exceeded budget",
                          escalate_to_human=False)
    if did_abstain:
        return GateResult(passed=False,
                          reason="judge abstained from evaluation",
                          escalate_to_human=True)
    if confidence_score < UNCERTAINTY_THRESHOLD:
        return GateResult(passed=False,
                          reason="high uncertainty detected",
                          escalate_to_human=True)
    return GateResult(passed=True, reason="gate passed")


MICRO_DIGITS = 6
MICRO = 10 ** MICRO_DIGITS
MAX_METERED_USD = 1e12  # keeps cost * MICRO far from float overflow; NaN fails the check


# --- Cost metering around a judge (DESIGN 6: evaluation costs and limits) ----


class MeteredJudge(JudgeModel):
    """Wraps a judge, charging a flat fee per call and refusing calls over budget.

    Costs are compared in whole micro-dollars. cost_per_call and budget_usd
    must be positive and at most 1e12; NaN, infinity and huge values raise
    ValueError. Fees finer than a micro-dollar are not modelled."""

    def __init__(self, judge: JudgeModel, cost_per_call: float = 0.01,
                 budget_usd: float = MAX_COST_USD):
        if not 0 < cost_per_call <= MAX_METERED_USD:
            raise ValueError("cost_per_call must be positive and at most %s" % MAX_METERED_USD)
        if not 0 < budget_usd <= MAX_METERED_USD:
            raise ValueError("budget_usd must be positive and at most %s" % MAX_METERED_USD)
        self._judge = judge
        self.cost_per_call = cost_per_call
        self.budget_usd = budget_usd
        self.calls = 0

    @property
    def cost_usd(self) -> float:
        return round(self.calls * self.cost_per_call, MICRO_DIGITS)

    def _charge(self) -> None:
        # Compared in whole micro-dollars so float noise (0.1 * 3 is
        # 0.30000000000000004) cannot refuse a call that fits the budget.
        spent = round((self.calls + 1) * self.cost_per_call * MICRO)
        if spent > round(self.budget_usd * MICRO):
            raise PlatformError("evaluation budget exhausted")
        self.calls += 1

    def score(self, prompt: str, response: str,
              expected: Optional[str], context: Optional[str]) -> JudgeVerdict:
        self._charge()
        return self._judge.score(prompt, response, expected, context)

    def compare(self, prompt: str, response_a: str, response_b: str,
                seed: int) -> str:
        self._charge()
        return self._judge.compare(prompt, response_a, response_b, seed)

    def gate(self, confidence_score: float, did_abstain: bool) -> GateResult:
        """The release gate, fed with the metered cost."""
        return evaluate_quality_gate(self.cost_usd, confidence_score, did_abstain)
