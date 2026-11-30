import java.time.Instant;

/** An accepted bid. */
public final class Bid {
    public final String bidId;
    public final String auctionId;
    public final String bidderId;
    public final long amountCents;
    public final Instant serverTs;

    Bid(String bidId, String auctionId, String bidderId, long amountCents, Instant serverTs) {
        this.bidId = bidId;
        this.auctionId = auctionId;
        this.bidderId = bidderId;
        this.amountCents = amountCents;
        this.serverTs = serverTs;
    }
}
