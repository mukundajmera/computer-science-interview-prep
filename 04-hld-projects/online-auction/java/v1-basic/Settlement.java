/** The outcome of closing an auction. */
public final class Settlement {
    public final String auctionId;
    public final boolean sold;          // false when the reserve was not met
    public final String winnerId;       // null when unsold
    public final long amountCents;      // 0 when unsold

    Settlement(String auctionId, boolean sold, String winnerId, long amountCents) {
        this.auctionId = auctionId;
        this.sold = sold;
        this.winnerId = winnerId;
        this.amountCents = amountCents;
    }
}
