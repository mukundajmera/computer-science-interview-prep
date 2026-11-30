# Pitfalls in Text-to-SQL

- **Hallucinated Columns:** The LLM invents column names. (Solved by strict schema context and self-correction).
- **Destructive Queries:** The LLM generates DROP TABLE. (Solved by read-only DB roles and AST validation).
- **Data Leakage:** Users querying data outside their tenant. (Solved by Row-Level Security / RLS).
- **High Token Costs:** Passing the entire DB schema to the LLM. (Solved by RAG / schema retrieval).

