# Instagram Core - Follow-Up Questions

## Follow-up questions
1. How would you make post creation idempotent if the client retries the same request?
2. Where should media validation happen relative to `MediaStorageGateway`?
3. How would `FeedComposer` change for fanout-on-write versus fanout-on-read?
4. What indexes are needed to serve recent posts for a bounded feed window?
5. How would follow/unfollow mutations stay safe under concurrent requests?

### Strong-answer outlines

1. **Idempotent post creation.** Ask the client for a key, claim it before writing, and refuse a repeat. The v3 services do this with `IdempotencyStore.claim(key, 60_000)`, a 60 second window. Trade-off to name: a longer window blocks more retries, a shorter one lets a late retry create a duplicate.
2. **Media validation versus storage.** Validate type and size before `MediaStorageGateway.put`, so bad input never costs a storage write. Trade-off: early checks are cheap, but only the storage side can confirm the bytes arrived.
3. **Push versus pull.** Pushing makes reads cheap and writes cost one append per follower. Pulling makes writes cheap and reads scan the author's posts. The code pushes for authors under the threshold and pulls for the rest.
4. **Indexes for a bounded window.** Keep a per-author list ordered by timestamp, so a page is a slice from the cursor. The unit's `compose_feed` instead scans all posts for celebrity authors, which is O(P) in the number of posts. Say that this is the point where an index would be added.
5. **Concurrent follow and unfollow.** Sets make each call idempotent. The Java v3 feed lists are `CopyOnWriteArrayList`, while the Python v3 lists are plain lists with no lock in the code.

### Extra probes

- "What happens to the idempotency key if the fan-out fails and the post is rolled back?" In both languages the key is claimed before the write and is not released in the rollback path, so a retry with the same key inside the window returns false. Name this and propose releasing the key on failure.
- "Do posts stay in a follower's list after an unfollow?" In the code they stay in the stored list and are filtered at read time, because `unfollow` only edits the follow sets.

## Variants and extensions
1. Private accounts and follow-request approval.
2. Like/comment counters on media posts.
3. Media-processing status before posts become feed-visible.
4. Personalized ranking strategy plugged into feed composition.

## Interviewer probes to prepare
- "Which object is the canonical write model and which is the read snapshot?"
- "What is the idempotency key for a post mutation?"
- "What changes when the media store is no longer in memory?"

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Common pitfalls](./PITFALLS.md)
