# Amazon Locker — Interview Scoring Rubric

## Scoring overview

| # | Dimension | Weight | Key signal |
|---|---|---|---|
| 1 | Requirements clarity | 15% | Correct scope and failure behavior |
| 2 | Entity modeling | 25% | Locker/token/compartment responsibilities |
| 3 | State correctness | 25% | Expiry, occupancy, and pickup transitions |
| 4 | Extensibility | 20% | Policy abstraction, reservation evolution |
| 5 | Communication and code quality | 15% | Deterministic, test-friendly design |

## Scale descriptors

| Score | Descriptor |
|---|---|
| **1 — Poor** | Blurry ownership, no clear token-expiry behavior, mutable ad-hoc logic. |
| **3 — Acceptable** | Correct baseline flows with clear error handling and valid entity boundaries. |
| **5 — Strong** | Clean policy/state abstractions, reservation extension path, deterministic testability. |

## Weak vs Strong per Dimension
- **Requirements clarity:** weak answers invent notifications or payments; strong answers hold the stated out-of-scope line and name the failure behaviors instead.
- **Entity modeling:** weak answers make the token a string in a map; strong answers give `AccessToken` expiry ownership and the compartment a real status machine.
- **State correctness:** weak answers mint tokens at reserve and never consume them; strong answers mint at confirm and consume at pickup, atomically.
- **Extensibility:** weak answers chain if-else on size; strong answers route allocation through the `AllocationPolicy` interface with ordered fallback.
- **Testability:** weak answers sleep in tests; strong answers inject the `Clock` and keep IDs deterministic.

## Red Flags
- A token that can open its compartment twice.
- Fallback allocation that lands in a broken compartment.
- `System.currentTimeMillis()` (or equivalent) sprinkled through business logic.
- A reservation sweep that can free a compartment mid-confirm.

## Mid-Interview Probes
- Present a consumed token again: what rejects it, missing or expired, and why does the distinction matter?
- A MEDIUM package arrives with only LARGE compartments free: trace the fallback and name the class that owns the choice.
- The sweep and a confirm land on the same reservation simultaneously: which wins, and what guards it?

## Anchoring a Score
Score dimension 3 on the two atomic moments (mint at confirm, consume at pickup); they carry the whole correctness story.

Rubric scores and weights are rubric artifacts that steer the evaluation conversation, not factual claims about the code.

## Beginner vs Staff
A beginner ships deposit and pickup for the happy path. A Staff candidate ships the same flows plus the three lifecycles kept separate, one clock, and a policy seam that lets the next three features land without edits to the core.

## Related reading
- The reserve-confirm split mirrors the classic two-phase resource pattern; name it and the design choices stop looking accidental.
Use the probes to separate candidates who operated systems from those who read about them.
Score the atomic moments, not the diagram of the flows.
Band descriptors steer the conversation; they are not measurements of the code.

## Cross-links
- [Problem](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
- [Follow-ups](./FOLLOW-UPS.md)
- [Pitfalls](./PITFALLS.md)
- [Strong answer](./STRONG-ANSWER.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
