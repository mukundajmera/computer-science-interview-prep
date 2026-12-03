# Recommendation System with Feature Store (GenAI HLD)

## Problem Statement

Design a recommendation system powered by an online/offline feature store. The system must support two-tower retrieval, ranking, and point-in-time joins to avoid data leakage during offline training. It should also incorporate embedding refreshes and LLM-based reranking for personalization, while handling cold starts, experimentation, and a strict latency budget.

---

## Functional Requirements

1. Ingest user interaction events and item metadata into an offline/online feature store.
2. Generate candidate items using a two-tower retrieval model.
3. Rank candidates using a deep learning ranker incorporating online features.
4. Support optional LLM reranking for top candidates for explainability and personalized ordering.
5. Handle cold start for new users and items effectively.


### Example Scenarios

Three scenarios exercise the requirements end to end.

1. **Leakage caught in training:** a join without time semantics pairs a click with a user profile updated after the click; point-in-time joins reject the row, and the offline metric drops from its inflated value to its honest one.
2. **Reranker over budget:** the LLM reranker stage is offered too many candidates; the design truncates to the few a user might actually see, because reranking is a deliberate cost-explainability trade made per request, not a bulk operation.
3. **Brand-new item:** a newly listed item has no interactions yet; cold-start handling falls back to item metadata features and a small exploration budget until real interaction signals accumulate for it.

## Out of Scope

- Training the LLM used for reranking. The design calls an existing model.
- Research on model architectures for the two-tower retriever and the ranker. The design covers how they are served and fed with features.
- Advertising auctions, sponsored placement and manual merchandising rules.
- Client and UI design beyond the recommendation API.
- Consent management and legal review of user data use.

## Extended Technical Analysis

Each functional requirement hides the actual difficulty of the problem:

- Candidate generation is a recall problem under a latency budget: the catalog is far too large for anything but approximate retrieval.
- Ranking is where business value concentrates, which is why it earns the most expensive model and the freshest features.
- LLM reranking is a deliberate cost-explainability trade: it only makes sense for the few candidates a user might actually see.
- Cold start is not an edge case but a permanent condition, since both the user base and the catalog churn continuously.
