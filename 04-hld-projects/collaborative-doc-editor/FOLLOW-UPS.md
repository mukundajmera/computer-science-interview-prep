# Collaborative Document Editor — Follow-Up Questions

Grouped by the level at which a strong answer becomes expected, with the direction a good answer takes. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md). (Illustrative scenario: 50M DAU, 10M concurrent sockets, ~10 GB/s peak broadcast egress, <50ms P99 edit propagation.)

## Mid level

1. **Why WebSockets instead of REST for editing?**
   - **Expected direction:** Editing is a bidirectional, high-frequency stream: client ops go up, transformed ops and presence come down, at <50ms P99. REST request/response per operation adds handshake overhead to every message and cannot push. REST stays for CRUD metadata; the real-time layer is persistent sockets.
   - **Probe:** "Why decouple the connection tier from operation processing?" (10M concurrent sockets is a stateful scaling problem of its own; operation processing must scale and deploy independently.)

2. **What is the convergence guarantee, in one sentence?**
   - **Expected direction:** Strong eventual consistency: all clients applying the same set of operations converge to identical document states - and the immutable operation log is what makes that provable and replayable.

3. **How does undo work when others are editing the same document?**
   - **Expected direction:** Local undo only: undo applies the inverse of YOUR last operation, transformed against concurrent operations - it never reverts another user's work. A global undo stack in a shared document is a contradiction.

## Senior level

1. **How do we scale to millions of websocket connections?**
   - **Expected direction:** Use regional websocket gateways, session sharding by document ID, and connection fanout isolation. The sizing driver is egress fanout (~10 GB/s peak from 200K active docs x 50 connections each), so gateways partition by document and scale horizontally; operation processing is a separate tier.

2. **How do we support >100 viewers on a hot document?**
   - **Expected direction:** Split active editor and passive viewer channels; preserve writer constraints. Viewers receive a cheaper read-only stream (batched ops, no cursor per viewer, possibly slight delay); the 50-connection fanout assumption holds for editors, while viewer scale is handled by a broadcast tier that never touches the write path.

3. **How do we add full document version history?**
   - **Expected direction:** Persist periodic immutable snapshots plus retained operation windows for replay. Loading "latest" = latest snapshot + replay of subsequent ops; loading history = older snapshot + longer replay, or materialized historical versions for hot ranges.

4. **How do we tolerate node loss mid-session?**
   - **Expected direction:** Use reconnect with replay token and deterministic document-to-node rerouting. The client reconnects (possibly to a different gateway after consistent re-hashing), presents its last-applied version, and receives exactly the operations it missed - no duplicates, no gaps.

## Staff level

1. **What changes for offline editing?**
   - **Expected direction:** Queue local ops with causal metadata and reconcile on reconnect. The queued operations enter the same transform pipeline as live ones - the client is treated as a very-lagged peer, which is why OT/CRDT semantics, not locks, are the prerequisite for offline support.

2. **How do we reduce memory cost for session state?**
   - **Expected direction:** Keep active session metadata in memory and expire stale presence aggressively. Presence is ephemeral by definition; cursor positions that are minutes old are worthless, so TTL expiry both saves memory and matches the product semantics.

3. **The 20% validation-failure rate: where do rejected ops go, and why does the number matter?**
   - **Expected direction:** Rejected operations (invalid version, rate-limited >50 ops/sec, malformed) are dropped BEFORE broadcast - only ~20 successful ops/sec/doc enter the fanout. The attempt rate still sizes the gateway ingress; the success rate sizes the egress. Confusing the two mis-sizes the system by 25%.

4. **Multi-region: what converges globally, and what stays regional?**
   - **Expected direction:** A document's operation stream has one logical home (per-document routing) so transformation order is well-defined; gateways and presence are regional; snapshots and the operation log replicate for durability and read-local loading. Running two independent transform authorities for one document in two regions breaks convergence - that is the line multi-region must not cross.

## Variants and extensions

- **Spreadsheets:** cells make operations more granular (per-cell, not per-character) but add dependency recalculation - one edit can cascade computed cells, so the operation model needs derived-value semantics.
- **Whiteboards:** operations become spatial (move/resize/draw) with much larger payloads; presence becomes viewport-based - you only receive ops for the region you are viewing.
- **Code editors:** add language-aware structures (syntax trees), which makes naive text transforms produce invalid code - the transform layer needs AST awareness.

## Interviewer probes to prepare

- "Two clients type at the same position simultaneously. Walk both to convergence." (Both ops enter the per-document ordered stream; each client transforms incoming ops against its pending local ops; identical operation set + deterministic transform = identical state.)
- "A client claims to be at version 106 but the document is at 140. What does the server send?" (The operations from 107-140 from the log, or snapshot+tail if the gap is too large; the replay token makes this idempotent.)
- "Why is the operation log a wide-column store?" (Append-only, high write throughput, per-document partition key, time-ordered clustering - the access pattern is exactly Cassandra/DynamoDB-shaped.)

## Beginner vs Staff

### Beginner
- Reaches for locks and global undo.
### Staff
- Starts from convergence, and treats connection scale, presence, and offline as consequences of the operation-log design.
