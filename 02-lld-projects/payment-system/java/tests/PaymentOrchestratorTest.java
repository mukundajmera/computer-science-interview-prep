import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class PaymentOrchestratorTest {

    @Test
    public void testProcessPaymentSuccess() {
        PaymentOrchestrator orchestrator = new PaymentOrchestrator();
        PaymentOrchestrator.PaymentRequest req = new PaymentOrchestrator.PaymentRequest(
            "idempotency_1", 100, "USD", "token_abc"
        );

        PaymentOrchestrator.PaymentResponse response = orchestrator.processPayment(req);

        Assertions.assertEquals("SUCCESS", response.status);
        Assertions.assertEquals("tx_1", response.transactionId);
        Assertions.assertEquals(1, orchestrator.getTransactionCount());
    }

    @Test
    public void testProcessPaymentDeclinedAtGateway() {
        PaymentOrchestrator orchestrator = new PaymentOrchestrator();
        // 2000 triggers DECLINED in GatewayRouterStrategy
        PaymentOrchestrator.PaymentRequest req = new PaymentOrchestrator.PaymentRequest(
            "idempotency_2", 2000, "USD", "token_xyz"
        );

        PaymentOrchestrator.PaymentResponse response = orchestrator.processPayment(req);

        Assertions.assertEquals("DECLINED", response.status);
        Assertions.assertEquals("tx_1", response.transactionId);
        Assertions.assertEquals(PaymentOrchestrator.TransactionState.DECLINED, orchestrator.getTransaction("tx_1").state);
    }

    @Test
    public void testProcessPaymentAmbiguousTimeoutReturnsPending() {
        PaymentOrchestrator orchestrator = new PaymentOrchestrator();
        // 3000 triggers Exception in GatewayRouterStrategy
        PaymentOrchestrator.PaymentRequest req = new PaymentOrchestrator.PaymentRequest(
            "idempotency_3", 3000, "USD", "token_timeout"
        );

        PaymentOrchestrator.PaymentResponse response = orchestrator.processPayment(req);

        Assertions.assertEquals("PENDING", response.status);
        Assertions.assertEquals("tx_1", response.transactionId);
        
        // Verify idempotency works for the same request
        PaymentOrchestrator.PaymentResponse secondResponse = orchestrator.processPayment(req);
        Assertions.assertEquals("PENDING", secondResponse.status);
        Assertions.assertEquals("tx_1", secondResponse.transactionId);
    }
}
