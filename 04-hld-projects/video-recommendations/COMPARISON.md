# Video Recommendations — Comparison Notes

Alternatives for the major decisions in [DESIGN.md](./DESIGN.md), plus adjacent-system contrasts. Chosen options reproduce the DESIGN's trade-off table.

| System | Similarity | Key difference |
|---|---|---|
| [News Feed](../news-feed/) | ranking under heavy read traffic | session-aware recommendation candidates vs follow-graph timeline |
| [Video Streaming](../video-streaming/) | same product surface | ranking/control plane vs media ingestion/delivery data plane |
| [Realtime Metrics Platform](../realtime-metrics-platform/) | high-volume feedback analytics | recommendation objective optimization vs generic metrics processing |

The sharpest contrast is with Video Streaming: same product, different plane. This system decides WHAT plays next; the streaming system moves the bytes. Keeping ranking independent of the delivery pipeline is an explicit scope guardrail.

## Pipeline Architecture

| Option | Latency at 1B items | Quality ceiling | Verdict |
|:-------|:--------------------|:----------------|:--------|
| Single massive DL model scores everything | Violates p95 < 50ms by orders of magnitude | Highest in theory | Rejected |
| Multi-stage cascade (chosen) | ~45ms across stages (10+10+20+<5) | Each stage optimizes its own metric (recall, AUC, NDCG) | Chosen; revisit only if compute makes full scoring cheap |

## Candidate Retrieval

| Option | Search cost on 1B items | Recall | Verdict |
|:-------|:------------------------|:-------|:--------|
| Exact k-NN | O(N) - infeasible online | 100% | Rejected |
| ANN via Two-Tower embeddings (chosen) | Sub-millisecond | 95%+ | Chosen: algorithm (HNSW/ScaNN) vs product (Milvus/Pinecone) kept distinct |
| Matrix factorization only | Cheap | Misses complex relationships | Rejected as primary; kept as a parallel generator for diversity |

## Ranking Objective

| Option | Long-term behavior | Measurement | Verdict |
|:-------|:-------------------|:------------|:--------|
| CTR only | Clickbait proliferation, retention decay | Easy, fast | Rejected |
| MMoE multi-objective utility (chosen) | Balances watch time, likes, shares with clicks | Harder; delayed metrics | Chosen: `Score = w1*p(Click) + w2*E[watch] + w3*p(Like) + w4*p(Share)` |

## Feature Freshness

| Option | Adapts to in-session intent | Cost/complexity | Verdict |
|:-------|:---------------------------|:----------------|:--------|
| Batch updates only (Airflow + Spark) | No - misses session shifts | Low | Rejected |
| Kafka + Flink + online Feature Store (chosen) | Yes - next request sees new features (~1 min lag target) | Real-time infra cost | Chosen; revisit if infra cost exceeds engagement gains |

## Exploration Strategy

| Option | New-item discovery | Filter-bubble risk | Verdict |
|:-------|:-------------------|:-------------------|:--------|
| Pure exploitation | None | Lock-in to proven items | Rejected |
| Epsilon-greedy | Random, wastes slots | Low | Fallback |
| Bounded bandits, 5-10% of slots (chosen) | Uncertainty-guided | Controlled | Chosen per Deep Dive B |

## Reuse guidance

- Reuse caching, stream ingestion, and observability patterns.
- Keep recommendation ranking independent from delivery pipeline.
- Share experiment and feature-store infrastructure across ranking systems.

## Beginner vs Staff

### Beginner
- Compares model architectures by accuracy.
### Staff
- Compares by the constraint each option relaxes: latency, freshness, exploration, or cost - and prices what each relaxation costs the product.
