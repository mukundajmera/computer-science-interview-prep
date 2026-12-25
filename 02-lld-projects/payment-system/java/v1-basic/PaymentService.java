/**
 * PaymentService for payment-system (v1-basic).
 */
public class PaymentService {
    private final String id = "PaymentService";
    private final PaymentGateway gateway;
    private final TransactionStore store;
    private int txSeq = 0;

    public PaymentService() {
        this(new PaymentGateway(), new TransactionStore());
    }

    public PaymentService(PaymentGateway gateway, TransactionStore store) {
        this.gateway = gateway != null ? gateway : new PaymentGateway();
        this.store = store != null ? store : new TransactionStore();
    }

    public synchronized TransactionStore.TransactionRecord processPayment(PaymentRequest request) {
        txSeq++;
        String txId = "tx_" + txSeq;
        TransactionStore.TransactionRecord record =
                new TransactionStore.TransactionRecord(txId, request, PaymentStatus.CREATED);
        store.save(record);

        record.status = PaymentStatus.RUNNING;
        store.save(record);

        PaymentGateway.ChargeResult result = gateway.charge(request);
        if (result.success) {
            record.status = PaymentStatus.SUCCEEDED;
            record.gatewayRef = result.gatewayRef;
        } else {
            record.status = PaymentStatus.FAILED;
        }
        store.save(record);
        return record;
    }

    public TransactionStore getStore() {
        return store;
    }

    public String getId() {
        return id;
    }

    public String describe() {
        return "PaymentService:" + id;
    }
}
