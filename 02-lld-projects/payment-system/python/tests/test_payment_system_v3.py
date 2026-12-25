import unittest
import sys
import os

# Add v3-optimized to sys.path
_V3_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), '../v3-optimized'))
if _V3_DIR not in sys.path:
    sys.path.insert(0, _V3_DIR)
for _mod in (
    "payment_service",
    "ledger_entry",
    "ledger_service",
    "outbox_publisher",
    "dispute_manager",
    "token_vault",
):
    sys.modules.pop(_mod, None)

from dispute_manager import DisputeManager
from ledger_service import LedgerService
from outbox_publisher import OutboxPublisher
from payment_service import PaymentService, PaymentRequest, TransactionState
from token_vault import TokenVault

class TestV3(unittest.TestCase):
    def setUp(self):
        self.service = PaymentService()

    def test_v3_sanity(self) -> None:
        self.assertIsNotNone("ok")

    def test_idempotency_key_repeat(self):
        req = PaymentRequest("uuid-123", 1000, "USD", "tok_1")
        resp1 = self.service.process_payment(req)
        self.assertEqual(resp1["status"], "SUCCESS")
        
        # Second identical request should return the same response
        resp2 = self.service.process_payment(req)
        self.assertEqual(resp2, resp1)
        
        # Check that only one transaction was created
        self.assertEqual(len(self.service.transactions), 1)

    def test_idempotency_key_payload_mismatch(self):
        req1 = PaymentRequest("uuid-456", 1000, "USD", "tok_1")
        self.service.process_payment(req1)
        
        req2 = PaymentRequest("uuid-456", 2000, "USD", "tok_1")
        with self.assertRaises(ValueError):
            self.service.process_payment(req2)

    def test_gateway_timeout_and_webhook_reconciliation(self):
        # 3000 causes timeout
        req = PaymentRequest("uuid-789", 3000, "USD", "tok_2")
        resp = self.service.process_payment(req)
        self.assertEqual(resp["status"], "PENDING")
        tx_id = resp["transaction_id"]
        
        self.assertEqual(self.service.transactions[tx_id].state, TransactionState.GATEWAY_PENDING)
        
        # Webhook arrives
        self.service.handle_webhook(tx_id, "COMPLETED")
        self.assertEqual(self.service.transactions[tx_id].state, TransactionState.COMPLETED)
        
        # Duplicate webhook arrives
        self.service.handle_webhook(tx_id, "DECLINED")
        # Should remain COMPLETED
        self.assertEqual(self.service.transactions[tx_id].state, TransactionState.COMPLETED)

    def test_gateway_declined(self):
        # 2000 causes declined
        req = PaymentRequest("uuid-999", 2000, "USD", "tok_3")
        resp = self.service.process_payment(req)
        self.assertEqual(resp["status"], "DECLINED")
        tx_id = resp["transaction_id"]
        
        self.assertEqual(self.service.transactions[tx_id].state, TransactionState.DECLINED)

    def test_rollback_fixture(self):
        # 4000 causes exception
        req = PaymentRequest("uuid-rollback", 4000, "USD", "tok_rollback")
        resp = self.service.process_payment(req)
        self.assertEqual(resp["status"], "FAILED")
        tx_id = resp["transaction_id"]
        
        self.assertEqual(self.service.transactions[tx_id].state, TransactionState.FAILED)
        
        # Webhook arriving late for FAILED should be ignored
        self.service.handle_webhook(tx_id, "COMPLETED")
        self.assertEqual(self.service.transactions[tx_id].state, TransactionState.FAILED)

    def test_out_of_order_webhook_delivery(self):
        req = PaymentRequest("uuid-ooo", 3000, "USD", "tok_ooo")
        resp = self.service.process_payment(req)
        self.assertEqual(resp["status"], "PENDING")
        tx_id = resp["transaction_id"]

        self.service.handle_webhook(tx_id, "COMPLETED")
        self.assertEqual(self.service.transactions[tx_id].state, TransactionState.COMPLETED)
        
        self.service.handle_webhook(tx_id, "DECLINED")
        self.assertEqual(self.service.transactions[tx_id].state, TransactionState.COMPLETED)

    def test_v3_ledger_outbox_dispute_and_vault(self):
        vault = TokenVault()
        token = vault.tokenize("4111-1111-1111-4242")
        self.assertEqual(vault.get_last4(token), "4242")
        self.assertTrue(vault.is_active(token))
        self.assertTrue(vault.revoke(token))
        self.assertFalse(vault.is_active(token))

        ledger = LedgerService()
        ledger.record_transfer("tx_1", "buyer", "merchant", 1500, "USD")
        self.assertTrue(ledger.is_balanced())
        self.assertEqual(ledger.get_balance("buyer"), -1500)
        self.assertEqual(ledger.get_balance("merchant"), 1500)

        outbox = OutboxPublisher()
        self.assertTrue(outbox.enqueue("evt_1", "payment.completed", {"tx_id": "tx_1"}))
        self.assertFalse(outbox.enqueue("evt_1", "payment.completed", {"tx_id": "tx_1"}))
        seen = []
        self.assertEqual(outbox.publish_pending(lambda e: seen.append(e.event_id)), 1)
        self.assertEqual(seen, ["evt_1"])
        self.assertEqual(outbox.pending_count(), 0)
        self.assertEqual(outbox.published_count(), 1)

        disputes = DisputeManager()
        disp = disputes.open_dispute("tx_1", "fraud", 1500)
        self.assertEqual(disp.status, "OPEN")
        disputes.resolve_dispute(disp.dispute_id, merchant_won=True)
        self.assertEqual(disputes.get_dispute(disp.dispute_id).status, "WON")

if __name__ == "__main__":
    unittest.main()
