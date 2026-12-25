/**
 * Demo entry point for payment-system (v1-basic).
 */
public class PaymentSystemDemo {
    public static void main(String[] args) {
        PaymentService service = new PaymentService();
        PaymentRequest req = new PaymentRequest(
                "req_1",
                new Money(2500L, "USD"),
                new PaymentMethod("pm_1", "CARD", "tok_visa"),
                "idem_1"
        );
        TransactionStore.TransactionRecord record = service.processPayment(req);
        System.out.println("Transaction " + record.txId + ": " + record.status + " (ref=" + record.gatewayRef + ")");
        System.out.println(service.describe());
    }
}
