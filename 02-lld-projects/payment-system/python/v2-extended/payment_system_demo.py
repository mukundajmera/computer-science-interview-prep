"""Demo entry point for payment-system (v2-extended)."""

from payment_orchestrator import PaymentRequest
from payment_service import PaymentService


def main() -> None:
    service = PaymentService()
    ok_resp = service.process_payment(PaymentRequest("idem-1", 1000, "USD", "tok_1"))
    pending_resp = service.process_payment(PaymentRequest("idem-2", 3000, "USD", "tok_2"))
    service.handle_webhook(pending_resp["transaction_id"], "COMPLETED")
    print("OK response:", ok_resp)
    print("Pending response:", pending_resp)
    print(service.describe())


if __name__ == "__main__":
    main()
