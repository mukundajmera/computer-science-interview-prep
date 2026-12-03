# Text-to-SQL Analytics Assistant System Design

## 1. 📝 Requirements Clarification
### Functional Requirements
- Schema retrieval based on user query
- Semantic layer mapping (business logic to tables/columns)
- SQL generation with validation, sandbox, and read-only guards
- Self-correction mechanism upon execution error
- Row-level security enforcement dynamically applied
- Execution-accuracy evaluation and logging
- Caching for repeated queries
- Handling injection risks securely

### Non-Functional Requirements
- High availability for analytics queries
- Low latency for query translation
- Secure query execution (no destructive operations)

## 2. 📊 Back-of-Envelope Estimation
- 10k users, 50 queries/user/day = 500k queries/day
- ~10 QPS average, ~50 QPS peak
- Token usage: ~2k input (schema + prompt), ~500 output (SQL + explanation)

## 3. 🏗️ Architecture
```mermaid
flowchart TD
    User --> API_Gateway
    API_Gateway --> Text2SQL_Service
    Text2SQL_Service --> Cache_Layer
    Text2SQL_Service --> Schema_Retrieval
    Text2SQL_Service --> LLM_Model
    Text2SQL_Service --> SQL_Validator
    SQL_Validator --> Sandbox_Executor
    Sandbox_Executor --> Data_Warehouse
```

- [Sandboxed SQL Validation & Execution Diagram](../../../diagrams/exec.mmd)
- [Bounded SQL Self-Correction Loop Diagram](../../../diagrams/corr.mmd)

### Component Responsibilities
- **Text2SQL_Service:** orchestrates the request - cache lookup, schema retrieval, generation, validation, execution - and owns the retry limit.
- **Schema_Retrieval:** returns the top-k relevant tables so the prompt stays near the ~2k input-token budget instead of carrying the whole schema.
- **SQL_Validator:** parses the generated SQL and allows exactly one read-only SELECT; anything else is rejected before execution.
- **Sandbox_Executor:** runs validated SQL with read-only credentials against the warehouse and returns either rows or the database error that drives self-correction.

## 4. Model Selection & Routing
- Code Llama or GPT-4 for SQL generation.
- Fallback routing for high-complexity queries.

## 5. RAG Pipeline (Schema Retrieval)
- Vector DB stores table descriptions, schemas, and semantic meanings.
- Retrieve top-k relevant tables based on user question.

## 6. Safety & Guardrails
- Read-only database credentials.
- AST parsing to block INSERT/UPDATE/DELETE/DROP.
- Enforce RLS by appending WHERE clauses for the current user tenant.

## 7. Evaluation
- Track SQL execution success rate.
- Self-correction loop: if SQL fails syntax or logic error from DB, feed error back to LLM.

## 8. Cost Analysis
- Caching hits will reduce LLM token costs by ~40%.


## 📊 Diagrams

- The inline flowchart in section 3 shows the request path from the API gateway through cache, schema retrieval, the model, the SQL validator and the sandbox executor to the warehouse.
- [Sandboxed SQL validation and execution](../../../diagrams/exec.mmd) - shows the AST check that allows a single SELECT, rejection of writes and stacked queries, parameterized row-level security injection, and read-only execution.
- [Bounded self-correction loop](../../../diagrams/corr.mmd) - shows a failed execution feeding the error and schema back to the model for a repair, re-validated, with a retry limit.
