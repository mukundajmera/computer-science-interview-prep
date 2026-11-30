import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * In-memory v1 core for online auctions: listings, bids with
 * minimum-increment rules, anti-sniping close extension, and settlement.
 *
 * Semantics (same as the Python v1):
 * - The first bid must meet the start price; every later bid must be at
 *   least the winning bid plus the minimum increment. Bids are strictly
 *   ordered per auction.
 * - A bid accepted inside the final anti-sniping window extends the close
 *   time to (bid time + window), matching DESIGN.md deep dive B.
 * - Bids after the close are rejected; idempotency keys replay the
 *   original accepted bid without double-appending.
 * - Settlement at close: the winning bid sells at its amount when it
 *   meets the reserve, otherwise the auction is unsold.
 *
 * Boundary mapping (public interface names kept): create(ownerId, payload)
 * creates a listing titled payload with default terms; getById(id) returns
 * a summary; mutate(id, payload, key) edits the title, idempotent per key.
 */
public final class InMemoryAuctionPlatformService implements AuctionPlatformService {
    private static final long DEFAULT_MIN_INCREMENT_CENTS = 100;
    private static final long DEFAULT_DURATION_MS = 3600_000L;

    private final Map<String, Auction> auctions = new HashMap<>();
    private final Map<String, Bid> acceptedBidByKey = new HashMap<>();
    private final java.util.Set<String> appliedMutations = new java.util.HashSet<>();
    private final LongSupplier clockMs;

    public InMemoryAuctionPlatformService() {
        this(System::currentTimeMillis);
    }

    public InMemoryAuctionPlatformService(LongSupplier clockMs) {
        this.clockMs = clockMs;
    }

    // --- real API -------------------------------------------------------------
    public synchronized Auction createAuction(String sellerId, String title,
                                              long startPriceCents, long reserveCents,
                                              long minIncrementCents, long durationMs,
                                              long antiSnipingWindowMs) {
        if (startPriceCents < 0 || reserveCents < 0 || minIncrementCents <= 0
                || durationMs <= 0 || antiSnipingWindowMs < 0) {
            throw new IllegalArgumentException("invalid auction terms");
        }
        Auction auction = new Auction(
                UUID.randomUUID().toString(), sellerId, title, startPriceCents,
                reserveCents, minIncrementCents, clockMs.getAsLong() + durationMs,
                antiSnipingWindowMs);
        auctions.put(auction.auctionId, auction);
        return auction;
    }

    /**
     * Place a bid. Returns the accepted Bid.
     *
     * @throws IllegalArgumentException unknown auction
     * @throws IllegalStateException    auction closed, or amount below the minimum
     */
    public synchronized Bid placeBid(String auctionId, String bidderId, long amountCents,
                                     String idempotencyKey) {
        Bid accepted = acceptedBidByKey.get(idempotencyKey);
        if (accepted != null) {
            return accepted;  // replay: return the stored accepted result
        }
        Auction auction = auctions.get(auctionId);
        if (auction == null) {
            throw new IllegalArgumentException("unknown auction: " + auctionId);
        }
        if (auction.status == Auction.Status.CLOSED
                || clockMs.getAsLong() >= auction.closeAtMs) {
            throw new IllegalStateException("auction is closed");
        }
        long minimum = auction.minimumNextBidCents();
        if (amountCents < minimum) {
            throw new IllegalStateException(
                    "bid " + amountCents + " below minimum " + minimum);
        }

        long now = clockMs.getAsLong();
        Bid bid = new Bid(UUID.randomUUID().toString(), auctionId, bidderId,
                amountCents, Instant.ofEpochMilli(now));
        auction.bids.add(bid);

        // Anti-sniping: a bid inside the final window extends the close.
        long remaining = auction.closeAtMs - now;
        if (auction.antiSnipingWindowMs > 0 && remaining <= auction.antiSnipingWindowMs) {
            auction.closeAtMs = now + auction.antiSnipingWindowMs;
        }

        acceptedBidByKey.put(idempotencyKey, bid);
        return bid;
    }

    /** Close the auction and settle: highest bid sells if it met the reserve. */
    public synchronized Settlement closeAndSettle(String auctionId) {
        Auction auction = auctions.get(auctionId);
        if (auction == null) {
            throw new IllegalArgumentException("unknown auction: " + auctionId);
        }
        auction.status = Auction.Status.CLOSED;
        Bid winning = auction.winningBid();
        if (winning == null || winning.amountCents < auction.reserveCents) {
            return new Settlement(auctionId, false, null, 0);
        }
        return new Settlement(auctionId, true, winning.bidderId, winning.amountCents);
    }

    public synchronized Optional<Auction> getAuction(String auctionId) {
        return Optional.ofNullable(auctions.get(auctionId));
    }

    // --- AuctionPlatformService boundary --------------------------------------
    @Override
    public String create(String ownerId, String payload) {
        return createAuction(ownerId, payload, 0, 0, DEFAULT_MIN_INCREMENT_CENTS,
                DEFAULT_DURATION_MS, 0).auctionId;
    }

    @Override
    public Optional<String> getById(String id) {
        Auction auction = auctions.get(id);
        return auction == null ? Optional.empty() : Optional.of(auction.summary());
    }

    /** Edit a listing title once per idempotency key; replays are no-ops. */
    @Override
    public synchronized void mutate(String id, String mutationPayload, String idempotencyKey) {
        if (appliedMutations.contains(idempotencyKey)) {
            return;
        }
        Auction auction = auctions.get(id);
        if (auction != null) {
            auction.title = mutationPayload;
        }
        appliedMutations.add(idempotencyKey);
    }
}
