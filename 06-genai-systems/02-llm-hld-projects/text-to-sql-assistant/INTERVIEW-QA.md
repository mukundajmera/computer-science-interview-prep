# Interview Q&A

**Q: How do you prevent the LLM from dropping tables?**
A: Use a read-only database role. Additionally, parse the SQL with an AST and reject anything that isn't a SELECT statement.

**Q: How do you handle schemas that are too large for the context window?**
A: Embed table descriptions and column metadata into a vector database. Retrieve only the top-K relevant tables based on the user's natural language query.

**Q: How do you implement Row-Level Security?**
A: Dynamically wrap the generated query or inject WHERE clauses (e.g., `WHERE tenant_id = ?`) before executing it against the database.

**Q: How does the self-correction loop work, and how do you keep it bounded?**
A: When execution fails, the database error is fed back to the model together with the schema context, and the model produces a repaired query. The repair passes through the same AST validation and sandbox as the original attempt. The loop is bounded by a small fixed retry limit, so a persistently broken query terminates instead of looping forever. When the limit is hit, the user receives the error and the last attempted query rather than silence. The trade-off is latency: each retry adds a full model round trip, so the limit doubles as a latency guardrail.

**Q: Why is AST validation better than keyword blocking?**
A: Keyword blocking inspects the SQL text, so it can be bypassed with comments, case tricks, or encoding, and it false-positives on legitimate identifiers that contain blocked words. AST validation parses the statement, so it checks structure rather than spelling: exactly one statement, and that statement must be a SELECT. It also composes with the read-only database role, which remains as a second layer if the first ever fails. The weakness to name is dialect coverage: the parser must understand the warehouse's SQL dialect, or valid queries get rejected.

**Q: How do you enforce row-level security without trusting the model?**
A: The tenant filter is injected after generation, at execution time, rather than left in the prompt. The validator or executor wraps the query, or appends the caller's tenant predicate, before it runs under read-only credentials. Because the model never controls this step, a prompt-injection attempt inside the question cannot remove the filter. The failure case worth discussing is a tenant filter mapped to the wrong column for a given table, which the semantic layer must define correctly.

**Q: What belongs in the semantic layer?**
A: The semantic layer maps business vocabulary, such as "revenue" or "active customer", to concrete tables, columns, and aggregations. Without it the model guesses, and two phrasings of the same question can produce different SQL. It also carries the tenant-column mapping that row-level security depends on. The trade-off is maintenance: the layer is one more artifact that must stay in sync with the warehouse as schemas evolve.

**Q: How do you measure quality?**
A: The primary metric is execution accuracy: whether the generated query returns the correct answer on a known-answer test set. Execution success rate, the share of queries that run without error, is necessary but not sufficient, because a query can run and still be wrong. Both are logged per request so regressions are visible over time. The trap is optimizing success rate alone, which can rise while accuracy falls.

