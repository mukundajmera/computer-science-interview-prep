# Real-Time Metrics Platform — Follow-Ups

Grouped by the level at which a strong answer becomes expected, with the direction a good answer takes. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md). (Scenario: 1M steady / 3M peak points per sec, 2M series per large tenant, alerts p95 < 60s after window close.)

## Mid level

1. **Why acknowledge ingestion after the queue append instead of after the TSDB write?**
   - **Expected direction:** It decouples durability from materialization. The client gets a fast ack (p99 < 2s) once the point is safely on the durable queue; the TSDB can lag, degrade, or be rebuilt entirely from replay. Synchronous materialization would make every TSDB slowdown a user-visible ingest outage.
   - **Probe:** "What does the user lose?" (A small freshness lag on dashboards - acceptable because dashboards tolerate it and alerts measure delay from watermark close, not from ack.)

2. **What are your late-data and out-of-order handling bounds?**
   - **Expected direction:** Event-time windows with watermarks; a bounded allowed-lateness policy. Points inside the bound update the window and may emit a `corrected` alert transition (deduped by `(rule_id, window_start, severity)`); points outside the bound are counted for audit but cannot reopen a closed window. Receive-time windowing is the rejected alternative - it silently miscounts under disorder.

3. **Why does alert evaluation use event time rather than gateway receive time?**
   - **Expected direction:** A burst of delayed points would otherwise pile into the wrong windows and page on phantom breaches. Event time ties the window to when things happened; the watermark defines when a window is complete enough to evaluate, and the p95 < 60s alert-delay SLA is measured from watermark close.

## Senior level

1. **How do you guarantee alert correctness during replay/backfill?**
   - **Expected direction:** Replay feeds through the same event-time pipeline, but committed windows are protected: aggregation state is rebuilt idempotently (upserts keyed by tenant/metric/window, never blind increments), notifications dedupe on `(rule_id, window_start, severity)`, and rule updates are versioned with each window pinned to the rule version that was live - so a backfill never double-counts and never re-pages for old windows.

2. **What does 10x ingest do to partitioning and query fan-out?**
   - **Expected direction:** Queue partitions and stream processors scale horizontally; the pinch moves to query fan-out and cardinality. The <=64-shard hot-query budget forces finer routing by tenant/metric/time bucket, and 10x volume pushes more query classes down to rollups. Cardinality budgets must tighten or the active-series count - not the point rate - becomes the real scaling wall.

3. **How do you isolate noisy tenants without global impact?**
   - **Expected direction:** Defense in layers: tenant quotas and burst controls at the gateway, per-metric cardinality budgets with reject/quarantine before series hit the TSDB, shard routing that pins tenants so one tenant's hot shards are not everyone's, and `partial=true` degraded reads so a single tenant's outage never blanks other tenants' dashboards.

4. **How do you migrate from baseline metrics monitoring to this design safely?**
   - **Expected direction:** Dual-path rollout: run the new ingestion alongside the old, shadow-compare dashboards and alert firing on a tenant cohort, migrate tenants by size (small first), and keep the old path as the rollback until replay parity is proven. The migration itself must respect the same no-double-count rules as a backfill.

## Staff level

1. **The watermark is wrong - too aggressive, closing windows early. What breaks and how do you detect it?**
   - **Expected direction:** Late points fall outside allowed lateness and get excluded, so windows undercount silently and alerts fire on partial data. Detection: track late-point drop rate per tenant/metric and alert on it; the fix is watermark tuning plus a corrected-transition pass, not a pipeline change.

2. **Design the Top-K (trending) variant's trade-offs.**
   - **Expected direction:** Exact Top-K under high skew needs per-item counters that explode memory; switch to approximate heavy-hitter structures with bounded error, where rank stability at the top - not exact tail counts - is the acceptance criterion. Watermark policy changes: a trending surface finalizes windows on rank stability, not just aggregate completeness.

3. **What is the cardinality explosion failure, end to end?**
   - **Expected direction:** A tenant ships a label with unbounded values (user IDs as labels). Active series explode, TSDB write amplification and index memory blow up, hot queries fan past 64 shards, and every tenant degrades. The budget system must reject or quarantine the offending label set at validation (p95 < 40ms path), before it reaches storage - and the tenant sees a clear cardinality API (`GET /tenants/{id}/cardinality`) to find their own leak.

4. **Why tiered retention instead of keeping raw points for 13 months?**
   - **Expected direction:** Cost and query routing. At 1M-3M points/sec, 13 months of raw data is an enormous store that no dashboard query actually needs at full resolution. 7 days raw, 30 days of 1-minute rollups, 13 months of 5m/1h rollups keeps every realistic query class inside the <=64-shard budget; the query layer routes wide windows to coarser tiers automatically.

## Top-K Variant Follow-Ups
1. How would you maintain exact Top-K under high skew without exploding memory?
2. When would you switch to approximate heavy-hitter algorithms, and what error bounds are acceptable?
3. How do watermark policies change ranking stability for a YouTube-like trending surface?

## Interviewer probes to prepare

- "A tenant deploys a change and their point rate triples in a minute. Walk the system's response, component by component." (Gateway burst controls absorb/reject, queue absorbs what passes, quota alerts fire, other tenants unaffected by design.)
- "Your alert evaluator falls 10 minutes behind. What do users see, and what happens when it catches up?" (Alert-delay SLA breached; catch-up evaluates closed windows in order, dedupe keys prevent duplicate pages, corrected transitions fire only where state actually changed.)
- "Why not evaluate alerts on the query path against the TSDB?" (Couples page latency to query latency and re-reads data the stream already has; dedicated evaluators over event-time windows are cheaper and correctness is pinned to watermarks, not to query timing.)

## Beginner vs Staff

### Beginner
- Answers with stream-processing vocabulary.
### Staff
- Answers from the semantics: whose clock, when a window closes, what replay may and may not change, and who gets paged.
