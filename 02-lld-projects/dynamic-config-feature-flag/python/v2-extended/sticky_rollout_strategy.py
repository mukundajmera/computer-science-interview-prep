"""Sticky percentage rollout for anonymous-then-logged-in traffic
(FOLLOW-UPS.md #4: "Complex Targeting (Sticky Sessions)").

v1's PercentageRolloutStrategy buckets on user_id only, so anonymous
traffic (no user id yet) always falls back to the default. The doc's
answer is a deterministic identifier priority: if logged in, always use
the user id; otherwise use the device id; otherwise the session id. This
strategy implements exactly that priority and reuses v1's cross-language
bucket formula verbatim, so bucketing stays identical to v1 for any
given identifier string.
"""
import hashlib
from typing import Optional, Tuple

from evaluation_context import EvaluationContext
from evaluation_strategy import EvaluationStrategy


class StickyPercentageRolloutStrategy(EvaluationStrategy):
    """Percentage rollout over the first available sticky identifier.

    Identifier priority (FOLLOW-UPS.md #4): context.user_id, then the
    "deviceId" attribute, then the "sessionId" attribute; the first
    non-empty string wins. With no identifier at all, evaluate() returns
    None so the caller falls back to its default. Bucket assignment is
    byte-identical to v1 (SHA-256 of "flag_key:identifier", first 4
    bytes big-endian, mod 100) and matches the Java implementation.

    Time Complexity: O(L) in length of flag_key + identifier (practically O(1)).
    Space Complexity: O(1).
    """

    DEFAULT_IDENTIFIER_ATTRIBUTES: Tuple[str, ...] = ("deviceId", "sessionId")

    def __init__(
        self,
        flag_key: str,
        rollout_percentage: int,
        identifier_attributes: Optional[Tuple[str, ...]] = None,
    ) -> None:
        if not flag_key or not flag_key.strip():
            raise ValueError("flag_key must be non-empty")
        if rollout_percentage < 0 or rollout_percentage > 100:
            raise ValueError("rollout_percentage must be between 0 and 100")
        attributes = (
            tuple(identifier_attributes)
            if identifier_attributes is not None
            else self.DEFAULT_IDENTIFIER_ATTRIBUTES
        )
        for attribute in attributes:
            if not attribute or not attribute.strip():
                raise ValueError("identifier attribute names must be non-empty")
        self._flag_key: str = flag_key
        self._rollout_percentage: int = int(rollout_percentage)
        self._identifier_attributes: Tuple[str, ...] = attributes

    @property
    def flag_key(self) -> str:
        return self._flag_key

    @property
    def rollout_percentage(self) -> int:
        return self._rollout_percentage

    @property
    def identifier_attributes(self) -> Tuple[str, ...]:
        return self._identifier_attributes

    @property
    def strategy_name(self) -> str:
        return "STICKY_PERCENTAGE_ROLLOUT"

    @staticmethod
    def compute_bucket(flag_key: str, identifier: str) -> int:
        """Compute a deterministic bucket in [0, 99]; identical to v1."""
        if flag_key is None or identifier is None:
            raise ValueError("flag_key and identifier cannot be None")
        digest = hashlib.sha256("{}:{}".format(flag_key, identifier).encode("utf-8")).digest()
        unsigned_int = int.from_bytes(digest[:4], byteorder="big", signed=False)
        return unsigned_int % 100

    def resolve_identifier(self, context: Optional[EvaluationContext]) -> Optional[str]:
        """The sticky identifier for this context, or None when anonymous
        with no device/session id: user_id first, then the configured
        attributes in order; the first non-empty string wins."""
        if context is None:
            return None
        if context.user_id:
            return context.user_id
        for attribute in self._identifier_attributes:
            value = context.get_string(attribute)
            if value:
                return value
        return None

    def evaluate(self, context: Optional[EvaluationContext]) -> Optional[bool]:
        identifier = self.resolve_identifier(context)
        if identifier is None:
            return None
        return self.compute_bucket(self._flag_key, identifier) < self._rollout_percentage

    def __eq__(self, other: object) -> bool:
        if not isinstance(other, StickyPercentageRolloutStrategy):
            return NotImplemented
        return (
            self._flag_key == other._flag_key
            and self._rollout_percentage == other._rollout_percentage
            and self._identifier_attributes == other._identifier_attributes
        )

    def __hash__(self) -> int:
        return hash((self._flag_key, self._rollout_percentage, self._identifier_attributes))

    def __repr__(self) -> str:
        return "StickyPercentageRolloutStrategy(flag_key={!r}, rollout_percentage={})".format(
            self._flag_key, self._rollout_percentage
        )
