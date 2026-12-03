# Bot Detection — Interview Scoring Rubric

## Scoring Overview

| # | Dimension | Weight | Key Signal |
|---|---|---|---|
| 1 | Requirements | 10% | clear abuse objective + FP constraints |
| 2 | Estimation | 10% | event-rate and label-capacity reasoning |
| 3 | API Design | 10% | account state, appeals, investigator label flow |
| 4 | Data Model | 15% | risk state + action/event lineage |
| 5 | Architecture | 20% | layered detection and policy enforcement |
| 6 | Deep Dives | 20% | adversarial drift, calibration, active labeling |
| 7 | Trade-offs & Communication | 15% | precision/coverage balance clarity |

## Dimension Signals (1 / 3 / 5)

### 1. Requirements
- **1:** “detect bots” only.
- **3:** Defines state/actions and constraints.
- **5:** Ties objective to abuse impact and user trust.

### 2. Estimation
- **1:** No scale math.
- **3:** Basic throughput estimate.
- **5:** Connects event and investigator limits to design boundaries.

### 3. API Design
- **1:** Single scoring endpoint.
- **3:** Score + status APIs.
- **5:** Includes appeals + investigator labels + auditability.

### 4. Data Model
- **1:** Flat score table.
- **3:** Risk state and action events.
- **5:** Full lineage for rollback/retraining and policy versioning.

### 5. Architecture
- **1:** monolithic ML block.
- **3:** model + action engine.
- **5:** layered realtime + async risk stack with safe fallbacks.

### 6. Deep Dives
- **1:** generic “monitor drift”.
- **3:** mentions calibration and labels.
- **5:** concrete active-learning + adversarial operations plan.

### Estimation anchor (dimension 2)
The unit's own worked numbers: 500M DAU with 3 login attempts per DAU per day is 1.5B requests/day, about 17.4K average QPS and roughly 52K peak at a 3x burst. Investigator labels arrive at about 1M per day, so label economy is a design input: a strong candidate routes scarce human attention by risk and impact instead of treating labeling as an ops detail. A weak answer estimates nothing; a 3-level answer sizes the event stream; a 5-level answer connects both numbers to where the architecture spends its budget. The same dimension also rewards naming what scale forbids: at 52K peak requests per second, nothing on the inline path can call a model service synchronously.

### 7. Trade-offs & Communication
- **1:** no explicit alternatives.
- **3:** simple pros/cons list.
- **5:** clear precision/coverage/business impact narrative.
