# Real-Time Metrics Platform — Common Pitfalls

## 1. Treating all time windows the same
Using one store/query strategy for both last 5 minutes and last 90 days causes either cost blowups or poor latency.

## 2. Ignoring cardinality limits
Unbounded tags (request_id, user_id, trace_id) can collapse the system.

## 3. No event-time policy
Without watermark/late-data handling, alert correctness is unreliable.

## 4. Weak ingestion contracts
Missing batch/idempotency constraints causes duplicate or inconsistent points.

## 5. Alert flapping
No debounce/cooldown policy leads to noisy, low-trust alerting.

## 6. Missing backpressure plan
Assuming sinks always keep up ignores real spike behavior.

## 7. Cost-blind retention
Keeping full-resolution raw data indefinitely usually fails budget constraints.

## 8. Querying raw points for long windows
A 90-day dashboard should hit rollup tiers, not full-resolution raw data; otherwise the p95 < 300ms hot-window budget and storage costs both break. At 1M points/sec steady, a single day is 86.4B points, so scanning raw history per query is not a plan. Precompute rollups (minute/hour resolution) as part of the retention pipeline and route long-range queries to them. The tell in an interview is a single query layer with no tier awareness: every window, from 5 minutes to 90 days, is answered the same way, at the same resolution, from the same store.

## 9. No tenant isolation on ingest spikes
One tenant's burst can starve shared ingestion and delay everyone else's alerts; per-tenant quotas bound the blast radius. Enforce quotas and per-tenant cardinality budgets at ingestion, queue tenants independently where feasible, and surface which tenant was throttled on the operator view instead of letting the platform slow down silently.

## 10. No series-expiry hygiene
Stale label combinations (dead hosts, retired deploy versions) accumulate as live series forever, inflating memory and slowing label scans. Expire series that have seen no points within a bounded window and report expiry counts to operators. Candidates who size storage only from points/sec miss this: series churn, not raw point volume, is what ages badly without hygiene. A deployment that doubles its label values doubles its live series even at flat ingest, which is why budgets track series per tenant and metric, not just points per second of ingest volume arriving at the ingestion gateway each second.

---

## Top-K Variant Pitfalls

- Executing global top-K scans at query time.
- No late-event policy, causing unstable ranking windows.
- Ignoring partition skew from viral IDs.
