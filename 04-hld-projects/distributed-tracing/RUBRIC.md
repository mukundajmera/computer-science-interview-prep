# Interview Rubric: Distributed Tracing

Scored criteria with what weak and strong answers look like. Total 100 points; 70+ is a hire signal, 85+ is strong hire. Anchored to [DESIGN.md](./DESIGN.md).

## 1. Requirements Handling (15 pts)
- **Weak (0-5):** Says "store logs somewhere". Misses the write-heavy nature (1M spans/sec), ignores the < 2ms application overhead constraint, no mention of sampling.
- **Strong (12-15):** Extracts all four load-bearing constraints - 1M spans/sec ingestion, 14-day hot retention, < 2ms tail-latency overhead, near-100% write ratio - and asks about query patterns (by trace ID, service, duration, tags) before designing.

## 2. Context Propagation & Data Model (15 pts)
- **Weak (0-5):** Mentions passing "an ID" between services; no parent-child structure.
- **Strong (12-15):** References the W3C Trace Context standard (`traceparent` header), explains trace ID / span ID / parent span ID forming a DAG, and handles propagation across async boundaries (message queues), not just HTTP.

## 3. Architecture & Patterns (20 pts)
- **Weak (0-7):** Direct synchronous writes from applications to a database; the DB is a single point of failure and the app blocks on it.
- **Strong (16-20):** The full pipeline: local sidecar for async batching (meets the 2ms budget), ingestion gateway, Kafka as a durable shock absorber, stateful workers, columnar storage. Justifies each hop with the constraint it serves.

## 4. Sampling Knowledge (20 pts)
- **Weak (0-7):** "Sample 1% to save space"; cannot say what is lost or how tail sampling works.
- **Strong (16-20):** Articulates head vs tail sampling with both cost sides: head is cheap but blind to rare errors; tail keeps every error/p99 trace but needs 100% transmission and stateful whole-trace buffering. Knows tail sampling requires `trace_id`-partitioned routing so one worker sees the whole trace, and can estimate the worker memory a 30-second window implies.

## 5. Failure & Bottleneck Handling (20 pts)
- **Weak (0-7):** No answer for "the database is slow"; treats crashes as someone else's problem.
- **Strong (16-20):** Walks both documented failure traces: ClickHouse degradation (workers pause, Kafka absorbs, backlog drains, zero loss) and worker crash (consumer-group rebalance, in-memory sampling state lost, brief documented window of fragmented traces). Adds at-least-once replay handling via `(trace_id, span_id)` dedup with `ReplacingMergeTree`.

## 6. Capacity & Operations (10 pts)
- **Weak (0-3):** No numbers, or numbers that contradict the design (e.g., gigabytes of daily ingest).
- **Strong (8-10):** Reproduces the estimation chain: 1M spans/sec x 600B = 600 MB/s = ~51.84 TB/day, ~145 TB hot storage after 5x columnar compression, 99.9% write ratio - and uses the numbers to justify technology choices.

## 7. Bonus: Query & Visualization Design (up to +5 pts)
- **Weak (0):** No thought given to how a developer finds one trace in 51 TB/day.
- **Strong (+3 to +5):** Designs the query side: direct lookup by `trace_id` against the sort key, tag predicates (`http.status_code`, `user_id`) against indexed map columns, and DAG reconstruction ordered by causal parent-child bounds rather than raw timestamps.

## Score Bands

- **85-100 (strong hire):** Covers all six criteria, volunteers the failure traces and capacity math unprompted, and states trade-offs as costs, not slogans.
- **70-84 (hire):** Solid architecture and sampling knowledge; needs prompting for failure handling or numbers.
- **50-69 (lean no):** Reasonable diagram but no sampling depth, no failure story, or no propagation standard.
- **Below 50 (no hire):** Missing context propagation entirely, or an architecture that blocks the application or loses data on any storage hiccup.

## Level Expectations

- **Mid-level candidate:** Should reach criteria 1-3 fluently and know head vs tail sampling exists, even if the stateful-routing implication needs a hint.
- **Senior candidate:** Should own criteria 4-5: whole-trace buffering, `trace_id` partitioning, replay dedup, and both failure traces with detection signals.
- **Staff candidate:** Should extend into criterion 6 plus the rubric edges - clock skew, tenant isolation, and observability of the pipeline itself - and frame each as an explicit cost decision.

## Scoring Notes

- Deduct for: inventing requirements (multi-region active-active with no prompt), choosing Elasticsearch without addressing write throughput, or proposing tail sampling without stateful routing.
- Bonus signals: clock-skew handling in DAG assembly, per-tenant isolation discussion, observability of the tracing pipeline itself.

## Beginner vs Staff

### Beginner
- Reaches criteria 1-3 only; sampling is a footnote.
### Staff
- Treats 4-6 as the differentiators they are: sampling economics, crash-window honesty, and capacity math are what separate a diagram from a design.
