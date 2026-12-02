# Observability: Theory for System Design Interviews

## What is it?

Observability is the ability to understand what a running system is doing, and why, from the data it emits, without shipping new code to find out. In practice that data is three signals: **metrics** (numbers over time), **logs** (discrete events), and **traces** (one request's path across services). Alerts and dashboards are built on top of them.

This folder holds the deep dive on [distributed tracing and OpenTelemetry](distributed-tracing-opentelemetry.md). The broader overview of the three pillars lives in [Monitoring & Observability](../monitoring-observability/). This page sets the reasoning framework and the numbers you use in an interview.

## Why do we need it?

In a monolith one stack trace explains a failure. In a system of thirty services, a slow checkout can come from any hop, and each service's own dashboard can look healthy. Observability answers three questions fast:

1. **Is something wrong?** (alerting on user-visible symptoms)
2. **Where is it wrong?** (traces and per-service metrics)
3. **Why is it wrong?** (logs and high-cardinality attributes on traces)

## How it works

### The three signals

| Signal | Shape | Cost grows with | Best for |
|---|---|---|---|
| Metrics | Pre-aggregated numeric series | Number of distinct label combinations (cardinality) | Alerts, trends, capacity planning |
| Logs | Timestamped event records | Event volume and size | Detailed forensics of one event |
| Traces | Tree of timed spans per request | Requests times spans, unless sampled | Finding which hop is slow or failing |

### What to measure

- **RED for services:** request Rate, Error rate, request Duration. Use percentiles, never averages: a p50 of 40 ms can hide a p99 of 3 seconds.
- **USE for resources:** Utilization, Saturation, Errors for CPU, memory, disks, queues, and connection pools.
- **SLOs:** pick a target such as 99.9 percent of requests succeed over 30 days. That is an error budget of 0.1 percent, which is about 43 minutes of full outage per 30 days (30 x 24 x 60 x 0.001 = 43.2).

### Alerting on burn rate

Alerting when the error rate crosses a fixed line is noisy. Alert on how fast the budget burns. A burn rate of 1 uses the budget exactly over the window. A burn rate of 14.4 sustained for one hour consumes about 2 percent of a 30-day budget, which is a reasonable "page now" threshold. A slow burn of 1 to 3 over a day or more opens a ticket instead of waking someone.

### Worked example: telemetry volume

Assume 20,000 requests per second, 12 spans per request, and about 500 bytes per span. Full tracing produces 20,000 x 12 x 500 = 120 MB per second, which is about 10 TB per day. Head sampling at 1 percent cuts that to roughly 100 GB per day. Tail sampling that keeps every error and every trace slower than 1 second, plus 1 percent of the rest, keeps the traces you will actually open while the collector tier buffers spans for a short window (commonly 30 to 60 seconds) before deciding.

## Trade-offs

| Decision | Option A | Option B |
|---|---|---|
| Sampling | Head-based: cheap, decides before the outcome is known | Tail-based: keeps the interesting traces, needs buffering and routing by trace ID |
| Metric labels | Few labels: cheap, coarse | Many labels: precise, cardinality can explode storage |
| Log retention | Long: full history, expensive | Short plus sampling: cheap, gaps in old incidents |
| Instrumentation | Auto-instrumentation: fast to adopt | Manual spans: precise business context, more work |

## When to use

From the first production service. Metrics and structured logs on day one, tracing as soon as a request crosses a second service.

## When NOT to use

Do not collect everything "just in case". Per-user IDs as metric labels, debug logs left on in production, and unsampled traces at high traffic cost more than they teach.

## Common pitfalls

- Alerting on causes (CPU at 80 percent) instead of symptoms (checkout errors).
- Averages instead of percentiles, which hides the slowest users.
- Unbounded metric labels such as user ID or request URL with IDs inside, which creates millions of series.
- Dropping the trace ID from logs, so logs and traces cannot be joined.
- Monitoring that depends on the same infrastructure it is watching.

## Key Takeaways

- Metrics tell you that something is wrong, traces tell you where, logs tell you why.
- Define SLOs first, then alert on error-budget burn rate rather than raw thresholds.
- Control cost with sampling and label discipline before the bill forces it.
- Put the trace ID in every log line.

## Related concepts

[Distributed Tracing and OpenTelemetry](distributed-tracing-opentelemetry.md), [Monitoring & Observability](../monitoring-observability/), [Interview Q&A](INTERVIEW-QA.md), and [Resilience](../resilience/) for the failures observability is meant to catch.

## 📊 Diagrams

- [Telemetry pipeline](./diagrams/telemetry-pipeline.mmd) - shows services emitting metrics, logs, and traces through a collector tier with tail sampling into separate stores, with SLO burn-rate alerts reading the metrics store.
