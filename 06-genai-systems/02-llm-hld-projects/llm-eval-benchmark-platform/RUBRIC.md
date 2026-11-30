# Evaluation Rubric: LLM Eval Platform

## 1. Core Architecture (30%)
*   **[L4 - Beginner] Asynchronous Execution:** Did the candidate design a robust, queue-based worker system to handle offline and online evaluation tasks as an intuitive minimum example?
*   **[L5 - Core] Scalability & Fault Tolerance:** Is the system resilient to third-party API rate limits and transient failures, demonstrating operational trade-offs?

## 2. GenAI Evaluation Deep Dive (40%)
*   **[L4 - Beginner] Evaluation Validity:** Did the candidate use self-consistency voting or chain-of-thought prompting for the judge to ensure evaluation validity?
*   **[L5 - Core] Judge Uncertainty:** Did the candidate explicitly mention and mitigate LLM judge biases (position bias, verbosity bias) to address judge uncertainty trade-offs?
*   **[L5 - Core] RAG Triad:** Did the candidate separate evaluation into Faithfulness, Answer Relevance, and Context Precision?
*   **[L5 - Core] Dynamic Testing:** Did they propose a mechanism to prevent test stagnation (e.g., synthetic data generation via Evol-Instruct)?

## 3. Continuous Benchmarking & Security (15%)
*   **[L5 - Core] ELO System:** Did they describe an automated A/B tournament system to maintain relative model rankings over time?
*   **[L6/L7 - Staff] Leakage Safeguards:** Did the candidate design optional failure traces ensuring test set contamination leakage boundaries hold against model training pipelines?

## 4. Operational Trade-offs (15%)
*   **[L5 - Core] Cost Control:** Did they discuss strategies to minimize judge API costs (caching, model routing)?
*   **[L6/L7 - Staff] Privacy / Failure Trace:** Did they provide an optional failure trace with assumptions on PII scrubbing mechanisms before sending production logs to third-party judges?

## Weak vs strong by dimension

- **Core Architecture**: weak answers put evaluation in the request path or use synchronous workers; strong answers are queue-based, asynchronous, and survive a provider outage without losing work.
- **GenAI Evaluation Deep Dive**: weak answers trust a single zero-shot judge; strong answers name position and verbosity bias unprompted and attach mitigations (swap-order, self-consistency), and decompose RAG into the triad.
- **Continuous Benchmarking & Security**: weak answers treat the golden set as permanent; strong answers propose synthetic mutation and can describe leakage boundaries against training pipelines.
- **Operational Trade-offs**: weak answers ignore judge cost; strong answers cache verdicts (with version-aware keys), route judge calls by cost, and scrub PII before logging.

## Red flags

- Evaluation in the synchronous user path.
- A single judge response trusted as ground truth.
- Static test set with no contamination story.
- Raw production prompts sent to third-party judges.

## Probes that separate bands

- "The judge API is down during a release. What does your platform do?" (graceful degradation, self-hosted fallback, or a logged manual override.)
- "Show me where position bias is mitigated in the worker code."
- "How does a new synthetic case earn its place in the registry?" (verification pass by a strong model.)

## Borderline calls

- Bias named without a mitigation earns L4 on Judge Uncertainty, not L5.
- ELO described without absolute anchors caps Continuous Benchmarking at L5.

## Evidence to ask for

- The worker's retry/backoff/circuit-breaker wrapper.
- The meta-evaluation dataset and its correlation report.
- The cache key structure for judge verdicts.

*Note: level labels and weights in this rubric are grading artifacts for interview calibration, not measurements of any production system.*

## How to use this rubric

- The deep-dive dimension (40%) decides the band; a scalable queue system with a naive judge is still a naive evaluation platform.
- Ask for artifacts: the swap-order code path, the meta-evaluation report, the registry admission check.
