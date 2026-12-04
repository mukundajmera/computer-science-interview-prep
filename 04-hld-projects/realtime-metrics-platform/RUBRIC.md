# Real-Time Metrics Platform — Interview Scoring Rubric

| Dimension | Weight | Strong Signal |
|---|---|---|
| Requirements clarity | 10% | Distinguishes ingest/query/alert semantics |
| Estimation quality | 15% | Points/sec and retention math drive architecture |
| API design | 10% | Clean ingest/query/alert contracts with limits |
| Data model | 15% | Series identity + cardinality controls |
| Architecture | 20% | Clear hot/warm/cold separation |
| Deep dives | 20% | Time semantics, late data, alert correctness |
| Trade-offs & communication | 10% | Explicit alternatives with triggers |

## Score Bands

- **30-35**: Strong hire signal
- **22-29**: Hire, with limited depth gaps
- **15-21**: Lean no hire
- **<15**: No hire

## Estimation anchor (Estimation quality)
The unit's own rates: 1M points/sec steady is 1M x 86,400 = 86.4B points/day, and 3M peak triples that burst pressure. The strong signal is letting this math pick the architecture: retention tiers (raw hot, rolled-up warm/cold) because 86.4B points/day at full resolution is unaffordable, and per-tenant cardinality budgets because series count, not point count, is what collapses storage and query latency. A weak answer sizes only disk; a strong one sizes series, rollups, and the alert-evaluation delay budget (< bounded delay under late data) alongside disk.

## Common strong-answer behaviors

1. Quantifies ingest pressure before naming technologies.
2. Addresses cardinality and late events proactively.
3. Separates operational dashboards from historical analytics.
4. Explains alert correctness under delay/out-of-order arrivals.

---

## What separates the top band
A top-band answer treats time semantics as the core problem: it states an event-time policy (watermark, allowed lateness, what happens to points that arrive after the window closes) before drawing the pipeline, and it shows how alert rules stay correct when samples arrive out of order. It also separates serving paths: operational dashboards read the hot window at p95 < 300ms, while historical analytics read rollup tiers, so neither workload can degrade the other. It also names the failure it is designing against (backpressure when sinks lag at 3M points/sec peak) instead of assuming consumers keep up. Band 30-35 answers also tie each retention tier to a query class it serves, with a stated freshness cost per tier.

## Top-K Variant Signals

Strong answers for this variant should include:

1. Window model selection (all-time + tumbling baseline).
2. Late-event handling contract.
3. Precompute/cache strategy for top-K queries.
4. Write-path scaling and partitioning rationale.
