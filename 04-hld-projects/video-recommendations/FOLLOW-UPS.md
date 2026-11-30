# Video Recommendations — Follow-Up Questions

Grouped by the level at which a strong answer becomes expected, with the direction a good answer takes. Anchored to [DESIGN.md](./DESIGN.md).

## Mid level

1. **How do we personalize for anonymous users?**
   - **Expected direction:** Session-context ranking and popularity priors until identity signals mature. The session aggregates from the Flink pipeline ("watched 3 gaming videos in 15 minutes") work without any account history; fall back to regional/category popularity lists when even session context is thin.

2. **How do we mitigate clickbait and low-retention content?**
   - **Expected direction:** Quality-adjusted objective and post-click retention penalties. The MMoE score already weights watch time, likes, and shares alongside clicks; add explicit down-weighting for high-click/low-completion patterns detected in the feedback stream.
   - **Probe:** "Why not just drop CTR from the objective?" (Clicks remain a useful relevance signal; the fix is balancing and penalizing, not discarding the cheapest engagement proxy you have.)

3. **What happens when the Feature Store is slow?**
   - **Expected direction:** Bounded degradation, not failure. Skip the MMoE heavy ranker, serve the light ranker on slightly stale cached embeddings (staleness up to ~15 minutes tolerated), keep the p95 SLA by spending freshness instead of availability.
   - **Probe:** "Why not just retry?" (Retries spend the latency budget the SLA needs; stale features are nearly free and nearly as good.)

4. **How do we handle a brand-new video with no interaction history?**
   - **Expected direction:** Cold start via exploration. New items enter the candidate pool with an artificially high uncertainty bound, so Thompson Sampling gives them a real chance to beat proven items for one of the 5-10% exploration slots; their content embeddings (visual/audio/text) give the Item Tower a reasonable prior before any interaction exists.

5. **What breaks if the feedback pipeline lags?**
   - **Expected direction:** Real-time features exceed the ~1-minute freshness target, so in-session adaptation slows (the user binging a new topic is not noticed immediately). Batch-trained models and offline data stay correct: Kafka retains the events and Flink replays from the saved offset with exactly-once aggregation semantics, so the training dataset is unaffected.

## Senior level

1. **How do we support creator fairness?**
   - **Expected direction:** Controlled diversification constraints and fairness metrics in the policy reranker (e.g., max 2 videos per creator per response), plus tracking of creator-level exposure distribution so small creators are not permanently starved by the exploitation path.

2. **How do we detect recommender drift?**
   - **Expected direction:** Track calibration (predicted vs observed click/watch rates), feature and score distribution shifts, and long-horizon KPI deltas. Name the trap: feedback-loop bias - interactions are both signal and intervention, so a drifted model generates the data that seems to validate it.

3. **How do we run safe model experiments?**
   - **Expected direction:** Offline gates first (replay logged requests against the candidate model), then online A/B canaries per cohort served by `model_version`, with rollback thresholds and the ability to replay offline to measure impact after rollback.

4. **How do we support policy-aware ranking?**
   - **Expected direction:** Inject safety/policy filters early (unsafe, age-restricted, deleted content removed before or during candidate generation), and monitor suppression effects so policy filtering does not silently destroy recall for legitimate content.

## Staff level

1. **What changes at 10x scale?**
   - **Expected direction:** Feature-store read capacity becomes the bottleneck - multi-tier feature caching, sharded Redis clusters behind the store, and a more distributed vector DB topology. Says what does NOT change: the funnel shape and the per-stage budget logic.

2. **What fails first under a regional outage?**
   - **Expected direction:** Cross-region replication of real-time features falls behind; route traffic to surviving regions and serve slightly stale recommendations while replaying the failed region's feedback from cross-region Kafka mirrors.

3. **How do you cut cloud cost by 30%?**
   - **Expected direction:** Prune the catalog before candidate generation (archive dead videos to cold storage), cache heavy-ranker outputs for generic/anonymous profiles, and shift Flink to 5-second mini-batches. Each saving is tied to its freshness or coverage cost.

4. **How does the design change for short-form video (TikTok/Reels class)?**
   - **Expected direction:** Interactions become binary and dwell times shrink to seconds, so the real-time pipeline and in-session features matter even more; the recommendation window is one video, so per-request latency bounds tighten further. The funnel survives; the freshness budget does not.

5. **When would strict consistency ever matter here?**
   - **Expected direction:** Not for recommendations - enforcing it would cost availability and latency for no user-visible gain. It matters if downstream money depends on the event stream (e.g., creator payouts): then the feedback path needs exactly-once processing and idempotent sinks. Policy enforcement (blocks, deletions, age gates) is already strong-consistency by design.

## Interviewer probes to prepare
- "A viral event triples traffic in an hour - which stage saturates first, and what degrades?"
- "Your exploration slots surface a harmful video that gets traction - walk the containment path."

## Beginner vs Staff

### Beginner
- Answers by naming a model or a tool for each question.
### Staff
- Answers by locating which assumption the question stresses - freshness, fairness, cost, feedback bias - and showing which existing dial absorbs it and at what price.
