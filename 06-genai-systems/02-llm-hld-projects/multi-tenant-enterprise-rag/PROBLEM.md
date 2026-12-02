# Multi-Tenant Enterprise RAG

## Problem Statement

Design a multi-tenant enterprise Retrieval-Augmented Generation (RAG) system. The system needs to support 1,000 enterprise tenants, storing 100M documents ingested from sources like Confluence, Google Drive, Jira, and S3. 

### Core Requirements
*   **Scale:** 1,000 enterprise tenants.
*   **Data Volume:** 100M documents across various data sources (Confluence, Google Drive, Jira, S3). Note: The 100M documents target is a scenario assumption with a budget, not benchmark evidence.
*   **Security:** Cross-tenant, strict user-level RBAC/ABAC ACL permissions must be enforced at retrieval time. Revocation and retrieval guarantees must be explicitly stated for each stage (Ingestion, Processing, Retrieval, Filtering).
*   **Latency:** Sub-500ms retrieval p95 SLA. Note: The p95 SLA target is a scenario assumption with a budget, not benchmark evidence.

### System Components
*   **Ingestion:** Document ingestion with CDC (Change Data Capture) connectors.
*   **Processing:** Chunking with ACL metadata inheritance.
*   **Retrieval:** Hybrid retrieval (dense embeddings + BM25 keyword search) aggregated via Reciprocal Rank Fusion (RRF).
*   **Filtering:** Single-stage in-engine ACL filtering to avoid post-filter recall cliffs.
*   **Reranking:** Cross-encoder reranking.

## Functional Requirements

1. **Ingest** documents from Confluence, Google Drive, Jira and S3 through change-data-capture connectors, so edits and deletions reach the index.
2. **Chunk with ACLs**: each chunk inherits the access-control metadata of its source document.
3. **Hybrid retrieval**: run dense and BM25 searches for a query and merge the two ranked lists with Reciprocal Rank Fusion.
4. **Enforce access at query time**: apply the tenant and user-level permissions inside the search engine in one stage, so a user never sees another tenant's or an unauthorized chunk.
5. **Rerank** the filtered candidates with a cross-encoder before they go to generation.
6. **State revocation behavior** for each stage (ingestion, processing, retrieval, filtering): how fast a removed permission stops affecting results.

## Why this is hard

The difficulty is not retrieval quality; it is retrieval quality under a security constraint. ACL filtering, if applied naively after retrieval, destroys recall: the top-k fills with documents the user cannot see, leaving the generator starved. Moving the filter into the engine solves recall but forces every chunk to carry ACL state, and that makes ingestion, revocation, caching, and citation all security-sensitive. Every stage has to state its trust boundary.

## Clarifications to ask before designing

- Are ACLs user-level, group-level, or both (RBAC vs ABAC)?
- What revocation delay is tolerable, and is it a compliance question?
- Is the sub-500ms p95 measured to first token or to full response?
- Are cross-tenant queries ever legitimate?
- Which sources are in scope at launch (Confluence, Drive, Jira, S3 are listed; connectors are work)?

## End-to-end scenario

1. A Confluence page is created or updated; the CDC connector emits a change event.
2. Ingestion chunks the page; every chunk inherits the page's ACL list and tenant ID.
3. Chunks are indexed into both the vector store and the BM25 index.
4. A user queries; both retrieval paths return ACL-filtered candidates (~100 per path).
5. RRF fuses the lists deterministically; the cross-encoder reranks the top 20-30.
6. The LLM answers using only the filtered context; the application verifies every cited chunk_id against that context.
7. The user's access is later revoked; CDC emits an update, and every affected chunk's `acl_list` is corrected, with the propagation window documented.

## Constraints

- 1,000 tenants, 100M documents, sub-500ms p95 retrieval (scenario assumptions, per the notes above).
- No post-filter-only designs: the recall-cliff argument is central to the problem.

## Out of scope

- Model selection and training for embeddings or the generator.
- Connector implementation details per source system.
- Billing, quotas, and per-tenant cost attribution.

## Interview framing

- Time-box: land the ACL filtering decision, the hybrid retrieval path, and the trust boundaries before discussing scale numbers.
- The scenario numbers (1,000 tenants, 100M docs, sub-500ms p95) are assumptions to design against, per the notes, not benchmarks to cite.
