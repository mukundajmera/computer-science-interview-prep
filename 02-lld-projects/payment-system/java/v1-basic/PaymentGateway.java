/**
 * PaymentGateway for payment-system (v1-basic).
 */
public class PaymentGateway {
    public static final class ChargeResult {
        public final boolean success;
        public final String gatewayRef;

        public ChargeResult(boolean success, String gatewayRef) {
            this.success = success;
            this.gatewayRef = gatewayRef;
        }
    }

    private final String id = "PaymentGateway";
    private final String gatewayName;
    private int seq = 0;

    public PaymentGateway() {
        this("DefaultGateway");
    }

    public PaymentGateway(String gatewayName) {
        this.gatewayName = gatewayName;
    }

    public synchronized ChargeResult charge(PaymentRequest request) {
        if (request == null || request.getMoney().getAmountCents() <= 0 || !request.getPaymentMethod().isValid()) {
            return new ChargeResult(false, "");
        }
        if ("tok_fail".equals(request.getPaymentMethod().getToken())) {
            return new ChargeResult(false, "");
        }
        seq++;
        return new ChargeResult(true, "gw_ref_" + seq);
    }

    public String getGatewayName() {
        return gatewayName;
    }

    public String getId() {
        return id;
    }

    public String describe() {
        return "PaymentGateway:" + id;
    }
}
