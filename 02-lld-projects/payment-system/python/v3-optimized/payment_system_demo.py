"""Demo entry point for payment-system (v3-optimized)."""

from dispute_manager import DisputeManager
from ledger_service import LedgerService
from outbox_publisher import OutboxPublisher
from payment_service import PaymentRequest, PaymentService
from token_vault import TokenVault


def main() -> None:
    vault = TokenVault()
    service = PaymentService()
    ledger = LedgerService()
    outbox = OutboxPublisher()
    disputes = DisputeManager()

    token = vault.tokenize("4111111111114242")
    resp = service.process_payment(PaymentRequest("idem-v3-1", 1500, "USD", token))
    tx_id = resp["transaction_id"]

    ledger.record_transfer(tx_id, "buyer_acct", "merchant_acct", 1500, "USD")
    outbox.enqueue("evt_1", "payment.completed", {"tx_id": tx_id, "amount": 1500})
    published = outbox.publish_pending(lambda evt: print("Published:", evt.topic, evt.payload))
    disp = disputes.open_dispute(tx_id, "unrecognized_charge", 1500)
    disputes.resolve_dispute(disp.dispute_id, merchant_won=True)

    print("Published count:", published, "Balanced:", ledger.is_balanced())
    print(service.describe(), vault.describe(), ledger.describe(), outbox.describe(), disputes.describe())


if __name__ == "__main__":
    main()
