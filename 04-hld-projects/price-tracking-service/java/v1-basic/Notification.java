import java.time.Instant;

/** A fired price alert for a watch rule. */
public final class Notification {
    public final String notificationId;
    public final String ruleId;
    public final String userId;
    public final String productId;
    public final long priceCents;      // the price that crossed the target
    public final long targetPriceCents;
    public final Instant serverTs;

    Notification(String notificationId, String ruleId, String userId, String productId,
                 long priceCents, long targetPriceCents, Instant serverTs) {
        this.notificationId = notificationId;
        this.ruleId = ruleId;
        this.userId = userId;
        this.productId = productId;
        this.priceCents = priceCents;
        this.targetPriceCents = targetPriceCents;
        this.serverTs = serverTs;
    }
}
