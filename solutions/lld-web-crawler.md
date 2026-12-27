# Web Crawler — LLD

## The problem in one minute

Design the low-level components of a concurrent, bounded web crawler running against an injected offline graph with cycles. The core invariant is visiting each normalized, permitted URL exactly once without real outbound network calls, using exact visited confirmation on top of a Bloom filter so false positives never drop valid URLs.

## Requirements to confirm

- **Functional:** Accept seed URLs into `URLFrontier`, canonicalize and filter URLs via `PolicyEngine` (robots.txt and politeness rules), extract links with `HTMLParser`, and persist crawled content in `DocumentStore`.
- **Non-functional:** Enforce deterministic, exact-once traversal on cyclic graphs; forbid real outbound HTTP requests; bound queue sizes, redirect depth, and per-host concurrency; reject malformed URLs and respect cancellation cleanly.

## Core design

Six components divide responsibilities: `URLFrontier`, `WorkerQueue`, `HTMLParser`, `DNSResolver`, `DocumentStore`, and `PolicyEngine`. `FetcherWorker` threads pull tasks from `URLFrontier`, check robots and politeness rules in `PolicyEngine`, canonicalize URLs, and traverse the injected offline graph. Extracted links are deduplicated and re-enqueued if permitted.

Three patterns organize the pipeline: **Producer-Consumer** decouples URL extraction from fetching, **Strategy** swaps crawl policies (such as breadth-first vs. depth-first), and **Singleton** coordinates global duplicate tracking. For thread safety, `ConcurrentHashMap` and `ReentrantLock` with timeouts protect mutable state, while a memory-efficient Bloom filter sits in front of an exact visited confirmation layer that acts as the source of truth.

## Key trade-offs

- **Bloom filter + exact visited confirmation vs. Bloom filter alone:** A standalone Bloom filter risks false positives that silently skip unvisited URLs; pairing it with exact confirmation preserves memory efficiency while guaranteeing exact-once coverage.
- **Bounded queues and redirect limits vs. unbounded frontier:** Strict caps on queue depth, redirect hops, and per-host concurrency prevent memory exhaustion and runaway cycles at the cost of dropping excess work.
- **Pluggable crawl `Strategy` vs. hardcoded BFS:** Strategy objects let callers switch between breadth-first and depth-first traversal without touching worker threads.

## Failure modes and follow-ups

- **Cyclic graph infinite loops:** Without canonicalization and exact visited tracking, URL cycles and query-string aliases re-enqueue endlessly; `v2-extended` adds pluggable URL normalization to collapse equivalents.
- **Redirect loops and malformed URLs:** Unchecked redirects can trap workers; the fetch pipeline enforces a strict redirect depth limit and immediately drops malformed URLs.
- **Per-host saturation and cancellation:** `v3-optimized` partitions queues and enforces per-host concurrency limits plus cancellation checks so a slow host or shutdown signal never starves the worker pool.

## Go deeper

To view the complete coach answer and version evolution (`v1-basic` to `v3-optimized`), see the [Strong Answer](../02-lld-projects/web-crawler/STRONG-ANSWER.md).
