# Collaborative Document Editor — Interview Scoring Rubric

## Scoring Overview

| # | Dimension | Weight | Key Signal |
|---|---|---|---|
| 1 | Requirements | 10% | Correctly scopes collaboration behaviors |
| 2 | Estimation | 10% | Websocket/session assumptions drive design |
| 3 | API Design | 15% | Metadata + realtime protocol separation |
| 4 | Data Model | 15% | Operation/snapshot/session model clarity |
| 5 | Architecture | 20% | Session routing + transform + persistence flow |
| 6 | Deep Dives | 20% | Convergence, scaling, replay recovery |
| 7 | Trade-offs & Communication | 10% | Clear consistency and durability rationale |

## Dimension Signals (1 / 3 / 5)

### 1. Requirements
- **1:** Generic CRUD framing only.
- **3:** Captures multi-user editing and realtime updates.
- **5:** Explicit convergence and session constraints with boundaries.

### 2. Estimation
- **1:** No connection/operation assumptions.
- **3:** Rough concurrency estimates.
- **5:** Estimates that influence routing and snapshot strategy.

### 3. API Design
- **1:** No realtime contract.
- **3:** Basic REST and WebSocket endpoint.
- **5:** Operation frame semantics, replay token, and error handling defined.

### 4. Data Model
- **1:** Only full-document blobs.
- **3:** Document + operation entities.
- **5:** Includes versioning, session presence, and compaction model.

### 5. Architecture
- **1:** Single server reasoning.
- **3:** Service split.
- **5:** Correct data path for edit, broadcast, replay, and snapshot persistence.

### 6. Deep Dives
- **1:** No concurrency conflict handling.
- **3:** Mentions OT/CRDT conceptually.
- **5:** Explains transform/rebase flow and reconnect recovery.

### Estimation anchor (dimension 2)
The forcing numbers: at most 100 active editors per document, millions of concurrent WebSocket sessions overall. One hot document with 100 editors producing 1 operation per second each means 100 ops/s to transform, and each op fans out to 99 other sessions - about 9,900 outbound frames per second for that single document. A 3-level answer quotes these magnitudes; a 5-level answer uses them to justify session routing by document, per-document operation ordering, and snapshot compaction cadence driven by operation rate. The skew assumption matters too: with billions of documents but few hot ones, routing and memory planning follow the active set, not the total count.

### 7. Trade-offs & Communication
- **1:** No rationale.
- **3:** Mentions alternatives.
- **5:** Chooses consistency and latency posture with explicit constraints.
