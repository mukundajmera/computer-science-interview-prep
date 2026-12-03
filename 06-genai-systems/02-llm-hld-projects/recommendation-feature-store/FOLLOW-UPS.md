# Follow-ups

- How would you handle a sudden viral trend affecting item popularity?
- Describe the process for continuous evaluation and retraining of the ranking models.
- How do you monitor and detect feature drift in the online feature store?


## Scaling the Vector Database
Interviewer Follow-up: "Our catalog just grew from 100M to 1 Billion items. How does the architecture change?"
Strong Answer: At 1 Billion items, holding the entire uncompressed HNSW index in RAM is prohibitively expensive. We must introduce Product Quantization (PQ) to compress the vectors (e.g., from 1536 dimensions down to 64 bytes). We must also shard the Vector DB across multiple clusters, routing search queries in parallel and merging the top-K results (scatter-gather).

## Handling Extremely Skewed Data (The 'Justin Bieber' Problem)
Interviewer Follow-up: "Some items are wildly popular and are clicked by everyone. How do you prevent them from dominating the recommendations?"
Strong Answer: Popularity bias ruins personalization. During training, we must use Negative Sampling to penalize over-recommended items, or implement log-scaling on the interaction counts. During serving, we can apply a post-processing penalty to items that exceed a certain global impression threshold, ensuring niche content still surfaces.



## Extended Technical Analysis

These follow-ups probe whether the design survives contact with changing data:

- A viral trend is a feature-freshness problem first: real-time features must reflect the surge within one streaming window, or the ranker keeps serving yesterday's popularity.
- Continuous evaluation needs a held-out metric that is immune to the system's own feedback loop, which is why offline wins from retraining must be confirmed by online A/B before full rollout.
- Feature drift detection compares the live feature distributions against the training distributions; drift in a high-weight feature is a page-worthy event, not a dashboard footnote.

### Additional follow-ups

Two more probes interviewers reach for after the core design is on the table.

- **"How do you keep online features consistent with what training saw?"** Strong answer: the online store serves the same feature definitions the offline pipeline materializes, and point-in-time joins guarantee that training rows reflect only what was knowable at event time; the trade-off to name is the added storage and pipeline complexity of time-travel snapshots.
- **"What happens when the LLM reranker times out?"** Strong answer: reranking is an optional final stage, so the fallback is to serve the ranker's original ordering directly; the trade-off is losing explainability and personalized ordering for that request while still staying inside its latency budget.
