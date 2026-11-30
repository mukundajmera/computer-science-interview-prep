# Safety Filter & Policy Engine - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies moderation decisions, filter types, plugin architecture, and audit logging requirements. |
| Domain model quality | 25% | Clean abstraction of `PolicyEngine`, `ContentFilter`, `Rule`, `Policy`, `RuleViolation`, and `ModerationResult`. Uses appropriate patterns like Strategy and Chain of Responsibility. |
| Core logic & Extensibility | 25% | Correctly implements the filter chain where strictest action wins. Allows seamless addition of new filters without changing the core engine. |
| Advanced evaluation (v2) | 20% | Successfully models confidence-aware triage, calibrated routing, and preserves backwards compatibility with basic actions. |
| Testing & Correctness | 15% | Includes robust unit tests covering different filter scenarios, conflicting rules, edge cases (e.g., regex compilation), and v2 features. |

## Performance bands
- `1/5`: Monolithic evaluation function with hardcoded checks. Fails to separate filter logic from the engine.
- `3/5`: Separates filters but uses tight coupling or lacks a clear execution chain. Basic enum actions but no confidence routing or plugin extensibility.
- `5/5`: Clean Strategy and Chain of Responsibility patterns. Complete decoupling of engine and filters. Robust pre-compiled patterns, v2 calibrated routing, and high test coverage.

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)


## Weak vs strong by dimension

- **Requirements clarity**: weak answers start coding keyword filters; strong answers clarify moderation decisions, filter types, plugin architecture, and audit logging before modeling.
- **Domain model quality**: weak answers couple filters to the engine; strong answers keep `PolicyEngine`, `ContentFilter`, `Rule`, `Policy`, `RuleViolation`, and `ModerationResult` cleanly separated with Strategy and Chain of Responsibility.
- **Core logic & Extensibility**: weak answers hardcode action selection; strong answers implement strictest-action-wins across the chain and add filters without touching the engine.
- **Advanced evaluation**: weak answers bolt on confidence scores without routing; strong answers model confidence-aware triage while preserving backwards compatibility with basic actions.
- **Testing & Correctness**: weak answers test one happy path; strong answers cover conflicting rules, regex compilation edge cases, and v2 features.

## Red flags

- Action precedence undefined when filters disagree.
- New filter types requiring engine changes.
- Regex patterns compiled per request instead of pre-compiled.
- No audit trail for moderation decisions.

## Probes that separate bands

- "Two filters fire: one says warn, one says block. What wins, and where is that rule written?"
- "A filter's regex is malformed. When do you find out, and what happens to the request?"
- "Add a new filter at runtime as a plugin. What does the engine need to know about it?"

## Borderline calls

- A clean chain without strictest-action-wins caps Core logic at 3; precedence is the point of the dimension.
- Confidence routing without backwards compatibility for basic actions caps Advanced at 3.

## Evidence to ask for

- The action-precedence function and its ordering argument.
- The plugin registration path for a new filter.
- The audit log record shape for one moderated request.

*Note: weights and band thresholds in this rubric are grading artifacts for interview calibration, not measurements of any production system.*
