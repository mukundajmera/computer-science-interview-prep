"""PaymentMethod for payment-system (v1-basic)."""


class PaymentMethod:
    """Represents a tokenized payment instrument."""

    def __init__(
        self,
        method_id: str = "pm_default",
        method_type: str = "CARD",
        token: str = "tok_default",
    ) -> None:
        self.id = "PaymentMethod"
        self.method_id = method_id
        self.method_type = method_type
        self.token = token

    def is_valid(self) -> bool:
        return bool(self.method_id and self.method_type and self.token)

    def describe(self) -> str:
        return f"PaymentMethod:{self.id}"
