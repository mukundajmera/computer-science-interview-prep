"""PaymentService facade for payment-system (v2-extended)."""

from typing import Dict, Optional

from payment_orchestrator import PaymentOrchestrator, PaymentRequest
from retry_policy import RetryPolicy
from risk_rule import RiskRule
from webhook_handler import WebhookHandler


class PaymentService:
    """High-level v2 payment service combining risk checks, orchestration, and webhooks."""

    def __init__(
        self,
        orchestrator: Optional[PaymentOrchestrator] = None,
        risk_rule: Optional[RiskRule] = None,
        retry_policy: Optional[RetryPolicy] = None,
    ) -> None:
        self.orchestrator = orchestrator or PaymentOrchestrator()
        self.webhook_handler = WebhookHandler(self.orchestrator)
        self.risk_rule = risk_rule or RiskRule()
        self.retry_policy = retry_policy or RetryPolicy()

    def process_payment(self, req: PaymentRequest) -> Dict[str, str]:
        decision = self.risk_rule.evaluate(req.amount, req.currency, req.token)
        if not decision.allowed:
            return {"status": "REJECTED", "reason": decision.reason, "transaction_id": ""}
        return self.orchestrator.process_payment(req)

    def handle_webhook(self, tx_id: str, new_state: str) -> None:
        self.webhook_handler.handle_webhook(tx_id, new_state)

    def describe(self) -> str:
        return (
            f"PaymentService:[{self.orchestrator.describe()}, "
            f"{self.risk_rule.describe()}, {self.retry_policy.describe()}]"
        )
