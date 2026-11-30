import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A listing: config, bids in acceptance order, and close state. */
public final class Auction {
    public enum Status { OPEN, CLOSED }

    public final String auctionId;
    public final String sellerId;
    public String title;
    public final long startPriceCents;
    public final long reserveCents;
    public final long minIncrementCents;
    public long closeAtMs;
    public final long antiSnipingWindowMs;  // 0 = no extension
    public Status status = Status.OPEN;
    public final List<Bid> bids = new ArrayList<>();

    Auction(String auctionId, String sellerId, String title, long startPriceCents,
            long reserveCents, long minIncrementCents, long closeAtMs,
            long antiSnipingWindowMs) {
        this.auctionId = auctionId;
        this.sellerId = sellerId;
        this.title = title;
        this.startPriceCents = startPriceCents;
        this.reserveCents = reserveCents;
        this.minIncrementCents = minIncrementCents;
        this.closeAtMs = closeAtMs;
        this.antiSnipingWindowMs = antiSnipingWindowMs;
    }

    /** The current winning bid, or null before the first accepted bid. */
    public Bid winningBid() {
        return bids.isEmpty() ? null : bids.get(bids.size() - 1);
    }

    /** Lowest amount a new bid must meet (start price, or winning + increment). */
    public long minimumNextBidCents() {
        Bid winning = winningBid();
        return winning == null
                ? startPriceCents
                : winning.amountCents + minIncrementCents;
    }

    public List<Bid> bidHistory() {
        return Collections.unmodifiableList(bids);
    }

    public String summary() {
        Bid winning = winningBid();
        return "Auction{" + auctionId + ", '" + title + "', " + status + ", winning="
                + (winning == null ? "none" : winning.amountCents + " by " + winning.bidderId)
                + ", closesAt=" + Instant.ofEpochMilli(closeAtMs) + "}";
    }
}
