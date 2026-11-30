# Speculative Decoding: Grading Rubric

This rubric evaluates the candidate's implementation and understanding of the Speculative Decoding verifier algorithm. It explicitly differentiates the core logic (currently implemented) from conceptual extensions.

| Dimension | Strong Signal (L6/L7) | Average Signal (L4/L5) | Weak Signal (L3) |
| :--- | :--- | :--- | :--- |
| **Sampling Math (Current)** | Implements `min(1, pt/pd)` robustly. Protects against zero division or NaN edge cases mathematically (e.g. `pd == 0`). Clearly articulates how rejection acts as residual resampling to guarantee distribution equivalence. | Correctly implements the core acceptance ratio. Understands the basic formula but might struggle to prove the math of the residual fallback offhand. | Fails to implement probabilistic acceptance correctly. Resorts to threshold-based or greedy acceptance that destroys the target distribution guarantee. |
| **Verification Mechanics (Current)** | Executes parallel token scoring logic flawlessly. Accurately handles the sequential rejection short-circuit logic: halting evaluation immediately upon the first rejection and substituting the residual token to preserve causal valid context. Verifies tracking `target_evaluations` incrementing exactly once, incrementing `accepted_tokens_count`, and tracking `kv_cache_length` via `len(accepted)`. | Verification loop halts correctly upon rejection. Replaces rejected token. Minor bugs in tracking `target_evaluations` or KV lengths that are easily spotted and fixed during the interview. | Evaluates all $K$ tokens independently even after a preceding token is rejected, creating a structurally invalid output sequence and violating causal dependency. |
| **Memory Trade-offs & Prefix Caching (Current)** | Defines KV cache growth explicitly in terms of accepted tokens + resampled token/fallback. Understands that a rejected token invalidates subsequent hypothetical KV states, resulting in a prefix-reuse constraint. Can quantify peak VRAM needed for holding two models. | Recognizes that the KV cache must only grow by the valid sequence length. Notes the VRAM penalty of the secondary model but struggles to articulate the prefix-reuse boundary at rejection. | Assumes $K$ tokens always consume $K$ KV slots regardless of acceptance, or fails to recognize the VRAM requirements of loading two full models into memory concurrently. |
| **Architectural Extensions (Optional/Follow-up)** | Provides concrete structural proposals for Medusa/EAGLE heads (eliminating a separate draft model) or Speculative Tree Attention (DAG instead of linear sequence) to boost acceptance bounds. | Can discuss high-level theoretical alternatives like N-gram drafting or temperature-scaled sampling, but cannot detail the API/tensor changes required. | Believes the basic Llama-style sibling-model linear drafting is the only way speculative decoding can be executed. |

## Weak vs strong by dimension

- **Sampling Math**: weak candidates accept drafts greedily or by fixed threshold, which silently changes the output distribution; strong candidates implement `min(1, pt/pd)` with zero-division guards and can explain residual resampling as the step that restores exactness.
- **Verification Mechanics**: weak candidates score all K tokens and keep them regardless of an early rejection, producing causally invalid sequences; strong candidates halt at the first rejection and substitute the residual token, tracking counters exactly.
- **Memory Trade-offs**: weak candidates assume the KV cache grows by K per pass; strong candidates tie cache growth to accepted tokens plus the resampled one, and name the two-model VRAM cost.
- **Architectural Extensions**: weak candidates treat linear sibling-model drafting as the whole design space; strong candidates can sketch tree attention or draft-head approaches with their concrete API changes.

## Red flags

- Acceptance by comparing argmax only when temperature is above zero.
- Verification continuing past the first rejection.
- KV cache sized by drafted length instead of accepted length.
- No awareness that two models coexist in memory.

## Probes that separate bands

- "Prove (or argue) the output distribution equals direct target sampling."
- "Walk the counters: what increments on an accepted token, a rejected one, a full-K acceptance?"
- "Your draft model uses a different tokenizer. What breaks?"

## Borderline calls

- Correct ratio math without the zero-division guard sits between average and strong; the guard is cheap and expected at L6.
- Naming Medusa or EAGLE without any structural detail earns no extension credit beyond average.

## Evidence to ask for

- The acceptance-ratio line and its `pd == 0` handling.
- The rejection short-circuit in the verification loop.
- The `kv_cache_length` computation and what feeds it.

*Note: level labels and signal bands in this rubric are grading artifacts for interview calibration, not measurements of any production system.*

## How to use this rubric

- Score the three "Current" dimensions first; they decide the band. Extensions can lift a strong candidate but cannot rescue a weak core.
- Ask for code-level evidence, not recollection: the acceptance ratio line, the short-circuit, and the KV bookkeeping are all directly inspectable.
- Distribution preservation is the whole point of the algorithm; any answer that sacrifices it without naming the sacrifice caps Sampling Math at weak.

## Calibrating borderline candidates

- A candidate who derives the acceptance ratio from first principles but writes a slightly buggy loop outranks one with perfect code and no understanding of why the formula is what it is.
- When torn, ask the rejected-token walkthrough; it exercises math, mechanics, and memory in one question.

## Common interviewer mistakes to avoid

- Do not award extension credit for naming architectures (Medusa, EAGLE) without structural detail.
- Do not accept "the draft model is just faster" as the speedup explanation; the speedup comes from parallel verification of K tokens in one target pass.
