# Ride Sharing — Interview Scoring Rubric

## Scoring Overview

| # | Dimension | Weight | Key Signal |
|---|---|---|---|
| 1 | Requirements | 10% | Scope clarity and lifecycle framing |
| 2 | Estimation | 10% | Location/update throughput math |
| 3 | API Design | 15% | Correct rider/driver contracts |
| 4 | Data Model | 15% | Ride and driver state modeling |
| 5 | Architecture | 20% | Split ingestion, matching, lifecycle paths |
| 6 | Deep Dives | 20% | Matching, geo indexing, surge/ETA |
| 7 | Trade-offs & Communication | 10% | Consistency and latency rationale |

## Dimension Signals (1 / 3 / 5)

### 1. Requirements
- **1:** Unbounded feature list.
- **3:** Captures request/match/track flow.
- **5:** Prioritizes core lifecycle and constraints explicitly.

### 2. Estimation
- **1:** No throughput math.
- **3:** Rough update and ride volume estimates.
- **5:** Estimates drive architecture split and capacity plan.

### Estimation anchor (dimension 2)
The unit's own assumptions: 50M riders, 5M drivers, 1M concurrent rides, and 10M+ location updates per minute - about 167K location writes per second against a far lower rate of match decisions. The 5-level signal is letting that asymmetry split the architecture: a write-heavy ingestion path optimized for the firehose, and a separate, strongly consistent assignment path where double-booking a driver is the failure to design against. A 3-level answer quotes the update rate; a 5-level answer shows which path each number belongs to and what each path's failure mode is (dropped locations vs double-assigned drivers), and which one the strong-consistency budget is deliberately spent on, and why the other path deliberately tolerates occasional bounded loss.

### 3. API Design
- **1:** Vague endpoints.
- **3:** Core rider/driver endpoints present.
- **5:** Includes idempotency and state-transition actions.

### 4. Data Model
- **1:** Flat ride table only.
- **3:** Ride/driver/location modeled.
- **5:** Explicit transition-safe state machine with availability model.

### 5. Architecture
- **1:** Single service path.
- **3:** Service decomposition exists.
- **5:** Correct separation of write-heavy location path and assignment path.

### 6. Deep Dives
- **1:** No matching logic detail.
- **3:** Basic nearest-driver explanation.
- **5:** Covers offer loops, boundary cases, and overload handling.

### 7. Trade-offs & Communication
- **1:** No trade-offs discussed.
- **3:** Mentions alternatives.
- **5:** Clear decisions with revisit triggers.
