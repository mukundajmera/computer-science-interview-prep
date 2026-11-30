# Metrics Monitoring — Interview Scoring Rubric

Score each dimension 0 (missing), 1 (partial), 2 (strong), then apply the weights to the 35-point bands below. Calibrated to [DESIGN.md](./DESIGN.md).

| Dimension | Weight | Strong signal |
|---|---|---|
| Requirement framing | 10% | Defines metric types, cardinality limits, retention tiers, and alert SLAs |
| Capacity planning | 15% | Converts samples/sec and label cardinality into storage/index budgets |
| API + query model | 10% | Write/query APIs include tenant and label constraints |
| Data model | 15% | Time-series chunks, index metadata, and downsample rollups are coherent |
| Architecture | 20% | Ingestion, TSDB storage, query engine, and alert evaluator are separated |
| Reliability + correctness | 20% | Handles late data, scrape gaps, and alert noise with clear policy |
| Communication | 10% | Discusses cost vs precision trade-offs concretely |

## What Weak vs Strong Looks Like

1. **Requirement framing (10%)**
   - Weak: "collect metrics and alert on them."
   - Strong: fixes the scenario targets before drawing - 500K samples/sec steady, 5M peak, 99.95% availability, query p95 under 2s for 24h windows, alert evaluation under 30s - and declares cardinality a product contract, not an ops detail.

2. **Capacity planning (15%)**
   - Weak: multiplies samples by seconds and stops.
   - Strong: derives 42.7B points/day, separates raw (~683 GB/day), Gorilla-compressed (~58 GB/day at the measured 1.37 bytes/point, quoted as workload-specific), and WAL/replicas (~146 GB/day), and lets the retention math force the tiering decision.

3. **API + query model (10%)**
   - Weak: a write endpoint and a query endpoint, no guardrails.
   - Strong: tenant-scoped write/query/alert-rule APIs with cardinality and quota surfaces (`429` on budget breach), aggregation/downsampling/label filters in the query contract, and operator views for lag and dropped labels.

4. **Data model (15%)**
   - Weak: samples in rows with a metric name.
   - Strong: series identity as (metric_name, label_set_hash, tenant_id) -> 64-bit `series_id`, Gorilla-compressed chunks, Roaring Bitmap inverted index for label filters, and rollup chunks with resolution and window metadata.

5. **Architecture (20%)**
   - Weak: one database box doing ingest, query, and alerts.
   - Strong: the DESIGN's split - gateway with write-time cardinality guard, Kafka buffer partitioned by tenant+metric, WAL-backed TSDB writer, tiered hot/warm/cold storage, and a dedicated alert evaluator decoupled from the query path.

6. **Reliability + correctness (20%)**
   - Weak: "Kafka makes it durable; retries handle failures."
   - Strong: walks the failure traces - writer crash (replay from last committed offset, idempotent chunk insert discards duplicates), evaluator outage (checkpoints replay missed windows), tenant storm (per-tenant partitions and caps) - and explains late-data and partial-result semantics honestly.

7. **Communication (10%)**
   - Weak: recites Prometheus features.
   - Strong: states what is dropped (some dynamic labels, exact raw history past 7 days) as plainly as what is kept, and prices the cost-vs-precision trade-offs.

## Score bands (0-35)
- **30-35:** Strong hire; strong handling of cardinality and alert correctness.
- **22-29:** Hire; mostly complete with minor query-path omissions.
- **15-21:** Lean no-hire; weak on time-series constraints.
- **<15:** No-hire; generic logging-style design presented as metrics platform.

## Common Red Flags

- Cardinality mentioned only as a scaling footnote, not an enforced contract.
- Compression ratios quoted as constants for arbitrary data.
- Alert evaluation sharing the dashboard query path with no SLA isolation.
- No answer for late data, duplicate notifications, or partial results.

## Related content
- [Monitoring and Observability](../../03-hld-concepts/monitoring-observability/THEORY.md)
- [Realtime Metrics Platform (Advanced)](../realtime-metrics-platform/)

## Beginner vs Staff

### Beginner
- Scores 2 on framing and API, loses reliability depth.
### Staff
- Scores 2 throughout and volunteers the failure traces, the tier-cost arithmetic, and the "what we deliberately drop" framing without prompting.
