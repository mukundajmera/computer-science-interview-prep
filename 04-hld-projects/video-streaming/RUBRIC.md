# Video Streaming — Interview Scoring Rubric

Score each dimension 0 (missing), 1 (partial), 2 (strong), then apply the weights to the bands below. Calibrated to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md).

## Weighted Rubric

| Dimension | Weight | Strong Signal |
|---|---|---|
| Requirements handling | 10% | playback + rec scope correctly separated |
| Estimation quality | 10% | egress + ranking latency/cost considered |
| API + contracts | 12% | upload lifecycle + rec endpoint clarity |
| Data modeling | 13% | media and recommendation entities modeled |
| Architecture quality | 20% | ingest/process/delivery + rec pipeline decomposition |
| Deep dives | 20% | multipart safety + multi-stage ranking + cold start/feedback controls |
| Trade-offs/communication | 15% | latency-quality-cost rationale is explicit |

## What Weak vs Strong Looks Like

1. **Requirements handling (10%)**
   - Weak: one blended "video platform" blob.
   - Strong: three planes with separate SLOs - upload durability, playback availability (99.99%, < 2s start, < 1% rebuffer), recommendation latency (200ms p95).

2. **Estimation quality (10%)**
   - Weak: QPS arithmetic only.
   - Strong: derives the forcing numbers - 500 TB/day raw ingest, ~1.125 PB/day with ABR expansion, ~5.2 Tbps average egress, top-10%-videos = 90% traffic - and ties each to a design decision (lifecycle policy, CDN-first, edge cache sizing).

3. **API + contracts (12%)**
   - Weak: "upload video, get video."
   - Strong: the full upload lifecycle (session create, idempotent part PUT, token-guarded complete), manifest fetch, and the recommendation endpoint with context and limit.

4. **Data modeling (13%)**
   - Weak: a videos table.
   - Strong: `UploadSession`, `VideoAsset` with publication-gating state, `Manifest`, plus recommendation entities (`UserEmbedding`, `CandidateSet`, `RankedRecommendation` with `policy_version`).

5. **Architecture quality (20%)**
   - Weak: upload -> server -> play.
   - Strong: object storage + processing queue + transcode pipeline for ingest; CDN-first playback with origin-on-miss; the four-stage ranking funnel with a brief response cache.

6. **Deep dives (20%)**
   - Weak: names the topics.
   - Strong: walks multipart crash recovery concretely, decomposes the 200ms budget per stage (50/30/80/20 + headroom), and gives cold-start and feedback-loop mechanisms rather than labels.

7. **Trade-offs/communication (15%)**
   - Weak: technology recital.
   - Strong: states the DESIGN's trade-offs as choices - async processing over inline, CDN over origin-direct, multi-stage over single-model, nearline over batch-only freshness - each with its revisit trigger.

## Score Bands

- **5/5:** clear media/data plane split, explicit stage latency budgets, practical cold-start handling, and robust loop safeguards.
- **3/5:** good playback design but recommendation path is shallow or lacks budgeted stages.
- **1/5:** monolithic design with no staged ranking, no cold-start strategy, or no upload resilience.

## Common Red Flags

- Upload treated as a single request with no resumability.
- Playback served from origin with no CDN story at 10 Tbps-class egress.
- A single ranking model with no latency decomposition.
- No answer for feedback-loop lock-in beyond "we'd monitor it."

## Beginner vs Staff

### Beginner
- Scores on playback architecture, loses estimation and ranking depth.
### Staff
- Scores throughout and volunteers the cost drivers (egress, transcode) and the degradation paths without prompting.
