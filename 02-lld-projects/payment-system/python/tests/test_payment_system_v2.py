import unittest
import sys
import os

# Add v2-extended to sys.path
_V2_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), '../v2-extended'))
if _V2_DIR not in sys.path:
    sys.path.insert(0, _V2_DIR)
for _mod in ("payment_service", "payment_orchestrator", "webhook_handler", "retry_policy", "risk_rule"):
    sys.modules.pop(_mod, None)

from payment_orchestrator import PaymentOrchestrator, PaymentRequest, TransactionState
from payment_service import PaymentService
from retry_policy import RetryPolicy
from risk_rule import RiskRule
from webhook_handler import WebhookHandler

class TestV2(unittest.TestCase):
    def setUp(self):
        self.orchestrator = PaymentOrchestrator()
        self.webhook_handler = WebhookHandler(self.orchestrator)

    def test_idempotency_key_repeat(self):
        req = PaymentRequest("uuid-123", 1000, "USD", "tok_1")
        resp1 = self.orchestrator.process_payment(req)
        self.assertEqual(resp1["status"], "SUCCESS")
        
        # Second identical request should return the same response
        resp2 = self.orchestrator.process_payment(req)
        self.assertEqual(resp2, resp1)
        
        # Check that only one transaction was created
        self.assertEqual(len(self.orchestrator.transactions), 1)

    def test_idempotency_key_payload_mismatch(self):
        req1 = PaymentRequest("uuid-456", 1000, "USD", "tok_1")
        self.orchestrator.process_payment(req1)
        
        req2 = PaymentRequest("uuid-456", 2000, "USD", "tok_1")
        with self.assertRaises(ValueError):
            self.orchestrator.process_payment(req2)

    def test_gateway_timeout_and_webhook_reconciliation(self):
        # 3000 causes timeout
        req = PaymentRequest("uuid-789", 3000, "USD", "tok_2")
        resp = self.orchestrator.process_payment(req)
        self.assertEqual(resp["status"], "PENDING")
        tx_id = resp["transaction_id"]
        
        self.assertEqual(self.orchestrator.transactions[tx_id].state, TransactionState.GATEWAY_PENDING)
        
        # Webhook arrives
        self.webhook_handler.handle_webhook(tx_id, "COMPLETED")
        self.assertEqual(self.orchestrator.transactions[tx_id].state, TransactionState.COMPLETED)
        
        # Duplicate webhook arrives
        self.webhook_handler.handle_webhook(tx_id, "DECLINED")
        # Should remain COMPLETED
        self.assertEqual(self.orchestrator.transactions[tx_id].state, TransactionState.COMPLETED)

    def test_gateway_declined(self):
        # 2000 causes declined
        req = PaymentRequest("uuid-999", 2000, "USD", "tok_3")
        resp = self.orchestrator.process_payment(req)
        self.assertEqual(resp["status"], "DECLINED")
        tx_id = resp["transaction_id"]
        
        self.assertEqual(self.orchestrator.transactions[tx_id].state, TransactionState.DECLINED)

    def test_out_of_order_webhook_delivery(self):
        req = PaymentRequest("uuid-ooo", 3000, "USD", "tok_ooo")
        resp = self.orchestrator.process_payment(req)
        self.assertEqual(resp["status"], "PENDING")
        tx_id = resp["transaction_id"]

        self.webhook_handler.handle_webhook(tx_id, "COMPLETED")
        self.assertEqual(self.orchestrator.transactions[tx_id].state, TransactionState.COMPLETED)
        
        self.webhook_handler.handle_webhook(tx_id, "DECLINED")
        self.assertEqual(self.orchestrator.transactions[tx_id].state, TransactionState.COMPLETED)

    def test_risk_rule_retry_policy_and_service_facade(self):
        rule = RiskRule(max_amount_cents=5000, blocked_tokens={"tok_blocked"})
        policy = RetryPolicy(max_retries=2, base_delay_ms=50, multiplier=2.0)
        service = PaymentService(risk_rule=rule, retry_policy=policy)

        self.assertTrue(policy.should_retry(1, transient=True))
        self.assertFalse(policy.should_retry(1, transient=False))
        self.assertEqual(policy.next_delay_ms(2), 100)

        blocked = service.process_payment(PaymentRequest("uuid-blk", 1000, "USD", "tok_blocked"))
        self.assertEqual(blocked["status"], "REJECTED")

        over_limit = service.process_payment(PaymentRequest("uuid-big", 9000, "USD", "tok_1"))
        self.assertEqual(over_limit["status"], "REJECTED")

        ok = service.process_payment(PaymentRequest("uuid-ok", 1000, "USD", "tok_1"))
        self.assertEqual(ok["status"], "SUCCESS")

if __name__ == "__main__":
    unittest.main()
