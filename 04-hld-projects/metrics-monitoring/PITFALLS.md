# Metrics Monitoring — Common Pitfalls

1. Accepting unbounded labels, causing cardinality explosions.
2. Mixing raw samples and downsampled data without query-time semantics.
3. Alerting directly on noisy raw series without burn-rate windows.
4. No late-data policy, leading to unstable dashboards and repeated re-alerting.
5. Single storage tier for all retention horizons, increasing cost and query latency.
6. Ignoring per-tenant quota isolation.
7. Quoting Gorilla compression as a guaranteed ratio.
8. Running alert evaluation through the dashboard query path.
9. Treating Kafka ack as end-to-end durability without a WAL.
10. Silently returning partial query results.

### 1. Accepting unbounded labels, causing cardinality explosions
- **Signal:** Active-series count and index memory grow superlinearly after a deploy; one tenant dominates.
- **Fix:** Enforce allow-lists, per-tenant series budgets, and drop/transform policies at the gateway; expose cardinality per tenant via the operator API. Enforcement at write time, not cleanup after the incident.

### 2. Mixing raw samples and downsampled data without query-time semantics
- **Signal:** The same dashboard shows different numbers at different zoom levels with no explanation.
- **Fix:** Explicit resolution tiers (10s raw -> 1m -> 1h per the DESIGN's pipeline) and a query fallback order that surfaces which tier served the result.

### 3. Alerting directly on noisy raw series without burn-rate windows
- **Signal:** Alert storms on transient spikes; operators mute the channel.
- **Fix:** Multi-window burn-rate evaluation plus dedup/suppression via alert fingerprints, as the DESIGN's alert path requires.

### 4. No late-data policy, leading to unstable dashboards and repeated re-alerting
- **Signal:** Values shift after display; the same incident re-alerts when late samples land.
- **Fix:** Bounded lateness windows stated in the alert rule semantics; evaluator checkpoints (rule_id, window_start) define exactly which windows were evaluated.

### 5. Single storage tier for all retention horizons
- **Signal:** At 42.7B points/day the storage bill and 24-hour query latency grow together.
- **Fix:** Hot/warm/cold tiers with aggressive rollup - the DESIGN's explicit trade-off, revisited only when S3 is too slow for long-range queries.

### 6. Ignoring per-tenant quota isolation
- **Signal:** One tenant's metric storm OOMs a shared TSDB writer and drops everyone's ingest.
- **Fix:** Per-tenant limits at the gateway and tenant-partitioned Kafka topics so the blast radius stays with the source tenant.

### 7. Quoting Gorilla compression as a guaranteed ratio
- **Signal:** Capacity math assumes ~1.37 bytes/point for arbitrary metrics; real workloads miss the budget.
- **Fix:** State it as the Gorilla paper's workload-specific measured result for its production data; budget raw bytes, metadata, WAL, and replicas separately as the DESIGN does (~204 GB/day total).

### 8. Running alert evaluation through the dashboard query path
- **Signal:** The 30-second alert SLA slips exactly when an incident fills dashboards.
- **Fix:** A dedicated stream evaluation worker pool, decoupled from query serving - the DESIGN's trade-off row.

### 9. Treating Kafka ack as end-to-end durability without a WAL
- **Signal:** A TSDB writer crash between Kafka consume and chunk flush loses acknowledged samples.
- **Fix:** Local SSD WAL per writer, offset commits only after WAL append, replay from last committed offset; timestamp-idempotent chunk insertion discards duplicates, yielding exactly-once stored data.

### 10. Silently returning partial query results
- **Signal:** Operators act on dashboards that are missing shards or lagging rollups without knowing it.
- **Fix:** Freshness and partial indicators in every query response, plus operator views for ingest lag, rollup lag, and dropped labels - a PROBLEM requirement.

## How to avoid them
- Enforce label allow-lists, per-series budgets, and drop/transform policies.
- Define hot/warm/cold retention with explicit query fallback order.
- Separate alert evaluation from dashboard query serving.

## Beginner vs Staff

### Beginner
- Discovers cardinality and late data in production.
### Staff
- Names both in the first five minutes and designs the write-time guardrails, WAL boundary, and partial-result signaling that make them boring.
