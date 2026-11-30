# Design Approach for Ad Click Aggregator

The architecture this plan builds toward is in [DESIGN.md](./DESIGN.md): immutable Kafka ingest -> Flink dedup/fraud/windowing -> idempotent ClickHouse rollups, with S3/Iceberg archive and a DLQ-plus-batch correction path for late events.

## Interview flow (45 minutes)

| Phase | Time | Focus |
|---|---|---|
| Clarify requirements | 6 min | Event schema, attribution windows, freshness SLO |
| Capacity estimation | 6 min | Events/sec, duplicate rate, hot-key skew |
| API + data model | 10 min | Ingest contracts, dedup key, windowed aggregate schema |
| Architecture | 13 min | Ingestion log, stream aggregation, correction pipeline |
| Deep dives | 7 min | Event-time windows, late data, replay safety |
| Wrap-up | 3 min | Fraud detection and multi-tenant controls |

## Suggested execution order
1. Lock event-time correctness and late-event policy.
2. Define immutable ingest log and dedup boundaries.
3. Design windowed aggregation and query-serving path.
4. Add correction/backfill workflow.
5. Close with skew mitigation and cost controls.

## Framing: What Makes This Problem Hard

Open by separating the two things the system must be at once: "Dashboards want speed - fresh aggregates within about a minute. Billing wants exactness - no duplicate may count twice, and late events must correct history without double-counting. The design is the tension between those two, and every component picks a side deliberately."

Name the adversarial wrinkle: clients retry on timeout (at-least-once delivery is the DEFAULT), so duplicates are normal traffic, not an edge case. The assumed duplicate/bot rate (20% of click attempts in the scenario) means roughly one event in five must be filtered without dropping a billable one.

## Estimation: The Three Numbers That Decide the Shape

- **Volume:** 10B impressions/day (~116K/s average, ~1M/s peak) and 100M clicks/day (~1,157/s average, 10K/s peak at an 8.64x burst). Impressions dominate raw volume; clicks dominate correctness requirements.
- **Storage asymmetry:** raw impressions are ~5 TB/day - too much for hot storage; raw clicks are ~50 GB/day. Conclusion: impressions must be rolled up in-stream; clicks can be archived raw in cheap object storage for replay and disputes.
- **Skew:** a viral campaign concentrates traffic on one partition key. The estimate is not complete until it asks what happens when one campaign IS the traffic.

## API + Data Model: The Boundary Is the Contract

Draw the ingestion boundary explicitly: validate schema, require `event_id` as the idempotency key, hash the IP, append to the immutable log, return `202 Accepted`. Everything past the boundary is a candidate for dedup and billing; nothing unvalidated crosses it.

Then the two storage shapes: the raw immutable event log (Kafka, archived to S3/Iceberg) versus the serving tables (1-minute aggregate buckets keyed by advertiser/campaign/ad-group/publisher and window). Serving schema and ingestion schema are different on purpose.

## Architecture: Walk One Click End to End

1. SDK fires with a client-generated `event_id`; gateway rate-limits by IP; ingestion validates, hashes, appends to Kafka partitioned by campaign (salted for hot keys).
2. Flink consumes with named offsets: exact dedup against Redis/RocksDB state within the 10-minute lateness TTL; fraud heuristics (token-bucket bot filtering, HyperLogLog IP-swarm prefiltering); window updates (1-minute tumbling for dashboards, sliding for anomaly detection, session windows for abuse).
3. On checkpoint (every ~10s), idempotent upserts commit the window rollups to ClickHouse; enriched raw events land in S3.
4. Dashboards read pre-aggregated buckets through the query service and Redis cache - never scanning raw events.

## Deep Dives to Prepare

- **Exactly-once, stated precisely:** distinguish processing exactly-once (Flink state + offsets) from end-to-end visibility (idempotent sinks). The guarantee comes from checkpoint-aligned two-phase commit plus upserts that replace by key - not from any single product name.
- **Late data:** bounded out-of-order watermarks, 10-minute allowed lateness updating live windows, DLQ for extreme lateness, and a daily batch correction pass so delayed billable events are never silently dropped.
- **Correction safety:** aggregates must be recomputable from the immutable log; a replay job publishes to a new table and the read alias swaps after verification.

## Wrap-Up

Restate the split: exact where billing touches it, eventually corrected everywhere else, auditable everywhere. Name the first 10x casualty: Redis dedup round-trips, which migrate into Flink-local RocksDB state.

## Beginner vs Staff

### Beginner
- Draws "Kafka -> some processing -> a database" and says exactly-once because the tools claim it.
### Staff
- Draws the ingestion boundary, names where exactly-once actually holds and where it is engineered via idempotent sinks, and prices the watermark choice in freshness versus completeness.
