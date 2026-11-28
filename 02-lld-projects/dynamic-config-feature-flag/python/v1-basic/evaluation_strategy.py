"""Evaluation strategy implementations for dynamic-config-feature-flag v1-basic."""

from abc import ABC, abstractmethod
import hashlib
from typing import Collection, FrozenSet, Optional

from evaluation_context import EvaluationContext
from rule_engine import Condition, RuleEngine


class EvaluationStrategy(ABC):
    """Strategy interface for evaluating a feature flag against an EvaluationContext.

    Implementations must be immutable so ConfigurationStore can swap flag references
    atomically without locking concurrent readers.
    """

    @abstractmethod
    def evaluate(self, context: Optional[EvaluationContext]) -> Optional[bool]:
        """Return True/False when evaluation succeeds, or None to fall back to default."""

    @property
    @abstractmethod
    def strategy_name(self) -> str:
        """Short identifier for this strategy type."""


class BooleanStrategy(EvaluationStrategy):
    """Simple ON/OFF toggle strategy.

    Time Complexity: O(1). Space Complexity: O(1).
    """

    def __init__(self, enabled: bool) -> None:
        self._enabled: bool = bool(enabled)

    @property
    def enabled(self) -> bool:
        return self._enabled

    @property
    def strategy_name(self) -> str:
        return "BOOLEAN"

    def evaluate(self, context: Optional[EvaluationContext]) -> Optional[bool]:
        return self._enabled

    def __eq__(self, other: object) -> bool:
        if not isinstance(other, BooleanStrategy):
            return NotImplemented
        return self._enabled == other._enabled

    def __hash__(self) -> int:
        return hash(self._enabled)

    def __repr__(self) -> str:
        return "BooleanStrategy(enabled={!r})".format(self._enabled)


class AllowlistStrategy(EvaluationStrategy):
    """Targeting strategy enabling a feature only for an explicit set of user IDs.

    Time Complexity: O(1) average per evaluation.
    Space Complexity: O(u) where u is the number of allowlisted users.
    """

    def __init__(self, allowed_user_ids: Collection[str]) -> None:
        if allowed_user_ids is None:
            raise ValueError("allowed_user_ids cannot be None")
        self._allowed_user_ids: FrozenSet[str] = frozenset(allowed_user_ids)

    @property
    def allowed_user_ids(self) -> FrozenSet[str]:
        return self._allowed_user_ids

    @property
    def strategy_name(self) -> str:
        return "ALLOWLIST"

    def evaluate(self, context: Optional[EvaluationContext]) -> Optional[bool]:
        if context is None or context.user_id is None:
            return None
        return context.user_id in self._allowed_user_ids

    def __eq__(self, other: object) -> bool:
        if not isinstance(other, AllowlistStrategy):
            return NotImplemented
        return self._allowed_user_ids == other._allowed_user_ids

    def __hash__(self) -> int:
        return hash(self._allowed_user_ids)

    def __repr__(self) -> str:
        return "AllowlistStrategy(size={})".format(len(self._allowed_user_ids))


class PercentageRolloutStrategy(EvaluationStrategy):
    """Deterministic percentage rollout strategy backed by SHA-256 hashing.

    Bucket assignment matches the Java implementation identically:
        bucket = int.from_bytes(SHA-256(f"{flag_key}:{user_id}")[:4], "big", signed=False) % 100
    A user is enabled when bucket < rollout_percentage.

    Time Complexity: O(L) in length of flag_key + user_id (practically O(1)).
    Space Complexity: O(1).
    """

    def __init__(self, flag_key: str, rollout_percentage: int) -> None:
        if not flag_key or not flag_key.strip():
            raise ValueError("flag_key must be non-empty")
        if rollout_percentage < 0 or rollout_percentage > 100:
            raise ValueError("rollout_percentage must be between 0 and 100")
        self._flag_key: str = flag_key
        self._rollout_percentage: int = int(rollout_percentage)

    @property
    def flag_key(self) -> str:
        return self._flag_key

    @property
    def rollout_percentage(self) -> int:
        return self._rollout_percentage

    @property
    def strategy_name(self) -> str:
        return "PERCENTAGE_ROLLOUT"

    @staticmethod
    def compute_bucket(flag_key: str, user_id: str) -> int:
        """Compute a deterministic bucket in [0, 99] from SHA-256 of flag_key:user_id."""
        if flag_key is None or user_id is None:
            raise ValueError("flag_key and user_id cannot be None")
        digest = hashlib.sha256("{}:{}".format(flag_key, user_id).encode("utf-8")).digest()
        unsigned_int = int.from_bytes(digest[:4], byteorder="big", signed=False)
        return unsigned_int % 100

    def evaluate(self, context: Optional[EvaluationContext]) -> Optional[bool]:
        if context is None or context.user_id is None:
            return None
        return self.compute_bucket(self._flag_key, context.user_id) < self._rollout_percentage

    def __eq__(self, other: object) -> bool:
        if not isinstance(other, PercentageRolloutStrategy):
            return NotImplemented
        return (
            self._flag_key == other._flag_key
            and self._rollout_percentage == other._rollout_percentage
        )

    def __hash__(self) -> int:
        return hash((self._flag_key, self._rollout_percentage))

    def __repr__(self) -> str:
        return "PercentageRolloutStrategy(flag_key={!r}, rollout_percentage={})".format(
            self._flag_key, self._rollout_percentage
        )


class RuleBasedStrategy(EvaluationStrategy):
    """Strategy delegating evaluation to a RuleEngine using a composite Condition.

    Time Complexity: O(n) in condition node count (short-circuited).
    Space Complexity: O(d) in condition tree depth.
    """

    def __init__(
        self,
        condition: Condition,
        rule_engine: Optional[RuleEngine] = None,
    ) -> None:
        if condition is None:
            raise ValueError("condition cannot be None")
        self._condition: Condition = condition
        self._rule_engine: RuleEngine = rule_engine if rule_engine is not None else RuleEngine()

    @property
    def condition(self) -> Condition:
        return self._condition

    @property
    def strategy_name(self) -> str:
        return "RULE_BASED"

    def evaluate(self, context: Optional[EvaluationContext]) -> Optional[bool]:
        if context is None:
            return None
        return self._rule_engine.evaluate(self._condition, context)

    def __eq__(self, other: object) -> bool:
        if not isinstance(other, RuleBasedStrategy):
            return NotImplemented
        return self._condition == other._condition

    def __hash__(self) -> int:
        return hash(self._condition)

    def __repr__(self) -> str:
        return "RuleBasedStrategy(condition={!r})".format(self._condition)
