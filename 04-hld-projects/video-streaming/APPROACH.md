# Video Streaming — Interview Approach

The architecture this plan builds toward is in [DESIGN.md](./DESIGN.md): resumable multipart upload -> async transcode pipeline -> object storage -> CDN-first playback, plus a scoped recommendation control plane (`candidate -> light ranker -> heavy ranker -> reranker`).

## 1. Lock Scope

- Confirm VOD scope and resumable upload requirement.
- Separate metadata, blob, and playback responsibilities.
- Draw the plane boundary early: upload/transcode is the data plane, playback is availability-first delivery, recommendations are a control plane that must never slow playback.

## 2. Estimate Scale

- Upload ingestion throughput and blob growth.
- Playback concurrency and egress profile.
- Work the DESIGN's numbers: ~1M uploads/day (~11.6/s average, bursty), ~100M watches/day (~1.1K watch starts/s).
- Storage is the forcing estimate: 1M uploads x 500 MB raw = 500 TB/day, and 5 ABR profiles at ~1.25x expansion push total to ~1.125 PB/day (~182.5 PB/year raw alone). Storage layout and lifecycle policy are design decisions, not afterthoughts.
- Egress: 100M views x 15 min x 5 Mbps = 450 Petabits/day, ~5.2 Tbps average, ~10.4 Tbps peak. This is why CDN-first delivery is mandatory: the top 10% of videos drive ~90% of traffic, so edge caching absorbs the bulk.

## 3. Define APIs and Entities

- Upload session lifecycle APIs.
- Entities: `UploadSession`, `VideoAsset`, `Manifest`, `ProcessingJob`.
- Contracts from PROBLEM: `POST /uploads/sessions`, `PUT .../parts/{n}`, `POST .../complete`, `GET /videos/{id}/manifest`, `GET /recommendations?userId=...&contextVideoId=...`.
- Add recommendation entities: `UserEmbedding`, `CandidateSet`, `RankedRecommendation` with `policy_version` for auditability.

## 4. Draw Architecture

- Upload path to object storage and processing queue.
- Playback path through CDN and manifest service.
- Upload: session service -> object storage (multipart) -> processing queue -> transcode pipeline -> variants + manifest.
- Playback: client fetches metadata + manifest; segment reads hit CDN first, origin on miss; playback metrics stream to observability (rebuffer ratio < 1%, start latency < 2s are the watched SLOs).
- Recommendation: candidate generation -> light ranker -> heavy ranker -> reranker/policy -> brief response cache for repeated refreshes.

## 5. Deep Dives

1. Resumable multipart upload safety.
2. Processing pipeline orchestration.
3. CDN strategy and cache behavior.
4. **Resumable upload safety:** idempotent part uploads, completion tokens, interrupted-session recovery, stale-session cleanup. The state machine (`expected_parts` vs `received_parts`) is the answer's backbone.
5. **Multi-stage ranking with an explicit p95 budget:** candidate generation <= 50ms, light ranker <= 30ms, heavy ranker <= 80ms, reranker <= 20ms, ~20ms network headroom = <= 200ms total. Candidates exist for recall, light for latency control, heavy for precision, reranker for policy and explore/exploit.
6. **Cold start and feedback loops:** new users get trending + locale + onboarding-intent blends; new videos get controlled exposure boosts; exploration budgets and freshness quotas guard against popularity lock-in.

### Interview flow (45 minutes)

| Phase | Time | Focus |
|---|---|---|
| Scope + requirements | 6 min | VOD boundary, resumable upload, playback SLOs, rec scope |
| Estimation | 7 min | storage growth, egress bandwidth, cache ratio |
| APIs + entities | 8 min | upload lifecycle, manifest, recommendation contract |
| Architecture | 12 min | ingest/process/delivery planes + ranking funnel |
| Deep dives | 9 min | multipart safety, stage budgets, cold start |
| Wrap-up | 3 min | plane separation and cost drivers |

## 6. Wrap-Up

- Re-state availability-first playback and durability of upload state.
- Close on the separation: egress and transcoding dominate cost, ranking dominates tail latency - and neither may tax the other's budget.

## Beginner vs Staff

### Beginner
- Draws one pipeline from upload to play button.
### Staff
- Draws three planes (ingest, delivery, recommendation) with separate SLOs, and prices storage and egress before naming any technology.
