# DESIGN for AI Search Engine (Perplexity-style)

This document provides substantive, problem-specific design guidance for building a multi-tenant AI search engine.

## Latency Budget Table
| Stage | P50 (ms) | P99 (ms) | Notes |
|---|---|---|---|
| API Gateway & Routing | 10 | 25 | Rate limiting, auth |
| Query Decomposition (LLM) | 150 | 300 | Llama 3 8B, batched |
| Web Retrieval (Vector + BM25) | 100 | 250 | Concurrent scatter-gather |
| Reranking (Cross-Encoder) | 80 | 150 | Top-K=20 to Top-K=5 |
| Context Packing & Verification | 20 | 50 | CPU bound |
| LLM Generation (TTFT) | 400 | 800 | Time to first token |
| LLM Token Streaming | 15/token | 30/token | Token generation rate |

## Architecture Diagram
```mermaid
flowchart TD
  User[User Client] --> API[API Gateway]
  API --> Orchestrator[Search Orchestrator]
  Orchestrator --> Decomp[Query Decomposition LLM]
  Orchestrator --> Retrieval[Hybrid Retrieval Engine]
  Retrieval --> Rerank[Cross-Encoder Reranker]
  Rerank --> Gen[Grounded Generator LLM]
  Gen --> User
```

## Sequence Diagram (Streaming)
```mermaid
sequenceDiagram
  participant Client
  participant API
  participant Engine
  participant LLM
  Client->>API: GET /search?q=...
  API->>Engine: Forward Query
  Engine->>Engine: Retrieve & Rerank
  Engine->>LLM: Prompt with Context
  LLM-->>Engine: Stream Tokens
  Engine-->>API: SSE Stream
  API-->>Client: Render UI incrementally
```

## Cost Breakdown
```mermaid
pie title Query Cost Distribution
  "LLM Generation" : 45
  "Web Retrieval API" : 25
  "Reranking Compute" : 15
  "Decomposition LLM" : 10
  "Vector DB IO" : 5
```

### Deep Dive: Query Decomposition

A dedicated decomposition LLM call sits first in the budget: 150 ms at P50, 300 ms at P99, batched. Its output is bounded before anything downstream runs: the v1 code enforces MAX_SUB_QUERIES = 5, so a runaway decomposition cannot multiply retrieval fan-out or generation tokens. Skipping decomposition for simple lookups is a production requirement from PROBLEM; v1 does not implement a skip: its RuleBasedDecomposer always runs, returning a simple question as a single sub-query. The cap itself is enforced inside the decomposer (parts[:MAX_SUB_QUERIES]).

### Deep Dive: Web Retrieval

Retrieval is budgeted at 100 ms at P50 and 250 ms at P99 as a concurrent scatter-gather across the vector index and the BM25 index, so the slower path, not their sum, sets the stage latency. The v1 code retrieves RETRIEVE_TOP_K = 20 candidates per sub-query behind the same interface pattern; the fake is a single InMemoryHybridRetriever that combines BM25-style term scoring with embedding cosine at equal weights, not two separate index backends.

### Deep Dive: Reranking

The cross-encoder reranker takes the pool from Top-20 to RERANK_TOP_N = 5, budgeted at 80 ms at P50 and 150 ms at P99. Those constants are wired through the v1 code so the orchestration, not just the prose, reflects the narrowing. The stage is placed after retrieval and before context packing so the generator never sees unranked candidates.

### Deep Dive: Grounded Generation with Citations

Context packing and verification are CPU-bound and cheap (20 ms at P50, 50 ms at P99); the expensive part is generation itself, with time to first token budgeted at 400 ms at P50 and 800 ms at P99. Citation mapping is part of the v1 contract: the deterministic fake generator produces answers whose claims resolve to the retrieved sources, so groundedness is testable offline without any model.

### Deep Dive: Streaming

After first token, streaming runs at 15-30 ms per token over SSE, as the sequence diagram shows: the LLM streams to the engine, the engine streams to the API, the API renders incrementally to the client. The design consequence is that all verification happens pre-generation; the stream itself carries no opportunity for correction.

### Deep Dive: Caching

Caching is part of the v1 contract: the orchestrator returns a result marked cached on repeats, behind the same interfaces as the live path, so hit and miss behavior are both testable. Note the keying difference: v1's caches are keyed by the exact query string only, while the production design requires tenant-scoped keys, because quotas and accounting are per tenant; a cache that ignores tenancy quietly moves one tenant's spend onto another's results.

### Deep Dive: Freshness and Cost

The cost pie puts generation at 45% of per-query spend, the retrieval API at 25%, reranking at 15%, decomposition at 10% and vector IO at 5%. That ordering drives the freshness stance: a separate continuously updated path for news and feeds is affordable only because it bypasses the slow batch pipeline, and per-tenant metering of every stage is what turns this breakdown from a diagram into quota enforcement.

### Deep Dive: Evaluation

The v1 design makes evaluation executable rather than aspirational: every model call sits behind an interface with a deterministic fake, so orchestration, citation mapping, caching and failure semantics all run in offline tests with no network and no provider SDK. The fakes make no quality claims; they exist so the pipeline's behavior can be asserted exactly, and real models slot into the same interfaces for quality evaluation.

## 📊 Diagrams

- [Search architecture](./diagrams/arch.mmd) - shows the serving architecture: client through the API gateway to a search orchestrator that uses an LLM for query decomposition.
- [Query cost distribution](./diagrams/cost.mmd) - breaks down per-query cost: LLM generation dominates, followed by the web retrieval API and reranking compute.
- [Query sequence](./diagrams/seq.mmd) - traces a query from the client through the API to the search engine.
