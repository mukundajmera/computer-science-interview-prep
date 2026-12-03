# Live Comments - Follow-Up Questions

## Follow-up questions
1. How would `CommentIngressService` deduplicate a retried comment submission?
2. What cursor should a client send when reconnecting to a live session?
3. How large should the `CommentReplayStore` bounded replay window be?
4. What happens if fanout fails after the comment has been accepted?
5. How would you keep comment order deterministic across concurrent writers?

### Strong-answer outlines

1. **Deduplicating a retry.** Claim an idempotency key before doing work. v3 does `claim(key, 60_000)` and returns false for a repeat. Trade-off: the window must outlast the client's retry time, but a long window holds keys in memory. v2 has no such check: the Python `test_duplicates` sends the same text twice and expects two broadcasts, and the Java v2 `testDuplicates` expects the same two.
2. **Reconnect cursor.** The client sends the last sequence number it saw. The ring returns everything newer. If the cursor is older than the oldest kept comment, the replay starts with a `[GAP]` marker so the client knows it missed some. Trade-off: a bigger ring means fewer gaps and more memory.
3. **Replay window size.** Pick it from the longest outage you want to cover, times the comment rate. For example (illustrative), 20 comments per second and a 30 second outage needs a ring of at least 600.
4. **Fanout failure after acceptance.** In v2 the comment is sent to sessions first and added to the replay store after. A failure between the two leaves a comment that was delivered and cannot be replayed. Say whether you prefer the other order, which risks storing a comment nobody saw.
5. **Ordering with concurrent writers.** The v2 ring (both languages) takes a lock and increments one counter, so writers get a total order per stream.

## Variants and extensions
1. Moderation hold or delete events.
2. Slow-mode rate limits per live session.
3. Pinned comments and creator highlights.
4. Backpressure handling for slow consumers.

## Interviewer probes to prepare
- "What is the source of truth for replay?"
- "How do you separate accepted comments from delivered comments?"
- "What changes when comments are served from an external store?"

- "Show me a replay after overflow." With a ring of 3 and five comments stored, the oldest kept is sequence 3. Cursor `1` returns the gap marker and then comments 3, 4 and 5. Cursor `2` returns 3, 4 and 5 with no marker, because nothing the client has not seen was lost (illustrative numbers).
- "Why is moderation before fanout?" A rejected comment should never reach a viewer or the replay window.

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Common pitfalls](./PITFALLS.md)
