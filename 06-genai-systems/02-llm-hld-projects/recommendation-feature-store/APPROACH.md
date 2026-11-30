# Approach

1. **Feature Store**: Use a dual-database design. Offline store (e.g., S3/Snowflake) for batch processing and point-in-time joins to prevent training skew. Online store (e.g., Redis/DynamoDB) for low-latency inference lookups. Ensure feature-freshness parity.
2. **Retrieval**: Implement a two-tower model (User Tower, Item Tower) for efficient candidate generation using ANN (Approximate Nearest Neighbor) search (e.g., FAISS/Milvus).
3. **Ranking**: Use a heavy ranking model (e.g., DLRM) to score the retrieved candidates using rich real-time and historical features.
4. **LLM Reranking**: For the top few candidates, optionally use an LLM for nuanced reranking and generating explanation text (e.g., "Recommended because you watched X").
5. **Cold Start**: Employ multi-armed bandit strategies and content-based filtering (using LLM-generated embeddings of item descriptions) for new items/users.
6. **Experimentation**: Integrate an A/B testing framework to route traffic to different retrieval/ranking combinations.


## Choosing the Right Ranking Model
For the ranking stage, we evaluated Gradient Boosted Decision Trees (GBDTs like XGBoost) against Deep Learning Recommendation Models (DLRM). While GBDTs are easier to train and interpret, DLRMs excel at handling massive, highly sparse categorical features (like user IDs and item IDs) via embedding tables. Given our scale of 100M+ items and 10M+ users, DLRM is the only viable approach for the heavy ranker.

## Addressing the Cold Start Problem
Cold start is the hardest challenge in recommendation systems. For new items with no clicks, collaborative filtering fails completely. Our approach leverages GenAI: when an item is uploaded, an LLM processes its title, description, and tags to output a dense semantic vector. This zero-shot embedding is inserted into the Vector DB, allowing the item to be recommended based purely on its content similarities to a user's past interests.


## Extended Technical Analysis

The funnel shape is the load-bearing decision: retrieval must stay cheap enough to run over the whole catalog, while ranking can be expensive because it only sees the survivors.

- Two-tower retrieval precomputes item embeddings offline, so the online path is one user embedding plus an approximate nearest neighbor lookup.
- The DLRM ranker is justified only after the candidate set is small; its cross features are what the two-tower model cannot express.
- LLM reranking is capped at the top few candidates because its per-candidate cost is orders of magnitude above the ranker's; it earns its budget through explainability, not throughput.
- Cold start belongs in the approach, not the appendix: bandit exploration and content-based fallbacks are what keep new items discoverable before interaction data exists.
