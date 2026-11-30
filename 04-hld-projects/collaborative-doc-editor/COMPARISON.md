# Collaborative Document Editor — Comparison

## Collaborative Editor vs Chat Service

| Concern | Collaborative Editor | Chat Service |
|:----------|:------------|:--------------|
| Ordering scope | Per-document operation stream | Per-conversation message stream |
| Merge semantics | Concurrent transform/rebase | Append-dominant ordering |
| Recovery unit | Snapshot + operation replay | Message log replay |

## Collaborative Editor vs Ride Sharing

| Concern | Collaborative Editor | Ride Sharing |
|------------|--------------|----------------|
| Core realtime data | Text operations and presence | Driver locations and trip state |
| Consistency target | Eventual convergence | Strong assignment correctness |
| Session affinity | Document ID | Geo zone / trip ID |

## Collaborative Editor vs Distributed Cache

| Concern | Collaborative Editor | Distributed Cache |
|:-------------|:---------------|:-----------------|
| Hot key pattern | Popular documents | Popular cache keys |
| Replay need | Required for reconnect consistency | Mostly not required for read path |
| State model | Operation log + snapshots | Key-value with TTL/eviction |

## Design options the DESIGN weighs

| Decision | This platform | Alternative | What separates them |
|:---------|:--------------|:------------|:--------------------|
| Concurrency model | Operation transform / CRDT convergence on an immutable operation log | Locking per document or section | Locks destroy the <50ms P99 propagation target and the offline story; convergence makes every client a first-class editor |
| Connection tier | Stateful WebSocket gateways decoupled from operation processing | Stateless HTTP long-polling | 10M concurrent sockets demand a dedicated stateful tier; polling at that scale is a self-inflicted DDoS |
| Persistence | Append-only operation log (Cassandra/DynamoDB-class) + periodic snapshots | Overwrite the document row | The log IS the collaboration history - undo, replay, audit, and snapshot rebuild all come from it |
| Presence | Redis pub/sub mesh with aggressive expiry | Persisted presence records | Presence is ephemeral by nature; expiring it aggressively keeps memory flat |
| Undo semantics | Local undo without reverting others' operations | Global undo stack | Global undo in a shared document is a concurrency paradox; per-user inverse operations preserve convergence |

## Sizing that drives the architecture

The egress number is the one to internalize: 200K active documents x 20 successful ops/sec/doc x 50 connections/doc fanout x 50 bytes/op = ~10 GB/s of peak broadcast egress. Note what it does NOT multiply by: total DAU - fanout scales with active documents and their connections, not the user base. (Attempts run ~25 ops/sec/doc with a 20% validation failure rate, so only successful operations are broadcast.) This is why the connection gateway tier is its own scaling problem, decoupled from operation processing.

## What NOT to borrow from the neighbors

From chat: append-only ordering is insufficient - text edits mutate shared state, so per-document transformation order, not arrival order, is the correctness anchor. From ride sharing: strong per-transaction correctness is the wrong tool here; convergence tolerates reordering by design. From distributed cache: TTL/eviction thinking applies to presence only - the operation log is permanent and replayable, never evicted.

## The failure that separates the designs

A chat service that loses a message has a gap. An editor that loses an operation has a fork: every client that missed it now converges to a DIFFERENT document. That is why replay-on-reconnect with version tokens is load-bearing in this system and merely nice in its neighbors.

## What makes collaborative editing harder than its neighbors

Chat appends; editors transform. The merge semantics row is the whole game: two users typing in the same sentence produce concurrent operations that must converge to identical states on every client (strong eventual consistency), while a chat service never merges anything. Reconnect with replay token, snapshot + operation-log recovery, and per-user undo all exist to protect that one guarantee: same operations applied, same document, everywhere.

## Beginner vs Staff

### Beginner
- Compares with Google Docs features.
### Staff
- Compares convergence models and can state the invariant - same operation set, same final state, on every client - before naming a single component.
