# AI Safety Guardrails - Common Pitfalls

## Common pitfalls
1. **Missing fast-failing mechanics:** Evaluating all guardrails even after one has returned a `GuardrailAction.BLOCK`, wasting computation time and potentially sending blocked input to the LLM.
2. **Leaking tenant state:** Storing request-specific data or redaction patterns as mutable instance variables in a guardrail singleton, leading to race conditions or cross-tenant data leaks. All request data must stay in the `ValidationContext`.
3. **Failing to propagate GuardrailAction.REDACT:** A PII redactor removes a sensitive string, but the engine accidentally passes the *original* input, defeating the purpose.
4. **Hallucinating standard library features:** Attempting to use Python's `threading.RLock` or Java's `ConcurrentHashMap` where simple atomic operations or immutable context objects are sufficient for the baseline implementation.

## Why these fail interviews
- **Lacks Production Readiness:** An engine that doesn't fast-fail will cause catastrophic latency spikes in production.
- **Security & Privacy Risks:** Leaking state across tenants or failing to pass redacted strings are critical security vulnerabilities.

## Mitigations
- **Implement Pipeline Fast-Failing:** Evaluate guardrails sequentially and immediately `return` if any result action is `GuardrailAction.BLOCK`.
- **Stateless Guardrails:** Design guardrails to only rely on their `evaluate(text, context)` parameters.
- **Update Working State:** Reassign the working text variable whenever a guardrail returns a `GuardrailAction.REDACT` and a `modified_text`.

## Cross-links
- [GenAI Top Interview Pitfalls](../../PITFALLS.md)
- [GenAI Design Patterns](../../00-concepts/genai-design-patterns/README.md)

## Additional pitfalls to prepare

1. **Redaction ordering bugs.** *Signal:* a later guardrail inspects text that an earlier redactor already sanitized, or vice versa, so detectors disagree about what the model will see. *Fix:* define the pipeline order explicitly and treat the working text as the single source of truth after each step. *Validation:* a cascade test where redaction changes what a downstream guardrail detects.
2. **Post-execution checks applied to pre-execution input.** *Signal:* output guardrails run against the prompt instead of the model's response. *Fix:* separate pre and post phases with distinct entry points and distinct contexts. *Validation:* a test proving the post phase receives model output, never the raw request.
3. **Mutable `ValidationContext` shared across requests.** *Signal:* intermittent cross-request contamination under concurrency. *Fix:* one context instance per request, treated as effectively immutable except for the sanctioned redaction update. *Validation:* concurrent-request fixture asserting no field bleeds across contexts.
4. **Logging the blocked content.** *Signal:* PII or prompt-injection payloads land in failure logs. *Fix:* log the guardrail name, action, and a safe digest, never the offending text. *Validation:* log-output test asserting redacted digests only.

## The pattern underneath

Every pitfall here is a state-ownership bug: who owns the text being evaluated, who owns per-request data, and what the engine is allowed to remember. Guardrails are security code, so the ownership rules are stricter than usual: stateless evaluators, per-request context, single working-text variable, fast-fail on BLOCK.

## Review cues

- Does the candidate fast-fail before being asked, and can they say what it saves?
- When redaction appears, do they immediately reassign the working text?
- Is tenant/request state visibly absent from guardrail instances?

## Recovery moves

- If the design evaluates guardrails in parallel at baseline, ask what happens when two redactors both modify the text.
- If `ValidationContext` is vague, ask for its fields and its lifetime.
- If logging comes up, ask what a BLOCK event writes.

## Pre-submission checklist

- [ ] First `GuardrailAction.BLOCK` halts the pipeline immediately.
- [ ] REDACT reassigns the working text before the next guardrail runs.
- [ ] Guardrails hold no request state; everything lives in `ValidationContext`.
- [ ] Pre and post phases are separate code paths.
- [ ] Blocked content never reaches logs.

## Level expectations

- **Mid-level**: fast-fail and REDACT propagation, stated unprompted.
- **Senior**: tenant isolation via stateless guardrails, plus the logging pitfall.
- **Staff**: pre/post phase split with the reasoning (different trust boundaries for input and output), and the parallel-redaction ordering problem.
