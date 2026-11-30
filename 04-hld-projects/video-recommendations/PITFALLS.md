# Video Recommendations — Common Interview Pitfalls

Each pitfall lists the signal that exposes it and the fix. Anchored to [DESIGN.md](./DESIGN.md).

## 1. Treating recommendation as full-catalog online scoring
This is computationally infeasible at platform scale.
- **Signal:** The design scores every video per request, or waves at "the model" without a retrieval stage.
- **Fix:** Multi-stage funnel with per-stage budgets: 1B -> 1,000 (ANN, ~10ms), -> 100 (GBDT, ~10ms), -> 20 (MMoE, ~20ms), policy rerank (<5ms).

## 2. Optimizing CTR only
Leads to clickbait and poor long-term user satisfaction.
- **Signal:** The objective is one number (clicks); no one mentions watch time, value signals, or retention.
- **Fix:** Multi-objective utility (`p(Click)`, expected watch time, `p(Like)`, `p(Share)` via MMoE) plus post-click quality penalties.

## 3. Ignoring exploration
No exploration causes model lock-in and stale recommendations.
- **Signal:** New videos can never surface; the system only exploits historical winners.
- **Fix:** Bounded exploration - 5-10% of slots reserved, bandit algorithms (Thompson Sampling / LinUCB) with uncertainty bounds that shrink as feedback arrives.

## 4. Missing feedback-loop bias discussion
User interactions are both signal and intervention, creating evaluation bias.
- **Signal:** Offline metrics look great while the product narrows; the candidate never questions where training data comes from.
- **Fix:** Name the bias explicitly; use exploration data as an unbiased evaluation slice and track calibration over time.

## 5. No cold-start strategy
New users/videos need explicit fallback pathways.
- **Signal:** The design assumes rich user history and popular items everywhere.
- **Fix:** Session-context features and popularity priors for new users; content embeddings + exploration slots for new videos; chronological new-content feed as the bounded fallback.

## 6. Mixing streaming-delivery concerns into recommendation design
Scope drift hides ranking-system trade-offs.
- **Signal:** The answer spends time on transcoding, CDN delivery, or playback protocols.
- **Fix:** State the scope guardrail: this system decides what plays next; delivery is another system's problem.

## 7. No per-stage latency budget
- **Signal:** "<50ms p95" is stated once and never decomposed.
- **Fix:** Assign each funnel stage its budget and show the sum fits; identify caching (heavy-ranker results for common contexts) as mandatory at 700K peak QPS.

## 8. Forgetting the policy boundary
- **Signal:** Safety, age restrictions, and deletions ride the same eventual-consistency path as features.
- **Fix:** Policy is strong-consistency: filters at the gateway and policy reranker remove blocked/deleted/restricted items immediately, overriding model output.

## 9. No degraded-mode story
- **Signal:** A Feature Store or Vector DB outage is a hard failure in the design.
- **Fix:** Named fallbacks per Deep Dive E: light-ranker-only on stale cache, chronological new-content feed, raw top-20 with naive dedup, cached popularity lists + collaborative filtering.

## 10. Treating ANN and the vector DB as the same thing
- **Signal:** "We use Milvus for embeddings" with no algorithm named.
- **Fix:** Distinguish the algorithm (HNSW / ScaNN, 95%+ recall at sub-millisecond) from the product hosting it (Milvus / Pinecone); the DESIGN calls this out explicitly.

---

## Quick Self-Check

- Did I design a multi-stage pipeline?
- Did I define objective beyond CTR?
- Did I cover cold start and exploration?
- Did I address delayed metrics and feedback-loop bias?

## Beginner vs Staff

### Beginner
- Falls into pitfalls 1, 2, and 5 in the first ten minutes.
### Staff
- Raises the funnel, the multi-objective score, and the feedback-bias caveat unprompted, then spends the saved time on failure modes.
