# Brokerage Platform — Interview Scoring Rubric

## Scoring Overview

| # | Dimension | Weight | Key Signal |
|---|---|---|---|
| 1 | Requirements | 10% | Correctly scopes brokerage vs exchange |
| 2 | Estimation | 10% | Fanout and order throughput math drives architecture |
| 3 | API Design | 15% | Idempotent order APIs and stream contract |
| 4 | Data Model | 15% | Explicit order state machine and event trail |
| 5 | Architecture | 20% | Read-fanout and write-command path separation |
| 6 | Deep Dives | 20% | Reconciliation, backpressure, failure handling |
| 7 | Trade-offs & Communication | 10% | Clear rationale for latency/correctness balance |

## Dimension Signals (1 / 3 / 5)

### 1. Requirements
- **1:** Treats problem as generic CRUD.
- **3:** Captures live prices and order lifecycle.
- **5:** Explicitly defines exchange boundary and correctness-critical operations.

### 2. Estimation
- **1:** No throughput assumptions.
- **3:** Rough subscribers/orders numbers.
- **5:** Uses burst periods to justify fanout and durable command design.

### 3. API Design
- **1:** Missing cancel/status semantics.
- **3:** Basic endpoints listed.
- **5:** Idempotency keys, conflict model, and stream sequencing explained.

### 4. Data Model
- **1:** Flat order table only.
- **3:** Order state captured.
- **5:** Order + order-event model with legal transitions and auditability.

### 5. Architecture
- **1:** Single service for everything.
- **3:** Service split exists.
- **5:** Explicitly decouples quote fanout and order command pipelines.

### 6. Deep Dives
- **1:** No failure story.
- **3:** Mentions retries.
- **5:** Covers ack ambiguity, replay safety, and reconciliation workflows.

### Estimation anchor (dimension 2)
The unit's own numbers: 5M orders per day averages about 58 orders per second (5,000,000 / 86,400), but traffic concentrates at open, close and news events, so the average says little; the burst profile is what sizes the command path. Fanout math is the other half: with 100K+ concurrent subscribers, one hot symbol ticking twice per second at the open becomes about 200,000 outbound messages per second for that symbol alone. A strong answer uses exactly these two numbers to justify splitting the read-fanout pipeline from the write-command pipeline, and states the consequence: prices may lag and recover, but an order may never be lost, duplicated, or stuck in a guessed state.

### 7. Trade-offs & Communication
- **1:** Tool listing without rationale.
- **3:** Mentions alternatives.
- **5:** Quantified, contextual decisions and evolution triggers.
