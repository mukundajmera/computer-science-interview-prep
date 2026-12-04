# PROBLEM for AI Search Engine (Perplexity-style)

This document provides substantive, problem-specific design guidance for building a multi-tenant AI search engine.

## Problem Statement

Design a multi-tenant AI search engine in the style of Perplexity. A user types a question in natural language and gets back a short answer, written by an LLM from retrieved web sources, with each claim tied to a numbered citation. The answer streams so the first words appear quickly. Many organizations (tenants) share the platform, so cost, quotas and cache entries must be tracked per tenant.

## Functional Requirements

1. **Query understanding**: Split a compound question into sub-queries, fix typos, resolve time words such as "last year", and skip decomposition for simple lookups.
2. **Hybrid retrieval**: Fetch candidates for each sub-query from a vector index and a keyword (BM25) index, running the searches in parallel.
3. **Reranking**: Cut the candidate pool to a small, relevant set with a cross-encoder before generation.
4. **Grounded answers with citations**: Generate an answer only from the retrieved passages and attach a citation to each claim. Say so when the sources do not support an answer.
5. **Streaming**: Send tokens to the client as they are generated.
6. **Caching**: Reuse results for repeated queries and common decompositions.
7. **Freshness**: Pick up new pages from feeds and news sources so time-sensitive questions use recent content.
8. **Per-tenant accounting**: Record cost per query and aggregate it by user and tenant for quotas and billing inputs.

## Out of Scope

- Training or pre-training the base language model, the embedding model or the reranker.
- Image, video and voice search.
- The billing system itself. This design only produces the per-tenant cost data it consumes.
- Ads, sponsored results and personalized ranking from long-term user profiles.
- Browser or mobile client design beyond the streaming contract.

### Deep Dive: Query Decomposition

The requirement: a compound question becomes atomic sub-queries, typos get fixed, and time words like "last year" resolve against the request date, while a simple lookup skips decomposition entirely. The hard part is restraint: every extra sub-query multiplies retrieval work and the tokens sent to the generator, so the unit's code caps decomposition at MAX_SUB_QUERIES = 5.

### Deep Dive: Web Retrieval

The requirement: each sub-query fetches candidates from a vector index and a keyword (BM25) index, run in parallel. The hard part is that the two paths fail differently. BM25 nails exact strings like product names and error codes but misses paraphrases; dense retrieval captures meaning but can drift off-topic. Time-sensitive questions also need a freshness path that slower batch indexing cannot provide.

### Deep Dive: Reranking

The requirement: cut the candidate pool to a small, relevant set with a cross-encoder before anything reaches the generator. The hard part is that reranking sits squarely on the critical path to the first token: the design gives it 80 ms at P50 and 150 ms at P99 to take the pool from Top-20 down to Top-5, so model size and batch shape are budget decisions, not quality luxuries.

### Deep Dive: Grounded Generation with Citations

The requirement: the answer is written only from retrieved passages, every claim carries a numbered citation, and the system says so when the sources do not support an answer. The hard part is containment: the generator must not leak parametric knowledge into the answer, and the citation mapping must survive from retrieval scores all the way to the rendered text.

### Deep Dive: Streaming

The requirement: tokens reach the client as they are generated, so the first words appear quickly even though the full answer takes longer. The hard part is that streaming removes the chance to revise: once a token is sent it cannot be withdrawn, so verification of the packed context has to happen before generation starts.

### Deep Dive: Caching

The requirement: repeated queries and common decompositions reuse earlier results. The hard part is the tenancy rule: the platform is multi-tenant, and cache entries, quotas and accounting are tracked per tenant, so cache keys must be tenant-scoped or one organization's cached answer leaks into another's quota and results.

### Deep Dive: Freshness and Cost

The requirement: new pages from feeds and news sources reach the index fast enough for time-sensitive questions, and every query's resource use is recorded and aggregated by user and by tenant. The hard part is that these pull against each other: continuous freshness work is a standing cost whether or not anyone asks time-sensitive questions.

### Deep Dive: Evaluation

The requirement: answer groundedness and citation accuracy are measured, alongside latency and per-tenant resource use. The hard part is that groundedness is a judgment, not a string match: a fluent answer can cite a source that does not support the claim, so evaluation has to check the claim against the passage, not the citation's presence.
