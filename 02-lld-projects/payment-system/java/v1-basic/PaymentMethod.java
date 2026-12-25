/**
 * PaymentMethod for payment-system (v1-basic).
 */
public class PaymentMethod {
    private final String id = "PaymentMethod";
    private final String methodId;
    private final String methodType;
    private final String token;

    public PaymentMethod() {
        this("pm_default", "CARD", "tok_default");
    }

    public PaymentMethod(String methodId, String methodType, String token) {
        this.methodId = methodId;
        this.methodType = methodType;
        this.token = token;
    }

    public boolean isValid() {
        return methodId != null && !methodId.isEmpty()
                && methodType != null && !methodType.isEmpty()
                && token != null && !token.isEmpty();
    }

    public String getMethodId() {
        return methodId;
    }

    public String getMethodType() {
        return methodType;
    }

    public String getToken() {
        return token;
    }

    public String getId() {
        return id;
    }

    public String describe() {
        return "PaymentMethod:" + id;
    }
}
