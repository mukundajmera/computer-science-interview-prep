# Design Approach for Video Recommendations

The architecture this plan builds toward is in [DESIGN.md](./DESIGN.md): a multi-stage recommendation funnel (Candidate Generation -> Light Ranking -> Heavy Ranking -> Policy Reranking -> Hydration) over a 1B-video catalog, fed by a Kafka -> Flink -> Feature Store feedback loop.

## Interview flow (45 minutes)

| Phase | Time | Focus |
|---|---|---|
| Clarify problem | 6 min | recommendation surface, objective, latency budget |
| Estimation | 6 min | DAU, catalog, candidate-set, request throughput |
| API + state model | 7 min | request context, response schema, feedback contract |
| Architecture | 14 min | multi-stage retrieval/ranking and serving path |
| Deep dives | 9 min | value model, feedback loops, cold start, exploration |
| Wrap-up | 3 min | trade-offs and quality guardrails |

## Suggested execution order

1. Lock business objective and operating metrics.
2. Define multi-stage architecture boundaries.
3. Specify candidate generators and ranking layers.
4. Add evaluation and feedback loop.
5. Close with exploration/cold-start safeguards.

## Framing: The Catalog Forces the Funnel

Open with the arithmetic that dictates the whole shape: 1B DAU x 20 requests/day is ~231K average QPS (700K peak) over a 1B-video catalog with a p95 < 50ms latency budget (DESIGN's targets; PROBLEM states a looser <250ms P95 - state which you design to). Scoring a billion items per request is impossible, so the answer must be a funnel where each stage trades a little recall for a lot of speed. Everything else - Two-Tower retrieval, GBDT light ranking, MMoE heavy ranking, policy reranking - is that sentence expanded.

Set the objective explicitly too: not clicks, but a weighted utility over `p(Click)`, expected watch time, `p(Like)`, and `p(Share)`, because a CTR-only objective breeds clickbait.

## Estimation: What Each Number Forces

- **231K avg / 700K peak QPS + <50ms p95:** caching of heavy-ranker results for common contexts is mandatory, not optional.
- **1B videos x 512-dim float32 = ~2 TB of embedding RAM:** forces a clustered vector DB and ANN (HNSW/ScaNN) instead of exact k-NN; also forces pruning low-value catalog items to stay in budget.
- **20B interaction events/day (~4 TB/day, ~1.46 PB/year):** forces a data lake (S3/GCS + Iceberg) for offline training and a Kafka buffer in front of stream processing.
- **Peak outbound bandwidth ~3.15 GB/s:** sized from successful responses (630K QPS x 5 KB), so blocked attempts are cheap.

## API + State Model: Two Contracts

1. **Serving:** `POST /recommendations/up-next` with session context (current video, device, network, locale) returning top-k hydrated items with a `request_id` for feedback joins.
2. **Feedback:** `POST /recommendations/feedback` carrying event type, dwell time, completion percentage - idempotent so client retries are safe.

State the consistency boundary out loud: features and models are eventually consistent (up to ~1 minute lag), but policy - blocked users, deleted videos, age restrictions - is a strong-consistency boundary enforced at the gateway and policy reranker.

## Architecture: Budgets Per Stage

| Stage | In -> Out | Budget | Model / Metric |
|---|---|---|---|
| Candidate generation | 1B -> 1,000 | ~10ms | Two-Tower embeddings + ANN (plus parallel CF, popularity, subscription generators); recall |
| Light ranking | 1,000 -> 100 | ~10ms | GBDT / logistic regression on cached features; AUC |
| Heavy ranking | 100 -> 20 | ~20ms | GPU-hosted MMoE, multi-objective utility; NDCG |
| Policy reranking | 20 reordered | <5ms | Diversity (max 2 per creator), freshness, dedup, fairness |

Then hydration from the metadata KV store for the final payload. Walk the feedback loop separately: client events -> Kafka -> Flink session aggregates ("watched 3 gaming videos in 15 minutes") -> real-time Feature Store -> visible to the very next request.

## Deep Dives to Prepare

- **Two-Tower + ANN:** item tower precomputed offline, only the user tower runs at request time; ANN trades a little recall (95%+) for sub-millisecond search over 1B items.
- **Exploration:** Multi-Armed Bandits (LinUCB / Thompson Sampling) with 5-10% of slots reserved; new items get high uncertainty bounds that shrink as feedback arrives.
- **Failure modes:** feature-store timeout -> light-ranker-only path on stale cached embeddings; bandit timeout -> chronological new-content feed (bounded 100 items); reranker timeout -> raw top-20 with naive dedup; vector DB outage -> cached popularity lists + collaborative filtering.

## Wrap-Up

Restate the funnel rationale (catalog x latency), the multi-objective score, and the exploration budget as the deliberate long-term bet.

## Beginner vs Staff

### Beginner
- Proposes "a neural network that scores videos."
### Staff
- Proposes the funnel with per-stage latency budgets, names the objective explicitly, and treats feedback-loop bias and exploration as first-class design inputs.
