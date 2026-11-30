# Comparison

| System | Focus | Key Technology |
|---|---|---|
| Recommendation Feature Store | Personalization, Skew prevention | Two-Tower, Feature Store, LLM Reranker |
| [Video Recommendations](../../../04-hld-projects/video-recommendations/) | Media ranking, feedback loops | Core ranking architecture without explicit GenAI/LLM reranking focus |
| [Semantic Retrieval Platform](../semantic-retrieval-platform/) | Document retrieval, permissions | Hybrid Search, Vector DBs, ACLs |


## Feature Store vs. Traditional Data Warehouse
A traditional Data Warehouse (like Snowflake or Redshift) is excellent for analytical queries (OLAP) but terrible for single-row lookups at high QPS. The Feature Store architecture explicitly splits the storage: it uses the Data Warehouse for batch training data, but syncs the latest feature values to a low-latency key-value store (like Redis or DynamoDB) for online serving. This dual-store approach is the defining characteristic of a modern ML system.

## Two-Tower vs. Cross-Encoder for Retrieval
A Cross-Encoder feeds both the user context and the item context into a Transformer simultaneously. This allows deep attention mechanisms to compare them, yielding high accuracy. However, you cannot pre-compute the item embeddings, meaning you have to run the model on all 100M items at runtime (impossible). A Two-Tower model processes them independently, allowing you to pre-compute item embeddings offline and use an ANN index. Two-Tower is mandatory for retrieval; Cross-Encoders are strictly for reranking.



## Extended Technical Analysis

The comparisons above turn on one axis: how much context each option can afford per decision.

- A warehouse answers questions about all of history in minutes; an online feature store answers one question in milliseconds. Choosing between them is choosing which question the serving path is allowed to ask.
- Two-tower retrieval compares one user vector against millions of item vectors; a cross-encoder compares one pair at a time. That cost difference is why the two are staged rather than substituted.
- Against the sibling projects, this system's distinguishing constraint is skew: recommendations retrain on their own output, so the comparisons that matter are about feedback loops, not raw model quality.
