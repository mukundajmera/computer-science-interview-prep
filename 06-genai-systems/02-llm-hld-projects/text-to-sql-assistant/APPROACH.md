# How to Approach: Text-to-SQL

1. **Clarify Scope:** Identify the target databases, schema complexity, and user personas.
2. **Schema Management:** How do we give the LLM context? Discuss semantic layer vs raw schema.
3. **Security:** Explain sandbox execution, AST validation, read-only roles, and injection prevention.
4. **Reliability:** Self-correction loop for SQL syntax or execution errors.
5. **Performance:** Caching identical natural language queries or identical resulting SQL queries.

