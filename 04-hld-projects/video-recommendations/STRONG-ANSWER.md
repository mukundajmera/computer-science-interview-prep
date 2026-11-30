# Video Recommendations — Strong Answer Outline (Time-Boxed)

Say: "I will separate candidate generation, ranking, and feedback logging so recommendations can improve quickly without making playback depend on slow model pipelines."

This outline expands each segment with the specific moves a strong answer makes. All numbers trace to [DESIGN.md](./DESIGN.md).

## 0-6 min: Requirements
- Clarify surface (up-next), objective, and latency SLA.
- Fix the objective in one sentence: "a weighted utility over clicks, watch time, likes, and shares - not CTR alone, because CTR-only breeds clickbait."
- State the targets you are designing to (DESIGN's: p95 < 50ms serving, 99.99% core availability; PROBLEM states a looser <250ms P95 / 99.9% - saying which one you picked is itself a strong signal).
- Lock scope: ranking and control plane only; transcoding, CDN delivery, and ads belong to other systems.

## 6-12 min: Estimation
- Estimate request scale and show why cascade architecture is required.
- Work the traffic: 1B DAU x 20 requests/day = 20B requests/day, ~231K average QPS, ~700K peak (burst factor ~3). Note ~10% of attempts are blocked, so successful QPS is ~208K average.
- Land the forcing number: 1B videos at p95 < 50ms means full-catalog scoring is impossible - the funnel is not a choice.
- Size embeddings: 1B x 512-dim float32 = ~2 TB RAM, so ANN on a clustered vector DB, plus catalog pruning.
- Size feedback: 20B events/day at ~200 bytes = ~4 TB/day, ~1.46 PB/year - a data lake, not a relational store.

## 12-19 min: API + data model
- Define context input, top-k output, and feedback contracts.
- `POST /recommendations/up-next`: user id + session context (current video, device, network, locale) -> top-k hydrated items + `request_id`.
- `POST /recommendations/feedback`: event type, dwell, completion; idempotent for safe retries.
- Draw the consistency boundary: features eventually consistent (~1 min lag); policy (blocks, deletions, age gates) strongly consistent and enforced at gateway + reranker.
- Name the stores and why: Feature Store (Feast/Hopsworks on Redis), Vector DB (Milvus/Pinecone hosting HNSW/ScaNN), Metadata KV (DynamoDB/Cassandra) for hydration, Kafka + data lake for feedback.

## 19-34 min: Architecture
- Explain candidate generation, light ranker, heavy ranker, and serving path.
- Walk the funnel with budgets: 1B -> 1,000 (Two-Tower + ANN, ~10ms, recall), -> 100 (GBDT light ranker, ~10ms, AUC), -> 20 (GPU MMoE heavy ranker, ~20ms, NDCG), policy rerank (<5ms, max 2 per creator), then hydration.
- Mention the parallel generators (collaborative filtering, popularity, subscriptions) feeding the 1,000-candidate pool.
- Walk the feedback loop: events -> Kafka -> Flink session aggregates -> real-time Feature Store -> the very next request sees them.
- Failure-aware serving: feature-store timeout -> light-ranker-only on stale embeddings; vector DB outage -> cached popularity + CF; reranker timeout -> raw top-20 deduped.

## 34-42 min: Deep dives
- Value model, cold start, exploration budget, and evaluation horizon.
- Two-Tower training (contrastive loss), item tower precomputed offline so only the user tower runs per request.
- Exploration: 5-10% of slots via Thompson Sampling / LinUCB; new items get high uncertainty bounds that shrink as feedback lands.
- Feedback-loop bias: interactions are both signal and intervention; exploration slices double as unbiased evaluation data.
- Guardrails: drift detection (calibration, distribution shift), canary by `model_version` with rollback.

## 42-45 min: Wrap-up
- Reaffirm long-term objective and key operational safeguards.
- Restate: funnel because catalog x latency; multi-objective score because CTR lies; exploration budget as the deliberate long-term bet.
- One evolution step: at 10x, feature-store read capacity becomes the bottleneck - multi-tier feature caching and sharded clusters.

## Beginner vs Staff

### Beginner
- Spends the architecture segment describing one big model.
### Staff
- Spends it on per-stage budgets and the feedback loop, because that is where the design lives or dies.
