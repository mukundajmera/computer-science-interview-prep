# Ad Click Aggregator

## Problem Statement
Design low-level components for ingesting click events and producing windowed aggregates with progressive versions in Java and Python.

### Scope and users
The component sits between click ingestion and the consumers of campaign counters. `APPROACH.md` (Overview) names those consumers as downstream billing and analytics systems that need low-latency queries. Because billing reads these counters, a count must be exact: a duplicate event moves an aggregate once, and a late event is handled by a stated policy instead of being silently double counted.

### Example scenarios
- **Window boundary:** with 1-minute tumbling windows on event time, a click stamped exactly `10:01:00.000` belongs to the `10:01` to `10:02` window, not the one before it (`DESIGN.md`, Trade-offs and Considerations).
- **Duplicate retry:** a mobile client retries the same click after a timeout, so `event_id` `e-42` arrives twice. The aggregate for that ad and window rises by 1, not 2.
- **Late arrival, two separate cutoffs in the code:** in `v2-extended` and `v3-optimized`, `ingest` skips an event when its processing time minus its event time is more than `300000` ms, which is 5 minutes (`python/v3-optimized/ad_click_aggregator.py` line 24, `java/v3-optimized/AdClickAggregator.java` line 32). A click stamped `10:01:30` that arrives at `10:08:00` is 6.5 minutes behind, so it is skipped. That is a processing-time cutoff, not the watermark. The `v3` watermark is the highest event time seen so far, and `LateEventHandler` treats an event as late when it is more than its `max_lateness_ms` behind it (default `5000` ms, `python/v3-optimized/late_event_handler.py` lines 5 to 11; the Java demo passes `5000`). A click only 3 minutes behind processing time can still be dropped in `v3` if newer events have already moved the watermark more than 5 seconds past it.
- **What happens to a late event is not settled across the unit.** `STRONG-ANSWER.md` line 32 and the code discard it (the handler only counts `lateEventsDropped`). `APPROACH.md` lines 24 and 33 and `RUBRIC.md` lines 27 and 42 send it to a dead-letter queue for reconciliation, and `FOLLOW-UPS.md` line 35 says a reconciliation path. Any answer should state which policy it picks.

## Requirements and constraints

### Functional requirements
1. Accept click events with idempotency identity and event timestamp.
2. Deduplicate repeated events before counting.
3. Aggregate by configurable windows (for example, minute/hour) and dimensions.
4. Expose query APIs for campaign/ad-group level counters.

### Non-functional requirements
- Deterministic event ordering in tests through injected event source.
- Explicit late-event handling policy.
- Thread-safe updates in `v3`.
- Standard-library-only implementation.

### Constraints
- Empty input and invalid event payloads must fail predictably, not be counted.
- Event time, not processing time, decides which window an event belongs to.
- Ingest schema and query DTOs stay separate types.
- The same event stream must always produce the same committed aggregates, which is what makes the tests deterministic.

### Out of scope
- Running Kafka, Redis or a time-series database. `APPROACH.md` keeps the design inside the standard library, so the deduplication set, the windows and the snapshots are in-process.
- Billing rules and invoicing. The component produces counters; it does not price them.
- Fraud scoring beyond the basic filtering rules that `v2-extended` adds.

## Version roadmap
- **v1-basic:** in-memory counters by key.
- **v2-extended:** pluggable dedup + windowing policies.
- **v3-optimized:** concurrent ingestion pipeline and replay-friendly state snapshots.

## Related content
- [HLD Ad Click Aggregator](../../04-hld-projects/ad-click-aggregator/)
- [Stream Processing Concept](../../03-hld-concepts/stream-processing/THEORY.md)
