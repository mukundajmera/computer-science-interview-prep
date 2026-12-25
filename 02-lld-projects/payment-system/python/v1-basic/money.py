"""Money value object for payment-system (v1-basic)."""


class Money:
    """Represents a monetary amount in the smallest currency unit (e.g. cents)."""

    def __init__(self, amount_cents: int = 0, currency: str = "USD") -> None:
        if amount_cents < 0:
            raise ValueError("amount_cents must be non-negative")
        if not currency or len(currency) != 3:
            raise ValueError("currency must be a 3-letter ISO code")
        self.id = "Money"
        self.amount_cents = amount_cents
        self.currency = currency.upper()

    def add(self, other: "Money") -> "Money":
        if self.currency != other.currency:
            raise ValueError(f"Currency mismatch: {self.currency} vs {other.currency}")
        return Money(self.amount_cents + other.amount_cents, self.currency)

    def describe(self) -> str:
        return f"Money:{self.id}"
