import java.util.HashMap;
import java.util.Map;

/**
 * TransactionStore for payment-system (v1-basic).
 */
public class TransactionStore {
    public static final class TransactionRecord {
        public final String txId;
        public final PaymentRequest request;
        public PaymentStatus status;
        public String gatewayRef;

        public TransactionRecord(String txId, PaymentRequest request, PaymentStatus status) {
            this.txId = txId;
            this.request = request;
            this.status = status;
            this.gatewayRef = "";
        }
    }

    private final String id = "TransactionStore";
    private final Map<String, TransactionRecord> records = new HashMap<>();

    public synchronized void save(TransactionRecord record) {
        records.put(record.txId, record);
    }

    public synchronized TransactionRecord get(String txId) {
        return records.get(txId);
    }

    public synchronized PaymentStatus getStatus(String txId) {
        TransactionRecord rec = records.get(txId);
        return rec != null ? rec.status : null;
    }

    public synchronized int count() {
        return records.size();
    }

    public String getId() {
        return id;
    }

    public String describe() {
        return "TransactionStore:" + id;
    }
}
