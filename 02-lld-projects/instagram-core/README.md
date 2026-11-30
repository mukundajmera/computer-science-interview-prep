
# Instagram Core LLD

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

Photo/video posting and feed composition for follow-graph timelines: creating media posts, maintaining the follow graph, and composing a consumer's feed from the accounts they follow, with deterministic pagination and safe deletion.

The core types you will meet in the code are `MediaPostService`, `FollowGraphService`, `FeedComposer`, and `MediaStorageGateway`.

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

Expect questions on feed composition for the follow graph (fanout thinking at LLD scale), deterministic pagination, deletion semantics, and idempotent publishing (the v3 deduplication-key hook for retried post creations).

## Key Invariants

- A post appears in a follower's feed at most once, even when the client retries publishing (v3 deduplication keys).\n- Pagination is deterministic: the same feed query with the same cursor returns the same page.\n- Deletion is safe: removing a post does not leave dangling references in composed feeds.\n- Mutations are validated; invalid state transitions are rejected, not applied.

## Study Checklist

- [ ] Trace one post creation from service call to composed feed in v1.\n- [ ] Explain how the follow graph is represented and queried.\n- [ ] Walk the deterministic pagination path and name what makes it deterministic.\n- [ ] Show where v3's idempotency hook intercepts a retried publish.\n- [ ] Name one consistency trade-off the feed composer accepts and why.

## What Interviewers Probe

- How does feed composition change as a user's follow count grows?
- What makes pagination deterministic, and what would break it?
- How does v3 dedupe a retried publish without a database?
- Where would this in-memory design first need an external store?

## Common Mistakes

- Composing feeds eagerly for every follower on every post without considering fanout cost.
- Forgetting deletion: composed feeds must not surface removed posts.
- Non-deterministic pagination (e.g., tie-breaking on unstable fields) that shifts items between pages.
- Treating publish retries as new posts before v3's dedup hook exists.

## Java/Python Parity

Both language trees implement the same contracts and the same version roadmap. When preparing, pick one language, then verify the other agrees on behavior; interviewers may probe cross-language consistency of the design, not syntax.
