/**
 * PaymentRequest for payment-system (v1-basic).
 */
public class PaymentRequest {
    private final String id = "PaymentRequest";
    private final String requestId;
    private final Money money;
    private final PaymentMethod paymentMethod;
    private final String idempotencyKey;

    public PaymentRequest() {
        this("req_default", new Money(0L, "USD"), new PaymentMethod(), "idem_default");
    }

    public PaymentRequest(String requestId, Money money, PaymentMethod paymentMethod, String idempotencyKey) {
        this.requestId = requestId;
        this.money = money != null ? money : new Money(0L, "USD");
        this.paymentMethod = paymentMethod != null ? paymentMethod : new PaymentMethod();
        this.idempotencyKey = idempotencyKey;
    }

    public String getRequestId() {
        return requestId;
    }

    public Money getMoney() {
        return money;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getId() {
        return id;
    }

    public String describe() {
        return "PaymentRequest:" + id;
    }
}
