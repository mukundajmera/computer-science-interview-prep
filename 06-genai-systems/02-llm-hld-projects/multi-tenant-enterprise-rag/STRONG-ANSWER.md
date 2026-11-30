# Strong Answer

**Say:** "To guarantee strict ACL enforcement without suffering from post-filter recall cliffs, I will implement single-stage in-engine ACL filtering at the Vector DB level."

**Say:** "For optimal retrieval accuracy, I'll use a hybrid search strategy combining BM25 keyword search and dense vector embeddings. The results from both will be fused using Reciprocal Rank Fusion (RRF) before passing the top candidates to a cross-encoder for final reranking."

## Facts to have on call

- Scale: 1,000 tenants, 100M documents, sub-500ms p95 retrieval (scenario assumptions with budgets, per PROBLEM).
- Retrieval: hybrid BM25 + dense, ~100 candidates per path, RRF fusion, cross-encoder on the top 20-30.
- Chunk schema: `chunk_id`, `score`, `tenant_id`, `acl_list`; ACLs inherited per chunk at ingestion.
- Cache key: `(tenant_id, user_id, query_hash)`; per-tenant keys are unsafe under heterogeneous RBAC.
- Citations: the application verifies cited chunk_ids against the ACL-filtered context.
- Revocation: CDC propagates tombstones per chunk; there is a known revocation delay until propagation lands.

## Trade-offs to name unprompted

| Choice | Benefit | Cost |
|---|---|---|
| In-engine ACL filtering | No recall cliff | ACL state duplicated onto every chunk |
| Hybrid + RRF | Exact-match and semantic recall in one rank | Two indexes to keep consistent |
| Cross-encoder on 20-30 | High-quality final ranking within the SLA | Deeper candidates never reranked |
| Per-user cache keys | No cross-user leakage | Lower cache hit rates |

## Failure mode to volunteer

"The failure I would volunteer is the revocation window: CDC propagation is asynchronous, so a revoked document can answer a query for a short, bounded time. I would state that delay as an explicit trust-boundary property with a propagation target, and I would not pretend it is zero. The second is citation trust: the model can cite anything, so the application must verify cited chunk_ids against the filtered context before returning."

## What not to claim

- Do not claim post-filtering is equivalent; the recall cliff is the reason for the architecture.
- Do not claim instant revocation; the design has a bounded delay by construction.
- Do not claim the LLM's citations are trustworthy without the verification step.

## Likely follow-up Q&A

- **Q: Why RRF over a weighted score sum?** A: BM25 and cosine scores live on incomparable scales; RRF fuses ranks, not scores, so no normalization guesswork.
- **Q: Why not filter at the application layer?** A: Top-k would fill with inaccessible docs; the generator gets starved or, worse, someone relaxes the filter under pressure.
- **Q: How does a new document become searchable?** A: CDC event, chunking with ACL inheritance, dual index writes; searchability follows index commit, not upload.

## Closing line

"The architecture is one decision applied everywhere: security lives inside the retrieval path, not around it, and every stage, ingestion, caching, citation, revocation, states its trust boundary against that decision."

## Structuring the 45 minutes

- 0-5 min: requirements and the recall-cliff clarification; get the ACL constraint on the record before drawing anything.
- 5-20 min: ingestion with ACL inheritance, dual-index writes, and the query path through hybrid retrieval and RRF.
- 20-35 min: the three trust boundaries (revocation, cache, citation) with the delay and verification stories.
- 35-45 min: trade-offs, the volunteered failure modes, and follow-up Q&A.

## Signals the interviewer is scoring

- Whether the ACL filter is inside the engine without being prompted.
- Whether cache keys include user_id unprompted.
- Whether revocation is described with an honest delay or a hand-wave.
- Whether citation verification appears before the closing, not after a hint.

## Cross-links

- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Follow-ups](./FOLLOW-UPS.md)
