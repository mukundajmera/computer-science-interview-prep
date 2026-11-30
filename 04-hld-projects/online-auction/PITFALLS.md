# Online Auction System - Common Pitfalls

Concrete failure modes for this domain, with the signal that exposes each one and the fix [DESIGN.md](./DESIGN.md) builds in. Scenario: 20M DAU, 120K peak bid TPS, 20K TPS on a single celebrity auction.

1. **Two accepted bids at the same sequence.** A plain "read current price, compare, insert" lets two concurrent bids both pass the check.
   - *Signal:* duplicate `bid_seq` values in `bid_event`, or two bidders both holding an "accepted" response at the same amount.
   - *Fix:* one conditional transaction per auction - update `auction_head` from version N to N+1 and append `bid_event(N+1)` atomically; the loser's conditional write fails and retries.

2. **Acknowledging a bid before it is durable.** App tier writes the head row, crashes, and the event never lands.
   - *Signal:* accepted bid missing from the event log after a coordinator crash; dispute cannot be reconstructed.
   - *Fix:* head update and event append in one commit; no commit, no ack. On quorum loss, fail closed with a retryable error.

3. **Treating client retries as new bids.** Mobile networks retry; users double-tap.
   - *Signal:* same bidder "winning" twice in a row with near-identical timestamps; duplicate-charge complaints.
   - *Fix:* `Idempotency-Key` per bid with a stored response and payload hash; exact duplicates replay the original result, mismatched payloads are rejected.

4. **Losing the bid-vs-close race.** A bid accepted at the deadline and the close worker finalize in parallel; one of them is wrong.
   - *Signal:* winner notification emitted while a late "accepted" bid exists, or a valid last-second bid rejected as `auction_closed`.
   - *Fix:* anti-sniping extension updates `close_at` inside the same conditional transaction as the bid; the finalizer only proceeds if the version it read is unchanged. Server time, not the client countdown, is authoritative.

5. **A celebrity auction melts one partition.** 20K TPS lands on a single hot row.
   - *Signal:* lock-wait and conditional-conflict metrics spike on one `auction_id`; bid p99 breaches 200ms during the drop.
   - *Fix:* consistent-hash all bids for a hot auction into one serialized coordinator lane; for extremes, an in-memory sequencer backed by synchronous event-log flush, with failover by replaying the last committed sequence.

6. **Notifications on the bid path.** A slow email/websocket provider adds its latency to every bid.
   - *Signal:* bid p99 degrades in lockstep with notification provider incidents.
   - *Fix:* outbox row in the bid transaction; async workers deliver. Accepted bids stay correct even when fanout lags.

7. **Trusting the projection as truth.** The cached "current price" survives a bad deploy or a stale rebuild.
   - *Signal:* auction detail page shows a winner that `bid_event` contradicts.
   - *Fix:* projections are rebuilt from `bid_event` with checkpointed consumers; reads fall back to head + event log when the projection version is stale, and corrupt projections are disabled and backfilled by `auction_id` range.

8. **Active-active bidding on the same auction across regions.**
   - *Signal:* during a partition, two regions each crown a different winner.
   - *Fix:* single writable primary per auction; promote a new primary only after the latest committed bid sequence is known.

9. **Mutating bid history to "fix" disputes.** Deleting or editing a bid row destroys the audit trail.
   - *Signal:* gaps in `bid_seq`; auditors cannot replay the auction.
   - *Fix:* bid events are append-only; corrections are compensating audit events, and projections re-derive from the log.

10. **Poison events stalling all projections.** One malformed event blocks a consumer partition.
    - *Signal:* projection lag grows on one partition while others stay fresh.
    - *Fix:* dead-letter poison events, keep consuming, and replay the DLQ after the parser fix; bid acceptance never depends on projections.

## Beginner vs Staff

### Beginner
- Discovers these in production, one incident at a time.
### Staff
- Names the race, the hot key, and the retry before drawing the second box.
