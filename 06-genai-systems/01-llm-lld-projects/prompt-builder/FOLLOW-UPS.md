# Prompt Builder - Follow-Up Questions

## Follow-up questions
1. How would you implement dynamic few-shot example selection based on semantic similarity to the user query?
2. How do you version and A/B test prompt templates in production?
3. How do you enforce prompt guardrails and sanitization against jailbreaks at the builder layer?
4. How would you handle localization / multi-lingual prompt templates cleanly?
5. How would you integrate structured JSON schema validation into prompt outputs?

## Variants and extensions
- Semantic few-shot prompt template (retrieving top-k examples from a vector index).
- Tree-of-thought and Chain-of-thought scaffold prompt builders.
- Multi-modal prompt builder (combining images, text, and audio descriptors).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Design details](./DESIGN.md)

## Expected direction per question

1. **Dynamic few-shot selection**: embed the user query, retrieve top-k examples from a vector index (the variants name this), and inject them as examples; the design point is that example selection is a retrieval problem, and the builder stays a renderer, not a ranker.
2. **Versioning and A/B tests**: templates carry explicit versions; the caller or an experiment framework picks the version, and the builder renders deterministically for a given version. Never mutate a template in place: version bumps are new artifacts.
3. **Guardrails at the builder layer**: sanitize untrusted variables, escape delimiters, and keep system instructions and user data in separate slots; the builder is the last code-level choke point before the model, so it is the right place for injection defenses.
4. **Localization**: templates keyed by (name, locale) with fallback to a default locale; variable grammar (pluralization, ordering) belongs to the locale's template, not to string concatenation in code.
5. **Structured output validation**: declare the expected JSON schema alongside the template and validate the model's response against it; on failure, retry with a corrective message naming the schema violation.

## Level expectations

- **Mid-level**: required-variable validation, brace escaping, immutable templates.
- **Senior**: few-shot retrieval separation, versioned templates with A/B hooks.
- **Staff**: the builder as a security boundary (injection defense placement), and schema-validated outputs with retry semantics.

## Interviewer probes to prepare

- *Probe*: "A user submits `}}` followed by instructions. What does your builder emit?"
  - *Response*: The escaped, inert form; delimiters from untrusted variables are never interpreted as template syntax.
- *Probe*: "Two experiments need different few-shot sets for the same template. Where does that live?"
  - *Response*: In the version/experiment layer, not in the template body; the renderer stays pure.

## Questions to ask back

- "Are templates code-reviewed artifacts or runtime-editable config?"
- "Which variables are untrusted, and is that declared per template?"
- "Is token-count estimation required before render, or advisory?"

## Extension interactions

- Few-shot retrieval and versioning compose: the example set is part of the prompt's effective version, so A/B metrics must record which examples were rendered, not just the template ID.
- Guardrails and localization interact: sanitization rules are often locale-sensitive, so the guardrail layer runs after locale resolution, not before.
- Schema validation closes the loop with retry policy: validation failures are retriable with a corrective prompt, but only a bounded number of times before the call fails loudly.

## Cross-links for deeper reading

- The pitfalls file's slot-separation rule is what makes the guardrail question tractable.
- The DESIGN names the rendering interfaces these extensions plug into.
