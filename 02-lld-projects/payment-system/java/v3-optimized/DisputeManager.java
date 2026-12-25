import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages payment chargebacks and dispute resolutions (v3-optimized).
 */
public class DisputeManager {
    public static final class Dispute {
        public final String disputeId;
        public final String txId;
        public final String reason;
        public final long amountCents;
        public String status = "OPEN";

        Dispute(String disputeId, String txId, String reason, long amountCents) {
            this.disputeId = disputeId;
            this.txId = txId;
            this.reason = reason;
            this.amountCents = amountCents;
        }
    }

    private final Map<String, Dispute> disputes = new LinkedHashMap<>();
    private int seq = 0;

    public synchronized Dispute openDispute(String txId, String reason, long amountCents) {
        if (amountCents <= 0) {
            throw new IllegalArgumentException("amountCents must be positive");
        }
        seq++;
        String disputeId = "disp_" + seq;
        Dispute dispute = new Dispute(disputeId, txId, reason, amountCents);
        disputes.put(disputeId, dispute);
        return dispute;
    }

    public synchronized Dispute resolveDispute(String disputeId, boolean merchantWon) {
        Dispute dispute = disputes.get(disputeId);
        if (dispute == null) {
            return null;
        }
        if ("OPEN".equals(dispute.status)) {
            dispute.status = merchantWon ? "WON" : "LOST";
        }
        return dispute;
    }

    public synchronized Dispute getDispute(String disputeId) {
        return disputes.get(disputeId);
    }

    public synchronized List<Dispute> listByTx(String txId) {
        List<Dispute> result = new ArrayList<>();
        for (Dispute dispute : disputes.values()) {
            if (dispute.txId.equals(txId)) {
                result.add(dispute);
            }
        }
        return result;
    }

    public synchronized String describe() {
        return "DisputeManager:disputes=" + disputes.size();
    }
}
