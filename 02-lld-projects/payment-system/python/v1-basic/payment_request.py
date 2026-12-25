"""PaymentRequest for payment-system (v1-basic)."""

from typing import Optional

from money import Money
from payment_method import PaymentMethod


class PaymentRequest:
    """Represents a client payment intent."""

    def __init__(
        self,
        request_id: str = "req_default",
        money: Optional[Money] = None,
        payment_method: Optional[PaymentMethod] = None,
        idempotency_key: str = "idem_default",
    ) -> None:
        self.id = "PaymentRequest"
        self.request_id = request_id
        self.money = money or Money(0, "USD")
        self.payment_method = payment_method or PaymentMethod()
        self.idempotency_key = idempotency_key

    def describe(self) -> str:
        return f"PaymentRequest:{self.id}"
