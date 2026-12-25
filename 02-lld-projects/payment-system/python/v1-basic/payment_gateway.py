"""PaymentGateway for payment-system (v1-basic)."""

from typing import Tuple

from payment_request import PaymentRequest


class PaymentGateway:
    """Simulated external payment gateway adapter."""

    def __init__(self, gateway_name: str = "DefaultGateway") -> None:
        self.id = "PaymentGateway"
        self.gateway_name = gateway_name
        self._seq = 0

    def charge(self, request: PaymentRequest) -> Tuple[bool, str]:
        if request.money.amount_cents <= 0 or not request.payment_method.is_valid():
            return False, ""
        if request.payment_method.token == "tok_fail":
            return False, ""
        self._seq += 1
        return True, f"gw_ref_{self._seq}"

    def describe(self) -> str:
        return f"PaymentGateway:{self.id}"
