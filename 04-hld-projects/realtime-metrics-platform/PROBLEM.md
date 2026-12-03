# Real-Time Metrics Platform

> **See also:** [Metrics Monitoring](../metrics-monitoring/PROBLEM.md) - this project is the advanced sibling (higher ingest, stricter real-time behavior, retention tiers); the baseline project covers the core monitoring loop with simpler constraints.

## Positioning

This project is the **advanced sibling** of [Metrics Monitoring](../metrics-monitoring/). Use this version when interview constraints require higher ingest rates, stricter real-time behavior, and richer stream-processing controls.

## Problem Statement

Design a real-time metrics platform that ingests high-volume telemetry, powers low-latency dashboards, and supports continuous alerting with retention tiers.

## Requirements and constraints

### Functional requirements
1. Ingest high-volume metric points (`name`, labels, timestamp, value).
2. Query recent and historical windows with aggregation support.
3. Evaluate alert rules continuously with bounded delay.
4. Enforce tenant quotas and cardinality controls.

### Non-functional requirements

| Requirement | Target |
|---|---|
| Availability | 99.95% |
| Ingest latency | p99 < 2s |
| Query latency | p95 < 300ms (hot window) |
| Throughput | 1M points/sec steady, 3M peak |
| Durability | No committed data loss |

### Example scenarios
1. **Triple peak**: ingest jumps from 1M to 3M points/sec; the backpressure plan (buffering, bounded lag, explicit drop policy) keeps p99 ingest latency inside 2s instead of unbounded queue growth.
2. **Late arrivals**: points land minutes late; the watermark/late-data policy decides whether they still count, so alert windows are correct and repeatable rather than timing-dependent.
3. **Mixed dashboard**: one dashboard queries a 5-minute hot window (p95 < 300ms) and a 90-day trend in the same view; the hot window reads raw data while the trend reads rollups, so the long-range query never touches the hot path's p95 < 300ms budget or its underlying raw store.

### Users and scope
- Service teams emit metric points through agents/SDKs and read dashboards; alerting rules run continuously against the stream.
- Scope is telemetry only: ingest, query, alerts, retention tiers. Logs and traces belong to the sibling observability extensions, and the baseline Metrics Monitoring project covers the simpler loop.

## Variant guidance
- Choose **Metrics Monitoring** for interview-baseline observability design.
- Choose **Real-Time Metrics Platform** when pushed on stream semantics, replay, and aggressive scale.

## YouTube Top-K Variant
- Variant prompt: maintain a rolling top-K videos list over configurable windows (e.g., 5m, 1h, 24h).
- Key extension: combine event-time windowing with late-arrival handling and deterministic tie-breaking.
- Interview focus: exact-vs-approximate ranking, hot-key skew mitigation, and window state recovery after failures.
