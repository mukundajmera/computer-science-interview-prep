# Video Streaming — Strong Interview Answer (45 Minutes)

Say: "I will keep upload/transcoding, CDN delivery, playback manifests, and analytics as separate paths so viewer playback stays reliable even when processing jobs lag."

This outline expands each segment with the specific moves a strong answer makes. All numbers trace to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md).

## Suggested Flow

1. **Requirements (0-6 min):** VOD upload + playback, then scoped recommendation extension.
   - Split the planes immediately: ingest (durability-first), playback (availability-first: 99.99%, < 2s start, < 1% rebuffer), recommendation (latency-bounded: 200ms p95).
   - Lock scope: no ads stack, no payouts, no training-infrastructure internals.

2. **Estimates (6-11 min):** upload, watch, egress, and recommendation QPS envelopes.
   - Uploads: 1M/day, ~11.6/s average, bursty. Watches: 100M/day, ~1.1K starts/s; recommendation calls exceed watch starts (home refresh + watch-next).
   - Storage: 500 MB average raw x 1M = 500 TB/day; 5 ABR profiles at 1.25x expansion = ~1.125 PB/day total. This forces lifecycle policy.
   - Egress: 100M views x 15 min x 5 Mbps = 450 Petabits/day = ~5.2 Tbps average, 10.4 Tbps peak. This forces CDN-first delivery; top 10% of videos = 90% of traffic shapes the edge cache.

3. **API/Data (11-19 min):** upload lifecycle + manifest + recommendation endpoint and entities.
   - `POST /uploads/sessions`, idempotent `PUT .../parts/{n}`, token-guarded `POST .../complete`, `GET /videos/{id}/manifest`, `GET /recommendations?...&limit=k`.
   - Entities: `UploadSession(expected_parts, received_parts, status)`, `VideoAsset(state gates publication)`, `Manifest`, plus `UserEmbedding`, `CandidateSet`, `RankedRecommendation(policy_version)`.

4. **Architecture (19-32 min):** ingest/process/delivery plus `candidate -> light -> heavy -> reranker` path.
   - Ingest: session service -> object storage -> processing queue -> transcode pipeline -> variants + manifest (async is the DESIGN's first trade-off: isolates ingest from heavy compute).
   - Delivery: manifest fetch, CDN-first segment reads, origin on miss; playback metrics to observability.
   - Recommendation: candidate generation for recall, light ranker for latency, heavy ranker for precision, reranker for policy/diversity/freshness; brief response cache for refreshes.

5. **Deep dives (32-41 min):** multipart reliability, stage latency budgets, cold start, and feedback-loop mitigation.
   - Multipart: resume from `received_parts`, idempotent parts, completion token, stale-session cleanup.
   - Budget split: 50ms candidates + 30ms light + 80ms heavy + 20ms rerank + 20ms headroom = 200ms p95; name the fallback if heavy times out (light-ranker output or cached response).
   - Cold start: trending/locale/onboarding blends for users; exposure boosts and exploration slots for new videos.
   - Feedback loops: exploration budgets + freshness quotas + retention proxies against popularity lock-in.

6. **Wrap (41-45 min):** trade-offs and first 10x bottleneck.
   - Egress and transcoding dominate cost; ranking dominates tail latency; neither taxes the other's budget.
   - First 10x wall: egress pricing and transcode compute; second: the heavy ranker's 80ms slice.

## Numbers to Have on Call

- 1M uploads/day, 500 TB/day raw, ~1.125 PB/day with ABR expansion.
- 100M watches/day, ~5.2 Tbps average egress, 10.4 Tbps peak.
- Ranking p95 budget: 50 + 30 + 80 + 20 + 20 headroom = 200ms.
- Playback SLOs: 99.99% availability, < 2s start, < 1% rebuffer.

Saying these from memory - and saying which one forced which decision - is what separates a narrated design from a derived one.

## Strong Closing

- Media path is availability-first and cost-aware.
- Recommendation path is quality-aware but latency-bounded (explicit p95 split by stage).
- Evolution path: better features and policies without collapsing read-path SLOs.

## Beginner vs Staff

### Beginner
- Tells the story as one pipeline and runs out of time in transcoding.
### Staff
- Tells it as three planes, spends estimation on the numbers that force decisions, and keeps 13 minutes for the deep dives where the answer is won.
