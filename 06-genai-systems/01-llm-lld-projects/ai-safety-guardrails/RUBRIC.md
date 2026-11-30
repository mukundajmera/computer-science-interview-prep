# AI Safety Guardrails - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies guardrail types, action precedence, and tenant isolation. |
| Domain model quality | 25% | Clean abstraction of `GuardrailsEngine`, `ValidationContext`, `GuardrailResult`, and `GuardrailAction` enum. Uses appropriate orchestration and delegation to specific detector classes. |
| Core logic & Extensibility | 25% | Correctly implements fast-failing pre/post evaluations sequentially where the first BLOCK halts execution. Properly passes REDACTED text down the chain. Seamless addition of new guardrails. |
| Advanced evaluation (v2/v3) | 20% | Successfully models async parallel execution, tenant-specific policies, or semantic/telemetry features. |
| Testing & Correctness | 15% | Includes robust unit tests covering fast-failing, redaction cascades, and tenant isolation. |

## Performance bands
- `1/5`: Monolithic evaluation function with hardcoded checks. Fails to separate pre-execution from post-execution.
- `3/5`: Separates pre/post phases but struggles with passing modified state (redactions) down the chain. Basic tests but missing isolation.
- `5/5`: Clean orchestration. Complete decoupling of engine and guardrails. Handles tenant state flawlessly.

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)


## Weak vs strong by dimension

- **Requirements clarity**: weak answers list detectors; strong answers clarify action precedence (BLOCK vs REDACT vs allow), pre/post phases, and tenant isolation before modeling.
- **Domain model quality**: weak answers hardcode checks in one function; strong answers separate `GuardrailsEngine`, `ValidationContext`, `GuardrailResult`, and the `GuardrailAction` enum, with detectors behind a common interface.
- **Core logic & Extensibility**: weak answers evaluate everything and filter later; strong answers fast-fail on the first BLOCK and thread redacted text through the chain.
- **Advanced evaluation**: weak answers bolt on async without addressing redaction ordering; strong answers name the ordering problem parallel redactors create before proposing concurrency.
- **Testing & Correctness**: weak answers test the happy path; strong answers test fast-fail, redaction cascades, and tenant isolation explicitly.

## Red flags

- BLOCK does not stop the pipeline.
- Redacted text computed but the original forwarded.
- Guardrail instances storing request data as fields.
- Blocked payloads written to logs.

## Probes that separate bands

- "Guardrail 2 redacts, guardrail 4 blocks. What does the model see, and what does the caller learn?"
- "Two requests hit the engine concurrently. Walk me through what is shared."
- "Add a new guardrail type. Which files change?"

## Borderline calls

- Sequential evaluation without fast-fail caps Core logic at 2-3; the latency argument is the point of the dimension.
- Correct pre/post separation with a mutable shared context caps Testing at 3 until isolation is demonstrated.

## Evidence to ask for

- The `GuardrailAction` enum and its precedence rules.
- The `ValidationContext` field list and lifetime.
- The test names covering fast-fail, redaction cascade, and tenant isolation.

*Note: weights and band thresholds in this rubric are grading artifacts for interview calibration, not measurements of any production system.*
