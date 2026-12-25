"""LedgerEntry for payment-system (v3-optimized)."""

from dataclasses import dataclass


@dataclass(frozen=True)
class LedgerEntry:
    """Immutable double-entry ledger line item."""

    entry_id: str
    tx_id: str
    account: str
    direction: str
    amount_cents: int
    currency: str = "USD"

    def __post_init__(self) -> None:
        if self.direction not in ("DEBIT", "CREDIT"):
            raise ValueError(f"Invalid ledger direction: {self.direction}")
        if self.amount_cents <= 0:
            raise ValueError("amount_cents must be positive")

    def describe(self) -> str:
        return (
            f"LedgerEntry:{self.entry_id}:{self.tx_id}:"
            f"{self.account}:{self.direction}:{self.amount_cents}{self.currency}"
        )
