# Instagram Core - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies media posting, follow graph behavior, feed reads, invalid mutations, and idempotency scope |
| Service boundaries | 25% | Separates `MediaPostService`, `FollowGraphService`, `FeedComposer`, and `MediaStorageGateway` responsibilities |
| Feed correctness | 25% | Produces deterministic timeline snapshots from posts and follow relationships without leaking invalid state |
| Read/write performance | 20% | Explains O(1)/O(log n) writes, indexed lookups, and bounded-window feed reads |
| Extensibility and communication | 15% | Walks v1 to v3 from in-memory model to repositories, storage gateway, thread safety, and replay-safe mutations |

### What each level looks like

**Requirements clarity.** Weak: starts coding a feed with no questions. Solid: asks about private accounts and pagination. Strong: also asks what a retried post should do and what counts as a celebrity.

**Service boundaries.** Weak: one class holds posts, follows and feeds. Solid: separate post and follow services. Strong: adds `FeedComposer` as the read side and `MediaStorageGateway` as an injected dependency.

**Feed correctness.** Weak: offset paging and no privacy check. Solid: timestamp cursor and newest-first order. Strong: a cursor with a post id tie-break, a de-duplicating merge of pushed and pulled posts, and a private-author filter after the merge.

**Read and write performance.** Weak: scans every post on each read. Solid: push to follower lists. Strong: push below a threshold, pull above it, and says plainly that the unit's celebrity pull is a scan of all posts.

**Extensibility and communication.** Weak: cannot explain v2 versus v3. Solid: names the storage gateway and the idempotency store. Strong: names the failure cases: key claimed but post rolled back, unfollow filtered at read time, one-process limits.

### Worked scoring example

A candidate with strong service boundaries (25 points) and feed correctness (25 points), but who never mentions retries, might score near 3 out of 5 overall (illustrative). Adding idempotency and rollback discussion moves the last two dimensions up.

## Performance bands
- `1/5`: blends posting, storage, follows, and feed composition into one mutable service.
- `3/5`: working in-memory posting and follows with basic feed reads but weak idempotency or boundary handling.
- `5/5`: clean service split with deterministic feeds, validated mutations, indexed reads, and explicit v3 replay/concurrency tradeoffs.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
