# Interview Q&A

**Q: How do you prevent the LLM from dropping tables?**
A: Use a read-only database role. Additionally, parse the SQL with an AST and reject anything that isn't a SELECT statement.

**Q: How do you handle schemas that are too large for the context window?**
A: Embed table descriptions and column metadata into a vector database. Retrieve only the top-K relevant tables based on the user's natural language query.

**Q: How do you implement Row-Level Security?**
A: Dynamically wrap the generated query or inject WHERE clauses (e.g., `WHERE tenant_id = ?`) before executing it against the database.

