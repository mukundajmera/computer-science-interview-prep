
# Live Comments LLD

## Problem Statement

Low-latency comment ingestion, fanout, replay, and reconnect state.

### Scope and users

The unit covers one process that accepts comments for a live stream, delivers them to the sessions watching that stream, and lets a session that joins or reconnects catch up from a bounded window of recent comments. Authors post, viewers receive, and an operator wants rejected comments to stay out. Transport (WebSockets), a broker such as Redis and long-term storage are outside the code, which uses interfaces and in-memory fakes.

### Example scenarios

1. A viewer joins stream `s1`. The service registers the session and returns the last 50 stored comments (v2 and v3, in both languages).
2. An author posts a comment that contains a blocked word. The moderation step rejects it, so it is not delivered and not stored.
3. A viewer reconnects with the cursor `1` after the ring has moved on. The replay starts with a gap marker and then the oldest comments still held.

---

## Functional Requirements

1. Support core operations with clear request/response contracts.
2. Validate mutations and reject invalid transitions.
3. Provide read views for latest state and recent activity.

### Detail on each requirement

- **Ingest.** Python v1 applies a sliding-window rate limit per user (default 5 comments per 1.0 second window, `comment_ingress_service.py`). Java v1 has no rate limit: it keeps one ring buffer per video and reads it with `getRecent` and `getSince`. In v2, moderation runs before fanout in both languages. In v3 the idempotency claim runs first, then moderation, then the store write and broadcast (Python `comment_ingress_service_v3.py` lines 34-42, Java `CommentIngressServiceV3.java` lines 49-58).
- **Fanout.** A comment goes to every session registered for the stream. In the v2 pub/sub (both languages) a connection that fails on send is skipped and does not stop delivery to the others.
- **Replay.** In v2 (both languages) each stream keeps a ring buffer of recent comments. A cursor is a sequence number, and a cursor older than the ring gives a gap marker.
- **Sessions.** `register` and `unregister` track who is on which stream.
- **Retries (v3).** A repeated idempotency key within 60 seconds is refused.

## Non-Functional Requirements

1. Deterministic behavior for repeated requests (idempotency support in v3).
2. Thread-safe structure for concurrent access in scaled versions.
3. Extensible interfaces for alternate persistence/backing stores.

### Targets and constraints

- In v2, replay order follows the per-stream sequence number, which is the ring buffer's counter.
- Replay memory is bounded by the ring capacity per stream.
- One slow or broken subscriber must not block unrelated subscribers.
- Standard library only, in memory, one process.

### Out of scope

Real sockets, a message broker, durable storage, ranking, and cross-region ordering.

## Core Types

- `CommentIngressService`
- `CommentFanoutService`
- `CommentReplayStore`
- `LiveSessionRegistry`

## Version Roadmap

- `v1-basic`: in-memory baseline.
- `v2-extended`: abstraction boundaries and richer query flows.
- `v3-optimized`: distributed-friendly interfaces and idempotency hooks.
