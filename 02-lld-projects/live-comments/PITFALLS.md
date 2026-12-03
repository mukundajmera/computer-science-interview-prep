# Live Comments - Common Pitfalls

## Common pitfalls
1. Treating ingest, fanout, replay, and session tracking as one mutable list.
2. Not assigning a deterministic sequence or timestamp for replay ordering.
3. Dropping reconnect state and forcing clients to miss comments after disconnects.
4. Replaying unbounded history instead of a bounded window.
5. Ignoring duplicate comment submissions when clients retry.

### More mistakes, with signs and fixes

6. **A cursor that does not parse.** In the v2 ring (both languages), a cursor that is not a number is treated as 0, so the client may get a gap marker it did not earn. Notice it when a bad cursor returns old comments. Fix: reject it or return the latest window.
7. **Unbounded per-subscriber queues.** In Python v1 (`comment_ingress_service.py`, `subscriber_queues`) each comment is appended to a list per subscriber until `get_comments` is called, so a slow reader grows memory without limit. Java v1 has no subscriber lists: it reads a per-video ring buffer with `getRecent` and `getSince`. Fix: bound the queue and say what is dropped.
8. **Claiming the key before moderation.** In v3 (both languages) the idempotency key is claimed first, then moderation runs. A rejected comment still uses up its key, so a retry with the same key is refused. Fix: claim after the checks, or release the key on rejection.
9. **Counting the gap marker as a comment.** The replay result can start with the marker string, and the limit trims it too. A client that treats every item as a comment shows the marker. Fix: give the marker its own field.
10. **Silent send failures.** The v2 fanout catches every send error and continues. That protects other sessions, but nothing records or removes the dead session. Fix: count failures and unregister after a few.

Candidates fall into these because they picture a healthy client. Ask what a slow, rejected, retried or reconnecting client sees.

## Why these fail interviews
- They conflict with the documented fanout, replay, and reconnect responsibilities.
- They make repeated requests and reconnects non-deterministic.
- They hide the cost of low-latency fanout and replay storage.

## Mitigations
- Keep ingress validation separate from fanout delivery.
- Store replayable comment records with stable ordering.
- Track live sessions and last-seen positions explicitly.
- Use idempotency keys for v3 comment mutation retries.

- Test the unhappy client: bad cursor, rejected text, same key twice, and a connection that throws on send.
- Keep the gap marker distinguishable from a comment in the reply format.

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Scoring rubric](./RUBRIC.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
