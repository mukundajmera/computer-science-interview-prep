# Pitfalls in Text-to-SQL

- **Hallucinated Columns:** The LLM invents column names. (Solved by strict schema context and self-correction).
- **Destructive Queries:** The LLM generates DROP TABLE. (Solved by read-only DB roles and AST validation).
- **Data Leakage:** Users querying data outside their tenant. (Solved by Row-Level Security / RLS).
- **High Token Costs:** Passing the entire DB schema to the LLM. (Solved by RAG / schema retrieval).
- **Unbounded Self-Correction:** Feeding database errors back to the model without a retry cap. Candidates add the loop because it clearly helps, but without a limit a persistently broken query burns tokens on every attempt and the user waits indefinitely. Notice it when p95 latency spikes track error rates. Fix: a small fixed retry limit, then return the error to the user.
- **Validating SQL by String Matching:** Blocking keywords like DROP or DELETE with regular expressions. It misses obfuscated or comment-wrapped statements and false-positives on legitimate identifiers containing those words. Notice it when valid queries fail validation or a review finds a bypass. Fix: parse the SQL into an AST and allow exactly one read-only SELECT.
- **RLS Only in the Prompt:** Asking the model to include the tenant filter in the SQL it writes. The model may omit it, and nothing downstream checks. Notice it only after a cross-tenant result leaks. Fix: inject the tenant WHERE clause at execution time, after generation, so the model cannot drop it.
- **Tenant-Blind Caching:** Keying the result cache on the question text alone, so one tenant's cached answer is served to another. Notice it with a fixture where two tenants ask the identical question and must get different rows. Fix: make tenant identity part of every cache key.
- **Execution Success Treated as Correctness:** A query that runs without error can still answer the wrong question (wrong join, wrong aggregation). Notice it when dashboards show high success rates while users report wrong numbers. Fix: track execution accuracy against known-answer evaluation sets alongside the success rate.
- **Whole-Schema Prompts:** Sending the entire schema on every request. Token usage grows with schema size and generation quality drops as irrelevant tables crowd the prompt. Notice it in token spend that scales with warehouse size rather than question count, and in degraded answers once irrelevant tables crowd out the relevant ones. Fix: top-k schema retrieval per question, which keeps input near the design's ~2k-token budget on every request.

