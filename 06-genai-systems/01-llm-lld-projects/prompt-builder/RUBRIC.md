# Prompt Builder - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies template variable substitution, partial formatting, escaping, role mapping, and token budget estimation. |
| Domain model quality | 25% | Clean abstraction of `PromptTemplate`, `Message`, `Role`, `PromptBuilder`, and partial binder. |
| Formatting & Validation | 25% | Strict missing-variable validation, safe interpolation without code injection vulnerabilities, token length guardrails. |
| Composition & Reusability | 20% | Supports composing sub-templates, system/user/assistant role separation, few-shot example formatting. |
| Extensibility & Tests | 15% | Uses Builder pattern, immutability where appropriate, clean unit tests with 100% path coverage, standard library only. |

## Performance bands
- `1/5`: Naive string concatenation or Python `.format()` without variable validation or role structure.
- `3/5`: Implements a basic PromptTemplate class, but lacks role-aware message formatting or partial binding.
- `5/5`: Fluent Builder API, strong variable validation, role-based chat formatting, few-shot formatting support, zero third-party deps.

### Worked example: substitution and validation

A 5/5 candidate traces one render end to end: a template with variables {name} and {language} bound with only {name} set either raises a strict missing-variable error or, under partial binding, returns a new template with {language} still open - never a silent empty string. The trace also covers escaping: a variable value containing template syntax must render as literal text, not as a new variable. A 3/5 answer validates at render time but cannot compose; a 1/5 answer concatenates and hopes.

### What separates the bands

- **1/5 to 3/5:** the jump is a `PromptTemplate` with explicit variables and a validation step that fails loudly on missing bindings rather than rendering a half-empty prompt.
- **3/5 to 5/5:** the jump is composition and roles - sub-templates nest, system/user/assistant messages stay distinct, and few-shot examples format consistently.
- **Safety:** strong answers treat template data as untrusted - interpolation cannot execute code, and a token-length guardrail rejects renders that would overflow the model's input limit.
- **Testing:** 5/5 answers cover every builder path, including partial binds, re-binds, and invalid variable names, with deterministic standard-library tests only.
- **Immutability:** a strong answer makes binding return a new template instead of mutating the shared one, so two renders from the same base cannot interfere; a weak answer mutates in place and leaks bindings between requests.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
