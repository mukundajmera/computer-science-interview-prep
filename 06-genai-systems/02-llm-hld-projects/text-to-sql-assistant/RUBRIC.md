# Grading Rubric

- **Schema Retrieval (20%):** Uses RAG or similar to fetch relevant schema parts.
- **Security & Guardrails (30%):** Solid defense against injection, strict read-only execution, RLS.
- **Self-Correction (20%):** Handles SQL execution failures gracefully.
- **Caching & Performance (15%):** Uses semantic or SQL caching.
- **Evaluation (15%):** Tracks execution accuracy.

### What weak, solid, and strong look like

- **Schema Retrieval (20%):** weak sends the whole schema on every call; solid retrieves top-k tables by embedding similarity; strong also handles the miss case, where retrieval returns the wrong tables and the failure is recovered by self-correction or re-retrieval.
- **Security & Guardrails (30%):** weak asks the model nicely to behave; solid validates generated SQL with an AST check and read-only credentials; strong layers the defenses - AST validation, read-only role, sandboxed execution, tenant filters injected after generation - and can say what each layer catches that the others miss.
- **Self-Correction (20%):** weak retries blindly; solid feeds the database error back to the model; strong bounds the loop with a fixed retry limit, re-validates every repair, and defines what the user sees when the limit is hit.
- **Caching & Performance (15%):** weak has no cache; solid caches repeated questions; strong makes cache keys tenant-aware and can quantify a hit against the ~2k-input / 500-output token budget.
- **Evaluation (15%):** weak demos happy paths; solid logs execution success; strong tracks execution accuracy against known-answer sets and separates "ran without error" from "answered the question".

### Worked example: load and token budget

The estimation anchor comes from the design's own numbers: 10k users x 50 queries/day = 500k queries/day, about 10 average QPS and 50 at peak, with roughly 2k input and 500 output tokens per generation. A strong candidate uses these to size the cache - at the design's own ~40% savings estimate, hits avoid about 200k generations per day - and to argue that peak load is a serving problem, not a model-quality problem.

Applied to scoring: a candidate who quotes these constraints unprompted shows they read the problem; one who sizes for millions of QPS has replaced the stated scale with an invented one. The bands above reward the first behavior. Note that 10 average QPS with 50 QPS peaks means the service tier, not the model tier, absorbs most scaling work, and the cache exists to protect the model tier from repeated questions rather than from volume alone.

