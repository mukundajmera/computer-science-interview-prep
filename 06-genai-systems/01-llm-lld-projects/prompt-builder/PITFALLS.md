# Prompt Builder - Common Pitfalls

## Common pitfalls
1. Unescaped curly braces in code blocks or JSON examples causing template parsing crashes.
2. Silent omission of missing template variables resulting in incomplete prompts sent to LLMs.
3. Prompt injection vulnerability by directly concatenating raw user strings into system instructions.
4. Mutating shared prompt template instances across concurrent user requests.
5. Inability to estimate rendered token size before sending, resulting in unexpected context overflows.

## Why these fail interviews
- Neglects core security vulnerabilities (prompt injection, data exfiltration).
- Fragile string manipulation that breaks on JSON or programming code inputs.

## Mitigations
- Validate required variables explicitly and raise descriptive KeyError / ValidationError.
- Escape literal braces (e.g. `{{` and `}}`).
- Maintain immutability of template configurations.
- Clear separation between system prompt instructions and untrusted user variables.

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Design details](./DESIGN.md)

## Additional pitfalls to prepare

1. **Few-shot examples baked into the template body.** *Signal:* improving examples requires a code deploy. *Fix:* examples are data passed to the renderer; the template declares slots. *Validation:* a fixture rendering the same template with two example sets.
2. **Token estimation absent until production.** *Signal:* context overflows only under real traffic. *Fix:* estimate rendered size at build time (approximate tokenizer is fine, named as an approximation) and reject or truncate per policy. *Validation:* an oversized-render fixture asserting the policy path.
3. **Runtime-editable templates with no review path.** *Signal:* a prompt change ships without anyone reading it. *Fix:* templates are versioned artifacts with the same review bar as code. *Validation:* version history shows who changed what and when.
4. **User variables interpolated into system instructions.** *Signal:* injection payloads steer the model. *Fix:* strict slot separation: system text from trusted sources only, user data in declared, escaped variable slots. *Validation:* an injection-string fixture asserting the payload renders inert.

## The pattern underneath

Prompt building looks like string formatting, so it gets string-formatting discipline. It is actually a compiler stage: untrusted input, a grammar (the template syntax), and output consumed by a powerful interpreter (the model). Injection defense, escaping, immutability, and size bounds are compiler-grade concerns, and the checklist below treats them that way.

## Review cues

- Are missing variables loud (exception) or silent (empty string)?
- Are templates mutated anywhere, or only rendered?
- Is there a size estimate before the call?

## Recovery moves

- If injection comes up late, ask which slots accept untrusted data.
- If versioning is absent, ask how a bad prompt gets rolled back.
- If examples live in the template, ask how they get updated.

## Pre-submission checklist

- [ ] Missing variables raise descriptive errors.
- [ ] Literal braces escaped.
- [ ] Templates immutable and versioned.
- [ ] System and user slots separated.
- [ ] Rendered size estimated before send.

## Level expectations

- **Mid-level**: escaping, validation, immutability.
- **Senior**: slot separation as the injection defense, plus size estimation.
- **Staff**: the builder framed as a compiler stage with a security boundary, and templates governed like code.
