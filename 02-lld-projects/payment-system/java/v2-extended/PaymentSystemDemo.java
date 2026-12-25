/**
 * Demo entry point for payment-system (v2-extended).
 */
public class PaymentSystemDemo {
    public static void main(String[] args) {
        PaymentService service = new PaymentService();
        PaymentOrchestrator.PaymentResponse ok = service.processPayment(
                new PaymentOrchestrator.PaymentRequest("idem-1", 1000, "USD", "tok_1")
        );
        PaymentOrchestrator.PaymentResponse pending = service.processPayment(
                new PaymentOrchestrator.PaymentRequest("idem-2", 3000, "USD", "tok_2")
        );
        service.handleWebhook(pending.transactionId, PaymentOrchestrator.TransactionState.COMPLETED);
        System.out.println("OK response: " + ok.status + " (" + ok.transactionId + ")");
        System.out.println("Pending response: " + pending.status + " (" + pending.transactionId + ")");
        System.out.println(service.describe());
    }
}
