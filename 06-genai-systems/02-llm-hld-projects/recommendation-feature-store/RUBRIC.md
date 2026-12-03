# Grading Rubric

| Criteria | Points | Description |
|---|---|---|
| Feature Store Design | 25 | Clear separation of online/offline stores, point-in-time joins explained. |
| Retrieval & Ranking | 25 | Two-tower model, ranking logic, LLM reranking integration. |
| Skew & Freshness | 20 | Explicit handling of training-serving skew and embedding refresh. |
| Cold Start | 15 | Strategies for new users and items. |
| Latency Budget | 15 | Realistic breakdown of latency across pipeline stages. |


## Grading Area 1: The Funnel Architecture
A failing candidate will try to apply a heavy neural network to the entire database of items. A passing candidate will understand that recommendation systems are multi-stage funnels. They must explicitly divide the design into Retrieval (Candidate Generation) and Ranking (Scoring). Strong candidates will also add a Filtering step (for deleted/banned items) and a Reranking step (for diversity or LLM explanations).

## Grading Area 2: Feature Engineering and Skew
A passing candidate explains the feature contract: the same feature definitions feed offline training and online serving, point-in-time joins prevent leakage, and embedding refreshes keep item vectors current as metadata changes. A failing candidate treats features as a training-only concern and discovers training-serving skew in production. Strong candidates quantify freshness: which features must update within a streaming window (trending signals) and which tolerate daily batch refreshes (stable item attributes).


## Extended Technical Analysis

How to use the rubric's top and bottom bands:

- A 5/5 answer treats the feature store as the solution to training-serving skew, not as infrastructure detail, and walks one request through the funnel with a latency figure per stage.
- A 3/5 answer names the right components - two-tower retrieval, a deep ranker, an online store - but cannot say what breaks when any one of them is removed.
- A 1/5 answer applies one model to the whole catalog or hand-waves cold start; both miss the constraint that defines the problem.
- The funnel's stages are a budget, not a menu: retrieval buys recall cheaply, ranking spends the most model capacity per item, and reranking is reserved for the small handful of items a user will actually see.
- Skew is diagnosed, not assumed: a candidate should name one concrete check (compare online and offline feature distributions, or replay logged serving features against training rows) rather than gesturing at monitoring in general terms alone.
