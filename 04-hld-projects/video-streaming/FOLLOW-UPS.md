# Video Streaming — Follow-Up Questions

Grouped by the level at which a strong answer becomes expected, with the direction a good answer takes. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md).

## Mid level

1. **How does a resumable upload survive a client crash at 80%?**
   - **Expected direction:** The upload session is durable state: `UploadSession(expected_parts, received_parts, status)` lives server-side, each part upload is idempotent, and the client resumes by querying which parts landed. Completion is a separate token-guarded call that assembles parts only when all are present; stale sessions are cleaned up automatically.
   - **Probe:** "What if two clients complete the same session?" (Completion token / idempotency key - the second call returns the already-completed result instead of rebuilding.)

2. **How do you handle viral spikes without origin overload?**
   - **Expected direction:** The CDN hierarchy absorbs it - the top 10% of videos drive ~90% of traffic, so a viral hit is served from edge PoPs, not origin. Add origin shielding and request coalescing so concurrent misses for the same segment collapse into one origin fetch. Playback SLOs (< 2s start, < 1% rebuffer) hold because segments are immutable and cache-friendly.

2. **How do you reduce egress and storage costs at scale?**
   - **Expected direction:** Egress dominates (~5.2 Tbps average, 10.4 Tbps peak): raise edge hit ratio, tune ABR ladders to actual device distribution, and consider per-title encoding so simple content gets fewer/better profiles. Storage (~1.125 PB/day): lifecycle policies on raw uploads after transcoding, and pruning unwatched long-tail variants.
   - **Probe:** "Which lever is bigger?" (Egress - it recurs per view; storage is paid once per upload.)

3. **What is your fallback plan if the heavy ranker times out?**
   - **Expected direction:** Degrade within the budget, not past it. The heavy ranker has an 80ms p95 slice of a 200ms budget; on timeout, serve light-ranker output (or the cached response from a recent refresh) and skip to the reranker for policy checks. Playback itself is never affected - recommendations are a control plane.

## Senior level

1. **How does the design change for live streaming?**
   - **Expected direction:** The upload side becomes a continuous ingest (contribution) path producing short segments with much tighter latency; manifests become sliding windows; DVR windows replace static VOD assets. The ABR/transcode logic and CDN delivery largely carry over, but processing must keep pace with real time and cold storage policies change.

2. **How do you support strict takedown/geo-restriction requirements?**
   - **Expected direction:** Policy enforcement at the manifest layer - the manifest service checks rights per region before returning playable variants - plus CDN cache purge for takedowns. The key point: policy is a strong-consistency check on the read path, not a batch job over storage.

3. **How do you handle recommendation cold start for new users and content?**
   - **Expected direction:** New users: blend trending, locale, and onboarding intent signals until personal features mature. New videos: controlled exposure boosts in candidate generation before their scores stabilize, so exploration slots gather labels without destabilizing overall quality.

4. **How do you handle a transcode job that fails halfway?**
   - **Expected direction:** The processing queue makes transcode jobs retryable and idempotent - a failed job re-runs from the queued message, and partial variants are overwritten or versioned, never half-published. The video stays in a non-ready state (`VideoAsset.state`) so the manifest service never serves an incomplete variant set.

5. **How do you keep ranking fresh under tight latency budgets?**
   - **Expected direction:** Nearline feature updates (streaming aggregates into the feature store) rather than batch-only daily rebuilds; precompute candidates per user/context segment; cache responses briefly for repeated page refreshes. Freshness is bought with the staleness window (< 5 min for fresh events per PROBLEM), not with online compute.

## Staff level

1. **What explore/exploit policy do you apply in reranking?**
   - **Expected direction:** A bounded exploration budget at the reranker - a fixed share of slots reserved for uncertain items, with freshness quotas so new content is sampled fairly. The reranker owns the policy because it is the last stage before the user and the only one that sees the whole slate.

2. **How do you detect and correct recommendation feedback-loop drift?**
   - **Expected direction:** Track short-term signals (clicks, watch time) against long-term retention proxies; watch for self-reinforcing popularity loops where recommended items get all the impressions. Corrections: exploration budgets, calibration monitoring, and treating impression logging as part of the data model so training data includes what was shown, not just what was clicked.
   - **Probe:** "Why can't you just A/B test your way out?" (The loop contaminates the training distribution itself; testing measures it but doesn't fix it.)

3. **What is the first 10x bottleneck, and what breaks second?**
   - **Expected direction:** Egress and transcoding dominate cost, ranking dominates tail latency - at 10x, CDN egress pricing and transcode compute are the first wall; the heavy ranker's 80ms budget is the second (model complexity vs latency). A strong answer prices both and says which SLO it would relax first and why.

## Interviewer probes to prepare
- "A 500 MB upload is 95% done and the uploader's laptop dies - exactly what state survives, and where?"
- "Your heavy ranker's p95 doubles after a model upgrade - what do you ship tonight?"

## Beginner vs Staff

### Beginner
- Answers each question with a new component.
### Staff
- Answers by finding the budget or invariant the question stresses - egress cost, the 200ms ranking split, the exploration share - and showing the dial that already exists.
