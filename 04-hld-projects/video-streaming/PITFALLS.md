# Video Streaming — Common Interview Pitfalls

Each pitfall lists the signal that exposes it and the fix. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md).

1. Ignoring resumable upload state and idempotent completion.
2. Treating playback as direct file download (no manifest/segment model).
3. No async transcode pipeline between upload and ready state.
4. Omitting CDN strategy and origin protection controls.
5. Recommendation design as single-stage heavy model only.
6. No cold-start handling for new users/videos.
7. Missing feedback-loop safeguards (popularity lock-in).
8. No explicit latency budget split across recommendation stages.
9. No graceful degradation path when heavy ranker is slow/unavailable.

### 1. Ignoring resumable upload state and idempotent completion
- **Signal:** A dropped connection at 95% of a 500 MB upload means starting over; double-submitting completion corrupts the asset.
- **Fix:** Durable `UploadSession` with `expected_parts`/`received_parts`, idempotent part PUTs, a completion token, and stale-session cleanup.

### 2. Treating playback as direct file download
- **Signal:** Clients fetch "the video file"; no manifest, no segments, no bitrate adaptation.
- **Fix:** Manifest + segmented playback: client gets the manifest, then pulls segments for the variant matching its bandwidth - the mechanism behind < 2s start and < 1% rebuffer.

### 3. No async transcode pipeline between upload and ready state
- **Signal:** Upload completes and the video is instantly "ready," with transcoding implied or inline.
- **Fix:** A processing queue decouples ingest from heavy compute (the DESIGN's first trade-off row); `VideoAsset.state` gates publication until all 5 ABR variants exist.

### 4. Omitting CDN strategy and origin protection controls
- **Signal:** Origin serves everything; no answer for the ~520 Gbps average / 1.04 Tbps peak egress.
- **Fix:** CDN-first reads with origin only on miss, edge caching tuned to the top-10%-videos / 90%-traffic ratio, request coalescing and shielding for viral spikes.

### 5. Recommendation design as single-stage heavy model only
- **Signal:** One model scores all candidates; no decomposition.
- **Fix:** The four-stage funnel - candidate generation (recall), light ranker (latency control), heavy ranker (precision), reranker (policy/exploration) - because no single model fits the 200ms budget at this scale.

### 6. No cold-start handling for new users/videos
- **Signal:** The design assumes mature profiles and proven content.
- **Fix:** Trending + locale + onboarding blends for new users; controlled exposure boosts and exploration slots for new videos until scores stabilize.

### 7. Missing feedback-loop safeguards
- **Signal:** Popular items get all impressions, so they get all the clicks, so they stay popular - and no one notices.
- **Fix:** Exploration budgets, freshness quotas, and long-term retention proxies next to short-term clicks; log impressions, not just clicks, so training data shows what was shown.

### 8. No explicit latency budget split across recommendation stages
- **Signal:** "< 200ms p95" is stated but never decomposed.
- **Fix:** The PROBLEM's split - candidate <= 50ms, light <= 30ms, heavy <= 80ms, reranker <= 20ms, ~20ms headroom - so every stage knows what it can spend.

### 9. No graceful degradation path when the heavy ranker is slow
- **Signal:** A slow model means a slow or failed response.
- **Fix:** Bounded degradation: skip to light-ranker output or the brief response cache, keep policy checks, keep the 200ms envelope. Playback is never touched - the planes are separate.

## How to avoid them
- Separate the three planes (ingest, delivery, recommendation) and give each its own SLOs.
- Price storage (~1.125 PB/day) and egress (~520 Gbps average) before picking technologies.
- Decompose every latency target into stage budgets, and every budget into a degradation path.

## Beginner vs Staff

### Beginner
- Falls into pitfalls 2, 3, and 5 - the missing middle of the pipeline.
### Staff
- Raises resumability, the ABR/egress economics, and the ranking budget split unprompted, then spends the saved time on drift and degradation.
