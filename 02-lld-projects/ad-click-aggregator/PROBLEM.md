# Ad Click Aggregator

## Problem Statement
Design low-level components for ingesting click events and producing windowed aggregates with progressive versions in Java and Python.

### Scope and users
The component sits between click ingestion and the consumers of campaign counters. Its users are the downstream billing and analytics systems that read per-campaign and per-ad-group totals, and the engineers who run the pipeline and need to explain a number. Because billing reads these counters, a count must be exact: a duplicate event moves an aggregate once, and a late event is handled by a stated policy instead of being silently dropped or double counted.

### Example scenarios
- **Window boundary:** with 1-minute tumbling windows on event time, a click stamped exactly `10:01:00.000` belongs to the `10:01` to `10:02` window, not the one before it.
- **Duplicate retry:** a mobile client retries the same click after a timeout, so `event_id` `e-42` arrives twice. The aggregate for that ad and window rises by 1, not 2.
- **Late arrival:** a click with event time `10:01:30` reaches the system at processing time `10:04:00`. With a 5-minute watermark it is still accepted into the `10:01` window. If it arrives at `10:08:00` it is late. `DESIGN.md` discards it at that point and `APPROACH.md` routes it to a dead-letter queue for reconciliation, so the late-event policy must be stated explicitly in any answer.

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
