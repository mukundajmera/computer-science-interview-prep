
# Live Comments LLD

Interview-focused LLD module with Java/Python parity and progressive versions.

## Files

- [PROBLEM](./PROBLEM.md)
- [APPROACH](./APPROACH.md)
- [DESIGN](./DESIGN.md)
- [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md)

## Versions

- `java/v1-basic`, `java/v2-extended`, `java/v3-optimized`
- `python/v1-basic`, `python/v2-extended`, `python/v3-optimized`

## What This Module Covers

Low-latency comment ingestion, fanout, replay, and reconnect state for live streams: accepting a comment, broadcasting it to every viewer, and letting a reconnecting client catch up from a replay store without gaps.

The core types you will meet in the code are `CommentIngressService`, `CommentFanoutService`, `CommentReplayStore`, and `LiveSessionRegistry`.

## How to Study It

1. Read [PROBLEM](./PROBLEM.md) first: functional requirements, non-functional requirements, core types, and the version roadmap.
2. Read [APPROACH](./APPROACH.md) for the architectural stance: what the design optimizes for and which trade-offs it accepts.
3. Read [DESIGN](./DESIGN.md) for the class-level structure and the contracts between components.
4. Read [CODE-WALKTHROUGH](./CODE-WALKTHROUGH.md) last, with the code open, tracing one operation end to end.
5. Compare the same operation across v1, v2, and v3: the differences are the interview.

## Version Progression

- `v1-basic`: in-memory baseline with the core data structures and happy-path operations.
- `v2-extended`: abstraction boundaries, richer query flows, and safer state transitions.
- `v3-optimized`: distributed-friendly interfaces, thread-safe structures, and idempotency hooks.

## Interview Focus

Expect questions on fanout under thundering-herd spikes, replay-versus-live ordering on reconnect, WebSocket-style session state, and where consistency is deliberately traded for broadcast latency.

## Key Invariants

- A comment is fanned out to all live sessions for its stream exactly once per ingestion.\n- A reconnecting client replays missed comments in order, without duplicating ones already seen.\n- Invalid mutations are rejected at ingress; the fanout path never sees them.\n- Broadcast latency is prioritized over strict consistency, deliberately (see APPROACH).

## Study Checklist

- [ ] Trace one comment from ingress through fanout to a viewer's session.\n- [ ] Explain how the replay store serves a reconnecting client and how overlap with live fanout is handled.\n- [ ] Name the connection-tier scaling limit and the sticky-routing answer.\n- [ ] Show where session state lives and what happens when a node drops.\n- [ ] Identify what v3's idempotency hooks protect against.

## What Interviewers Probe

- One comment, one million viewers: walk the fanout path.
- How does a reconnecting client avoid duplicate comments?
- Why WebSockets over polling, and what does a node hold per connection?
- Which consistency guarantees are sacrificed for latency, and is that safe here?

## Common Mistakes

- Treating fanout as the sender's job: routing belongs in a pub/sub layer, not the ingress node.
- No replay path: reconnecting clients silently lose comments.
- Ignoring node limits for persistent connections until the first traffic spike.
- Requiring strict ordering everywhere; the design accepts latency-first trade-offs deliberately.

## Java/Python Parity

Both language trees implement the same contracts and the same version roadmap. When preparing, pick one language, then verify the other agrees on behavior; interviewers may probe cross-language consistency of the design, not syntax.
