# Problem: Text-to-SQL Analytics Assistant

## Problem Statement

Design a natural language to SQL analytics assistant.
Users should be able to type questions like "What is our revenue by region this month?" and get an executed data result.
The system needs to understand the database schema, handle security (RLS, read-only), prevent injection, self-correct errors, and provide execution accuracy.

## Functional Requirements

1. **Question to result**: Turn a business question into SQL, run it, and return the data.
2. **Schema retrieval**: Find the tables and columns relevant to the question instead of sending the whole schema.
3. **Semantic layer**: Map business terms such as "revenue" to the right tables and columns.
4. **Safe SQL**: Allow one read-only SELECT. Reject writes, DDL and stacked statements, and run the query with read-only credentials in a sandbox.
5. **Row-level security**: Apply the current user's tenant filter to every query.
6. **Self-correction**: When the database returns an error, retry with the error fed back to the model, up to a small fixed limit.
7. **Caching**: Reuse results for repeated questions.
8. **Evaluation and logging**: Record execution success and accuracy so quality can be tracked.

### Non-Functional Targets

- Load: 10k users at 50 queries/user/day is 500k queries/day, about 10 average QPS with ~50 QPS peaks.
- Token budget: roughly 2k input tokens (schema plus prompt) and 500 output tokens (SQL plus explanation) per generation.
- Security: no path may execute anything but one read-only SELECT under the caller's tenant filter.
- Quality: execution success and accuracy are both measured, so regressions surface in metrics rather than anecdotes.

### Example Scenarios

1. **Schema too big:** a warehouse has hundreds of tables; retrieval narrows the prompt to the handful relevant to "revenue by region", keeping input near the ~2k-token budget.
2. **First attempt fails:** the generated SQL references a column that does not exist; the database error is fed back to the model with the schema, and the corrected query re-validates and runs within the retry limit.
3. **Cross-tenant attempt:** a user asks for "all customers"; the executor injects the caller's tenant filter, so the result only ever contains that tenant's rows.

## Out of Scope

- Writing or changing data. The assistant is read-only.
- Building the data warehouse, data pipelines or the semantic layer's source models.
- Charting and dashboard design beyond returning result rows.
- Training or fine-tuning the SQL model.
- Cross-database joins across separate warehouses.
