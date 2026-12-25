import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class PaymentSystemV3Test {
    private PaymentService service;

    @BeforeEach
    void setUp() {
        service = new PaymentService();
    }

    @Test
    void testIdempotencyKeyRepeat() {
        PaymentService.PaymentRequest req = new PaymentService.PaymentRequest("uuid-123", 1000, "USD", "tok_1");
        PaymentService.PaymentResponse resp1 = service.processPayment(req);
        assertEquals("SUCCESS", resp1.status);

        PaymentService.PaymentResponse resp2 = service.processPayment(req);
        assertEquals(resp1, resp2);
        
        assertEquals(1, service.getTransactionCount());
    }

    @Test
    void testIdempotencyKeyPayloadMismatch() {
        PaymentService.PaymentRequest req1 = new PaymentService.PaymentRequest("uuid-456", 1000, "USD", "tok_1");
        service.processPayment(req1);

        PaymentService.PaymentRequest req2 = new PaymentService.PaymentRequest("uuid-456", 2000, "USD", "tok_1");
        assertThrows(IllegalArgumentException.class, () -> {
            service.processPayment(req2);
        });
    }

    @Test
    void testGatewayTimeoutAndWebhookReconciliation() {
        PaymentService.PaymentRequest req = new PaymentService.PaymentRequest("uuid-789", 3000, "USD", "tok_2");
        PaymentService.PaymentResponse resp = service.processPayment(req);
        assertEquals("PENDING", resp.status);

        String txId = resp.transactionId;
        assertEquals(PaymentService.TransactionState.GATEWAY_PENDING, service.getTransaction(txId).state);

        service.handleWebhook(txId, PaymentService.TransactionState.COMPLETED);
        assertEquals(PaymentService.TransactionState.COMPLETED, service.getTransaction(txId).state);

        service.handleWebhook(txId, PaymentService.TransactionState.DECLINED);
        assertEquals(PaymentService.TransactionState.COMPLETED, service.getTransaction(txId).state);
    }

    @Test
    void testGatewayDeclined() {
        PaymentService.PaymentRequest req = new PaymentService.PaymentRequest("uuid-999", 2000, "USD", "tok_3");
        PaymentService.PaymentResponse resp = service.processPayment(req);
        assertEquals("DECLINED", resp.status);

        String txId = resp.transactionId;
        assertEquals(PaymentService.TransactionState.DECLINED, service.getTransaction(txId).state);
    }

    @Test
    void testRollbackFixture() {
        PaymentService.PaymentRequest req = new PaymentService.PaymentRequest("uuid-rollback", 4000, "USD", "tok_rollback");
        PaymentService.PaymentResponse resp = service.processPayment(req);
        assertEquals("FAILED", resp.status);

        String txId = resp.transactionId;
        assertEquals(PaymentService.TransactionState.FAILED, service.getTransaction(txId).state);

        service.handleWebhook(txId, PaymentService.TransactionState.COMPLETED);
        assertEquals(PaymentService.TransactionState.FAILED, service.getTransaction(txId).state);
    }

    @Test
    void testOutOfOrderWebhookDelivery() {
        PaymentService.PaymentRequest req = new PaymentService.PaymentRequest("uuid-ooo", 3000, "USD", "tok_ooo");
        PaymentService.PaymentResponse resp = service.processPayment(req);
        assertEquals("PENDING", resp.status);
        String txId = resp.transactionId;

        service.handleWebhook(txId, PaymentService.TransactionState.COMPLETED);
        assertEquals(PaymentService.TransactionState.COMPLETED, service.getTransaction(txId).state);

        service.handleWebhook(txId, PaymentService.TransactionState.DECLINED);
        assertEquals(PaymentService.TransactionState.COMPLETED, service.getTransaction(txId).state);
    }

    @Test
    void testV3LedgerOutboxDisputeAndVault() {
        TokenVault vault = new TokenVault();
        String token = vault.tokenize("4111-1111-1111-4242");
        assertEquals("4242", vault.getLast4(token));
        assertTrue(vault.isActive(token));
        assertTrue(vault.revoke(token));
        assertFalse(vault.isActive(token));

        LedgerService ledger = new LedgerService();
        ledger.recordTransfer("tx_1", "buyer", "merchant", 1500L, "USD");
        assertTrue(ledger.isBalanced());
        assertEquals(-1500L, ledger.getBalance("buyer"));
        assertEquals(1500L, ledger.getBalance("merchant"));

        OutboxPublisher outbox = new OutboxPublisher();
        assertTrue(outbox.enqueue("evt_1", "payment.completed", "tx_1"));
        assertFalse(outbox.enqueue("evt_1", "payment.completed", "tx_1"));
        java.util.List<String> seen = new java.util.ArrayList<>();
        assertEquals(1, outbox.publishPending(e -> seen.add(e.eventId)));
        assertEquals(1, seen.size());
        assertEquals(0, outbox.pendingCount());
        assertEquals(1, outbox.publishedCount());

        DisputeManager disputes = new DisputeManager();
        DisputeManager.Dispute disp = disputes.openDispute("tx_1", "fraud", 1500L);
        assertEquals("OPEN", disp.status);
        disputes.resolveDispute(disp.disputeId, true);
        assertEquals("WON", disputes.getDispute(disp.disputeId).status);
    }
}
