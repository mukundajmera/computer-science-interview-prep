/** A user's alert rule: notify when the product's price drops to/below target. */
public final class WatchRule {
    public final String ruleId;
    public final String userId;
    public final String productId;
    public long targetPriceCents;   // 0 = disabled until a target is set
    public boolean notified;        // dedupe latch; re-arms when price recovers

    WatchRule(String ruleId, String userId, String productId, long targetPriceCents) {
        this.ruleId = ruleId;
        this.userId = userId;
        this.productId = productId;
        this.targetPriceCents = targetPriceCents;
        this.notified = false;
    }

    public String summary() {
        return "WatchRule{" + ruleId + ", " + productId
                + ", target=" + targetPriceCents + ", notified=" + notified + "}";
    }
}
