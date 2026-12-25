"""RiskRule for payment-system (v2-extended)."""

from dataclasses import dataclass
from typing import Iterable, Optional, Set


@dataclass(frozen=True)
class RiskDecision:
    allowed: bool
    reason: str = "OK"


class RiskRule:
    """Evaluates payment requests against amount, currency, and token blocklists."""

    def __init__(
        self,
        max_amount_cents: int = 1_000_000,
        blocked_tokens: Optional[Iterable[str]] = None,
        allowed_currencies: Optional[Iterable[str]] = None,
    ) -> None:
        self.max_amount_cents = max_amount_cents
        self.blocked_tokens: Set[str] = set(blocked_tokens or ())
        self.allowed_currencies: Set[str] = set(
            c.upper() for c in (allowed_currencies or ("USD", "EUR", "GBP"))
        )

    def evaluate(self, amount_cents: int, currency: str, token: str) -> RiskDecision:
        if amount_cents <= 0:
            return RiskDecision(False, "amount must be positive")
        if amount_cents > self.max_amount_cents:
            return RiskDecision(False, "amount exceeds risk limit")
        if currency.upper() not in self.allowed_currencies:
            return RiskDecision(False, f"unsupported currency: {currency}")
        if token in self.blocked_tokens:
            return RiskDecision(False, "token is blocked")
        return RiskDecision(True, "OK")

    def describe(self) -> str:
        return f"RiskRule:max_amount_cents={self.max_amount_cents}"
