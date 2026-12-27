# Online Auction — HLD

## The problem in one minute
An online auction platform lets sellers list items with reserve prices and bid increments, while buyers place strictly higher bids until the auction closes. Assuming 20M DAU and 2M active auctions/day, traffic averages 60K read RPS and 8K bid TPS, but celebrity drops push peaks to 600K read RPS and 120K bid TPS—with up to 20K TPS hitting a single auction. The central challenge is maintaining linearizable bid fairness per auction without letting hot items or stale caches corrupt the winner.

## Requirements to confirm
- **Functional:** Create auctions with start/close times, reserve price, minimum increment, and anti-sniping rules; accept bids with `Idempotency-Key` and `client_seen_version`; serve live state and bid history; finalize auctions and notify winners/sellers.
- **Non-functional:** Linearizable bid acceptance and close per `auction_id`; p99 bid latency under 200 ms; p95 detail read latency under 80 ms; 99.95% overall availability (fail closed on write quorum/lock loss); zero acknowledged bid loss.

## Core design
Writes flow through a strict correctness path before any read caches update. The API Gateway authenticates bidders and routes `POST /api/v1/auctions/{id}/bids` to the Auction API. The coordinator checks `bid_idempotency` to replay exact retries or reject payload mismatches, validates auction status, reserve, increment, and `client_seen_version`, and executes an atomic per-auction update: incrementing `auction_head` (`version`, `winning_amount_cents`, `winner_id`) conditionally and appending an immutable `bid_event` keyed by `(auction_id, bid_seq)`.

For normal auctions, optimistic conditional writes suffice; for celebrity hot auctions, consistent hashing routes all bids for that `auction_id` to a single serialized sequencer backed by synchronous event-log flush. Projection workers consume `bid_event` and `notification_outbox` asynchronously to refresh `auction_projection` caches, bid history views, and WebSocket updates. Close workers transition `live` auctions to `closed` only when `now >= close_at` and the `auction_head` version has not changed.

## Key trade-offs
- **Single-writer correctness per `auction_id` vs. active-active multi-region writes:** Serializing writes per auction guarantees fair ordering and eliminates split-brain winners, at the cost of pinning each auction's primary writer to one region.
- **Fail-closed writes on quorum/lock loss vs. best-effort acceptance:** Rejecting bids when durability cannot be guaranteed protects fairness over availability during partial outages.
- **Derived read projections vs. querying `auction_head` directly:** Serving 600K RPS reads from versioned caches keeps p95 under 80 ms while isolating the write path.

## Failure modes and follow-ups
- **Hot-auction contention and split-brain winners:** Route hot `auction_id`s to a dedicated sequencer and enforce conditional writes on `(auction_id, version, winning_amount_cents)` as a safety net.
- **Anti-sniping and close-time races:** Extend `close_at` and update `winning_amount_cents` in the same conditional transaction; emit one immutable `AuctionClosed` event only if the head version matches.
- **Stale or corrupted read projections:** Include `auction_version` in projections, fall back to `auction_head` for hot auctions, and rebuild corrupted caches by replaying `bid_event`.

## Go deeper
To view the complete coach answer, see the [Strong Answer](../04-hld-projects/online-auction/STRONG-ANSWER.md).
