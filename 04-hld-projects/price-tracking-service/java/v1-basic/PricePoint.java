import java.time.Instant;

/** One recorded price observation. */
public final class PricePoint {
    public final String productId;
    public final long priceCents;
    public final Instant recordedAt;

    PricePoint(String productId, long priceCents, Instant recordedAt) {
        this.productId = productId;
        this.priceCents = priceCents;
        this.recordedAt = recordedAt;
    }
}
