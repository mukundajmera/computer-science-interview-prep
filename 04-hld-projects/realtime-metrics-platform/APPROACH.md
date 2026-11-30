# Design Approach for Real-Time Metrics Platform

A time-boxed plan for the interview, plus the decision table that frames the deep dives. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md). (Scenario: 1M points/sec steady, 3M peak; dashboard p95 < 300ms; alerts p95 < 60s after window close.)

## Interview flow
1. Clarify SLA split: dashboard freshness vs alert correctness.
2. Quantify ingest pressure and cardinality budget.
3. Define ingestion, query, and alert contracts.
4. Walk stream architecture with replay and lateness handling.
5. Close with tiered retention and tenant-isolation trade-offs.

## Time-Boxed Plan (45 Minutes)

| Segment | Time | Content |
|---------|------|---------|
| Requirements + SLA split | 0-6 min | Fresh dashboards vs correct alerts; durability before visibility |
| Sizing | 6-12 min | 1M/3M points per sec, 2M series per tenant, fan-out <= 64 shards |
| Contracts | 12-19 min | Ingest ack semantics, query API, alert rule model |
| Stream architecture | 19-31 min | Queue-ack ingestion, event-time windows, watermarks, rollups |
| Replay + lateness | 31-38 min | Backfill without double-counting, corrected alert transitions |
| Tenancy + wrap-up | 38-45 min | Cardinality budgets, noisy-neighbor isolation, retention tiers |

## Baseline vs advanced decision
- Start from [Metrics Monitoring](../metrics-monitoring/) baseline.
- Add advanced controls only when scale/latency constraints require them:
  - event-time semantics + allowed lateness
  - stream replay and compensation paths
  - stronger tenant controls and cardinality governance

## Decision table

| Decision | Chosen | Alternative | Trade-off accepted |
|:---------|:-------|:------------|:-------------------|
| Ingest acknowledgement | After durable queue append (p99 < 2s) | After TSDB materialization | Dashboards show a small freshness lag; durability is protected by queue replay |
| Window semantics | Event-time windows with watermarks | Gateway receive-time | Late points handled by policy, not ignored; alert delay measured from watermark close (p95 < 60s) |
| Late data | Bounded allowed lateness + corrected transitions | Drop late points | Occasional `corrected` alert states, deduped by `(rule_id, window_start, severity)` |
| History | Tiered rollups: 7d raw, 30d 1m, 13mo 5m/1h | All raw forever | Older queries lose resolution; cost stays bounded |
| Query routing | Fan-out capped at 64 shards by tenant/metric/time | Global scatter-gather | Hot queries stay p95 < 300ms; wide queries route to rollups |
| Cardinality | Per-tenant budgets (default 2M active series), reject/quarantine overflow | Unlimited label sets | Some label sets refused; the TSDB survives tenant misconfiguration |

## Numbers to Have on Call

- Ingest: 1M points/sec steady, 3M peak; ack p99 < 2s after durable queue append.
- Freshness chain: validation p95 < 40ms, processor lag p95 < 15s, TSDB visibility p95 < 10s.
- Queries: p95 < 300ms dashboards, <= 64 shards per query, `partial=true` when a shard degrades.
- Alerts: event-time windows, p95 < 60s from watermark close to notification handoff; rule versions pinned per window.

## Beginner vs Staff

### Beginner
- Designs the happy-path pipeline and treats late data as an afterthought.
### Staff
- Opens with the SLA split, acks at the queue on purpose, and can defend every late-data and replay decision from the alert-correctness requirement.
