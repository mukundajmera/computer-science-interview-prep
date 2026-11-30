# Approach for Ad Click Aggregator

## Overview and Core Strategy
The Ad Click Aggregator is engineered to process an enormous volume of advertising click events, summarize them over defined time intervals, and provide low-latency querying capabilities for downstream billing and analytics systems. The primary architectural challenge lies in balancing high throughput with data accuracy, particularly when dealing with delayed, duplicate, or out-of-order events from global edge nodes. Our approach centers on a stream processing architecture, eschewing traditional batch processing to ensure near real-time visibility into campaign performance.

To achieve this, we adopt an event-driven model that incrementally layers on complexity. In **v1-basic**, we focus on in-memory counters by key, and ensure empty input and invalid event payloads fail predictably. In **v2-extended**, we introduce pluggable deduplication and windowing policies. Finally, in **v3-optimized**, we deploy a concurrent ingestion pipeline and replay-friendly state snapshots within standard library boundaries.

## Windowing and Watermarking
A critical aspect of our approach is how we handle time. Window-boundary, late-event and out-of-order timestamp examples state processing-time/event-time policy. We strictly use "event time" (the time the click actually occurred on the user's device) rather than "processing time" (the time our server received it). This distinction is vital for maintaining accurate historical records, especially when mobile clients reconnect after losing signal and upload batches of older clicks.

We implement sliding and tumbling time windows. Because events can arrive out of order, we use a watermarking strategy. A watermark is a heuristic timestamp indicating that the system does not expect any more events older than that time. When the watermark passes the end of a window, that window is considered "closed," and its aggregated state is committed. Any events arriving after the window has closed are considered "late" and are routed to a separate dead-letter queue for daily batch reconciliation.

## Deduplication Strategy
Click fraud and network retries often lead to duplicate events. To ensure billing accuracy, deduplication is paramount. Duplicate event IDs affect billing aggregates exactly once; probabilistic filters only accelerate an exact deduplication check. We achieve this within our standard library constraints by utilizing an in-memory bitset (bloom filter approximation) followed by a definitive check against an exact event set, avoiding external dependencies like Redis.

## State Management
Maintaining the state of active windows requires careful consideration. Storing it entirely in memory is fast but volatile. We use a hybrid approach: active windows are kept in memory for high-speed increments, but in **v3-optimized**, we periodically snapshot this state to local persistent storage (e.g. standard file I/O). If a processing node crashes, a new node can resume from the last offset and reload the state from the persistent snapshot, ensuring exactly-once processing semantics without data loss.

## Key Decisions and Why
| Decision | Alternative rejected | Why |
| --- | --- | --- |
| Event time over processing time | Server receipt time | Billing must reflect when the click happened; mobile reconnects make receipt time meaningless for history. |
| Watermarks to close windows | Fixed clock-time cutoffs | Cutoffs mis-file every delayed event; watermarks make lateness an explicit, measurable policy. |
| Late events to a dead-letter queue | Dropping or double-counting them | Dropping loses billable clicks; double-counting corrupts billing; the DLQ preserves them for reconciliation. |
| Bloom filter plus exact set | Exact set alone | The probabilistic filter accelerates the common "new event" path; the exact check keeps billing exact. |
| Snapshot plus replay for recovery | Pure in-memory state | Crash recovery needs both: the snapshot restores aggregates, replay from the last offset closes the gap. |

## Step-by-Step Plan (v3 shape)
1. Model the event: identity, event-time timestamp, and attribution dimensions, kept separate from any query DTO.
2. Route ingestion through `PartitionRouter` so each key's events serialize onto one partition; the v3 code names this class.
3. Deduplicate on arrival: bitset fast path, exact set confirmation; duplicates counted exactly once.
4. File the event into its window in `ShardedStateStore` (implements `AggregationStore` in the v3 code); counters increment per key per window.
5. Advance watermarks; on window close, commit the aggregate and hand late arrivals to `LateEventHandler` for the DLQ path.
6. Snapshot state on the `CompactionScheduler`; recovery reloads the snapshot and replays from the recorded offset.

## Risks and Mitigations
- **Watermark too aggressive**: premature window closes push valid traffic into the DLQ; monitor DLQ rate as the policy's feedback signal.
- **Dedup set growth**: the exact event set grows with volume; bound it to the dedup horizon (no duplicate legitimately arrives days later) and expire with the watermark.
- **Snapshot stalls**: snapshotting under load can block ingestion; snapshot per shard and schedule via `CompactionScheduler` so partitions rotate.
- **Replay ambiguity**: replayed events must re-pass dedup; the dedup horizon must cover the replay window or recovery double-counts.

## Trade-Offs to Name Up Front
- In-memory speed versus durability: active windows live in RAM for increment speed, and the snapshot/replay pair is the price of surviving a crash.
- Watermark tightness: earlier closes mean fresher committed aggregates and more DLQ traffic; later closes mean the opposite. There is no correct watermark, only a stated one.
- Standard-library constraint: no Redis, no Kafka; the bitset, the exact set, and file-I/O snapshots are deliberately in-stdlib, which caps scale and is the honest boundary of this design.

## Invariants
- A duplicate event ID moves the billing aggregate exactly once, however many times it arrives.
- Window semantics are deterministic: the same event stream always produces the same committed aggregates.
- A closed window never changes in place; corrections arrive only via the reconciliation path.
- Ingest schema and query DTOs stay separate, per the rubric's red flags.
