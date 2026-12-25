/**
 * Demo entry point for payment-system (v3-optimized).
 */
public class PaymentSystemDemo {
    public static void main(String[] args) {
        TokenVault vault = new TokenVault();
        PaymentService service = new PaymentService();
        LedgerService ledger = new LedgerService();
        OutboxPublisher outbox = new OutboxPublisher();
        DisputeManager disputes = new DisputeManager();

        String token = vault.tokenize("4111111111114242");
        PaymentService.PaymentResponse resp = service.processPayment(
                new PaymentService.PaymentRequest("idem-v3-1", 1500, "USD", token)
        );
        String txId = resp.transactionId;

        ledger.recordTransfer(txId, "buyer_acct", "merchant_acct", 1500L, "USD");
        outbox.enqueue("evt_1", "payment.completed", txId);
        int published = outbox.publishPending(evt -> System.out.println("Published: " + evt.topic + " " + evt.payload));
        DisputeManager.Dispute disp = disputes.openDispute(txId, "unrecognized_charge", 1500L);
        disputes.resolveDispute(disp.disputeId, true);

        System.out.println("Published count: " + published + ", Balanced: " + ledger.isBalanced());
        System.out.println(service.describe() + " " + vault.describe() + " " + ledger.describe());
    }
}
