# Online Auction System - Design Option Comparison

Compares the options [DESIGN.md](./DESIGN.md) already names for each contested decision, with the trade-off that settled it. Numbers are the DESIGN's planning scenario: 20M DAU, 8K avg / 120K peak bid TPS, up to 20K TPS on one auction.

## Bid correctness boundary

| Option | How it works | Cost | Verdict |
|:-------|:-------------|:-----|:--------|
| Linearizable per auction | One conditional transaction updates `auction_head` (version N to N+1) and appends `bid_event(N+1)` atomically | Hot row contention per auction; needs a serialized lane | Chosen - correctness exactly where the money is |
| Globally serial bidding | Single sequence across all auctions | One global sequencer caps throughput far below 120K TPS peak | Rejected - auctions are independent; serialize per item, not the world |
| Cache-first current price | Winner lives in cache, store catches up | Cache eviction or staleness silently crowns the wrong winner; no replay for disputes | Rejected - cache is a projection, never the source of truth |

## Hot-auction handling

| Choice | Mechanism | Downside | Outcome |
|--------|--------------|------|---------|
| Serialized lane per auction | Consistent hashing routes all bids for one `auction_id` to one coordinator lane | One lane's throughput must exceed 20K TPS on a celebrity auction; in-memory sequencer + synchronous event-log flush for extremes | Chosen - single writer removes winner races |
| Blind multi-writer sharding | Any app node takes any bid | Two coordinators briefly owning the same auction accept conflicting bids | Rejected - conditional writes catch it, but conflict rate explodes exactly when load spikes |

## Close and sniping

| Alternative | Approach | Weakness | Decision |
|:--------|:------------|:------|:---------|
| Anti-sniping extension in the bid transaction | A late bid updates `winning_amount_cents` and `close_at` in one conditional commit | Close scanner must re-check version before finalizing | Chosen - the bid-vs-close race resolves by version, not by luck |
| Hard close at wall-clock time | First write after `close_at` loses | Last-second bids land in an ambiguous window; disputes | Rejected - server `close_at` is authoritative but must move with accepted late bids |

## Notifications and projections

| Candidate | Behavior | Liability | Result |
|---------|-------------|-------|----------|
| Async outbox/fanout | Bid transaction writes an outbox row; workers deliver websocket updates and notifications | Notifications lag under worker backlog | Chosen - bid p99 (<200ms) never waits on a notification provider |
| Synchronous notify on bid | Bid call blocks until watchers are told | A slow channel inflates bid latency and couples availability | Rejected - violates the latency and failure-isolation targets |

## Multi-region writes

| Path | Description | Drawback | Resolution |
|:----------|:--------------|:--------|:-----------|
| Single writable primary per auction | Each auction's writes pinned to one region; auctions sharded across regions | Failover must recover the last committed sequence before reopening | Chosen - simple, provable correctness |
| Active-active same-auction writes | Both regions accept bids for one auction | Split-brain winners during a partition | Rejected - the one thing the system may never do |

## Beginner vs Staff

### Beginner
- Picks technologies and never states what invariant each one protects.
### Staff
- Picks the invariant first (one winner, provably, per auction), then shows every option against it.
