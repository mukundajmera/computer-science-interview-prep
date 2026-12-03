# Instagram Core - Common Pitfalls

## Common pitfalls
1. Treating media upload, post mutation, follow graph updates, and feed composition as one class.
2. Building feeds from mutable post objects instead of stable snapshots.
3. Ignoring idempotency for repeated create-post or follow/unfollow requests.
4. Returning unbounded feeds without explaining the bounded window read path.
5. Hiding the storage gateway behind in-memory fields in the v2/v3 discussion.

### Mistakes seen in practice

6. **Using an offset cursor.** A new post shifts every item down by one, so page 2 repeats the last item of page 1. Notice it when a test inserts a post between page reads. Fix: use the `timestamp_postId` cursor with a tie-break on the post id.
7. **Pushing celebrity posts.** A threshold of 10 followers means 10 appends, but 1,000,000 followers means 1,000,000 appends per post (illustrative numbers). Notice it when write latency grows with follower count. Fix: pull those authors at read time and merge.
8. **Trusting an unfollow to clean up feeds.** `unfollow` only edits the follow sets, so old posts remain in the stored feed lists until a read filters them. Notice it by checking the list size after an unfollow. Fix: say that the read filters, and name a background sweep for memory.
9. **Forgetting the rollback side of idempotency.** The key is claimed before the post is written. If fan-out fails and the post is rolled back, the key is still claimed. Fix: release the key in the failure path, or key the claim on the committed result.
10. **Leaking a private author.** Filtering only the standard feed lets a celebrity's private posts arrive through the pull path. The composer applies the private check after the merge, which covers both paths.

A candidate usually makes these mistakes by designing for the happy path first. Ask what happens on retry, on failure and on a very large follower count before drawing classes.

## Why these fail interviews
- They blur the project docs' named service boundaries.
- They make repeated requests and concurrent reads produce surprising results.
- They skip the stated complexity goal for indexed lookup and bounded list reads.

## Mitigations
- State which service owns media, follow edges, feed assembly, and storage integration.
- Treat `Snapshot` as the read model and `Mutation` as the write intent.
- Require stable request identifiers for replay-safe v3 mutations.
- Keep feed APIs paginated or windowed and explain the index used to serve them.

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Scoring rubric](./RUBRIC.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
