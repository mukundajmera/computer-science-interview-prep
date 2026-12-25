"""Demo entry point for payment-system (v1-basic)."""

from money import Money
from payment_method import PaymentMethod
from payment_request import PaymentRequest
from payment_service import PaymentService


def main() -> None:
    service = PaymentService()
    req = PaymentRequest(
        request_id="req_1",
        money=Money(2500, "USD"),
        payment_method=PaymentMethod("pm_1", "CARD", "tok_visa"),
        idempotency_key="idem_1",
    )
    record = service.process_payment(req)
    print(f"Transaction {record.tx_id}: {record.status.value} (ref={record.gateway_ref})")
    print(service.describe())


if __name__ == "__main__":
    main()
