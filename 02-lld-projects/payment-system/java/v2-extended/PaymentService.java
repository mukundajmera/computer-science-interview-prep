/**
 * PaymentService facade for payment-system (v2-extended).
 */
public class PaymentService {
    private final PaymentOrchestrator orchestrator;
    private final WebhookHandler webhookHandler;
    private final RiskRule riskRule;
    private final RetryPolicy retryPolicy;

    public PaymentService() {
        this(new PaymentOrchestrator(), new RiskRule(), new RetryPolicy());
    }

    public PaymentService(PaymentOrchestrator orchestrator, RiskRule riskRule, RetryPolicy retryPolicy) {
        this.orchestrator = orchestrator != null ? orchestrator : new PaymentOrchestrator();
        this.webhookHandler = new WebhookHandler(this.orchestrator);
        this.riskRule = riskRule != null ? riskRule : new RiskRule();
        this.retryPolicy = retryPolicy != null ? retryPolicy : new RetryPolicy();
    }

    public PaymentOrchestrator.PaymentResponse processPayment(PaymentOrchestrator.PaymentRequest req) {
        RiskRule.RiskDecision decision = riskRule.evaluate(req.amount, req.currency, req.token);
        if (!decision.allowed) {
            return new PaymentOrchestrator.PaymentResponse("REJECTED", decision.reason);
        }
        return orchestrator.processPayment(req);
    }

    public void handleWebhook(String txId, PaymentOrchestrator.TransactionState newState) {
        webhookHandler.handleWebhook(txId, newState);
    }

    public PaymentOrchestrator getOrchestrator() {
        return orchestrator;
    }

    public String describe() {
        return "PaymentService:[" + orchestrator.describe() + ", " + riskRule.describe() + ", " + retryPolicy.describe() + "]";
    }
}
