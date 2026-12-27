# ⚖️ Build vs. Buy Decision Guide

At the staff level, choosing *not* to build a system is often the highest-leverage architecture decision. Interviewers test whether you weigh engineering opportunity cost, total cost of ownership (TCO), and lock-in—not just technical curiosity.

Pair this guide with [Capacity Planning & Cost](capacity-planning-and-cost.md) for infrastructure math and [Architecture Review Defense](architecture-review-defense.md) for pitching your recommendation.

---

## 🧭 6-Step Build vs. Buy Process

1. **Classify core vs. commodity:** Ask whether this capability differentiates the product or is undifferentiated infrastructure.
2. **List hard non-negotiables:** Identify compliance, data residency, latency, or throughput constraints that immediately disqualify options.
3. **Calculate 3-year TCO:** Compare full engineering build + on-call + cloud infra against vendor fees + integration + migration effort.
4. **Assess lock-in and exit cost:** Measure how hard it is to leave in 24 months (data export, protocol compatibility, contract terms).
5. **Score options transparently:** Use a weighted scorecard tied to the team's actual bottleneck (headcount, time-to-market, or unit economics).
6. **Set a revisit trigger:** Define the concrete scale or spend threshold where you would re-evaluate the decision.

---

## 💰 Total Cost of Ownership (TCO) & Exit Cost

This section covers What Teams Miss in TCO and Managing Lock-In & Exit Cost.

### What Teams Miss in TCO
- **Hidden Build costs:** Initial build is only the down payment. Include ongoing upgrades, security patching, on-call pager load, hiring/onboarding ramp, and the opportunity cost of features your team did not ship.
- **Hidden Buy costs:** Seat or usage-tier cliffs at scale, data egress into/out of the vendor, custom glue code, and procurement/security review lead time.

### Managing Lock-In & Exit Cost
Lock-in is manageable when you design the exit path before signing:
- **Adapter boundary:** Wrap vendor SDKs behind an internal interface so application code never imports proprietary types directly.
- **Standard protocols:** Prefer managed services built on open wire protocols (SQL, standard message queues, OpenTelemetry) over proprietary query languages.
- **Data portability:** Verify bulk export formats, export rate limits, and schema ownership before committing.

---

## 🧮 Worked Example: Managed vs. Self-Hosted Event Streaming

This section covers Stated Assumptions, 3-Year TCO Comparison, and Weighted Scorecard (`1` = weak, `5` = strong).

### Stated Assumptions
- **Context:** A `10`-engineer backend team needs a durable event bus for `2,000` avg events/sec (`6,000` peak), `1 KB` payload, `7`-day retention, targeting launch in `6` weeks.
- **Engineering cost:** Fully loaded engineer cost = `$200,000/yr` (`~$16,667/mo`).
- **Option A — Buy (Managed Streaming):** `$3,500/mo` usage fee (`$42,000/yr`); `0.2` FTE integration + light ops (`$40,000/yr`); launch in `2` weeks.
- **Option B — Build (Self-Hosted Open-Source Cluster):** `$1,500/mo` cloud infra (`$18,000/yr`); `2` engineers for `3` months to build hardened automation (`$100,000` upfront) + `0.75` FTE ongoing ops/upgrades/on-call (`$150,000/yr`); launch in `12` weeks.

### 3-Year TCO Comparison
- **Buy (Managed):** `($42,000 + $40,000) × 3 = $246,000` over 3 years.
- **Build (Self-Hosted):** `$100,000 + ($18,000 + $150,000) × 3 = $604,000` over 3 years.

### Weighted Scorecard (`1` = weak, `5` = strong)

| Decision Factor | Weight | Buy (Managed) | Build (Self-Hosted) | Rationale |
|-----------------|--------|---------------|---------------------|-----------|
| **Time to Market** | `30%` | `5` (`1.50`) | `2` (`0.60`) | Managed hits the 6-week launch window; self-hosted misses by 6 weeks. |
| **3-Year TCO** | `25%` | `4` (`1.00`) | `2` (`0.50`) | Managed saves `$358k` over 3 years for a 10-engineer team. |
| **Operational Burden** | `20%` | `5` (`1.00`) | `2` (`0.40`) | Avoids pulling 0.75 FTE onto broker upgrades and pager rotations. |
| **Control & Tuning** | `15%` | `3` (`0.45`) | `5` (`0.75`) | Self-hosted allows custom kernel/broker tuning, not needed at 6k peak. |
| **Exit Cost / Portability** | `10%` | `4` (`0.40`) | `5` (`0.50`) | Standard wire protocol allows migrating consumers/producers later. |
| **Weighted Total** | **`100%`** | **`4.35`** | **`2.75`** | **Recommendation: Buy managed, wrap behind an internal publisher/consumer SDK.** |

**Revisit trigger:** Re-evaluate self-hosting if monthly vendor spend exceeds `$20,000/mo` (`$240k/yr`) or if a dedicated platform team is formed.

---

## ⚖️ When Each Option Wins

| Dimension | Build Wins When... | Buy (Managed) Wins When... | Hybrid (Buy + Wrap) Wins When... |
|-----------|--------------------|----------------------------|----------------------------------|
| **Business Value** | Core product differentiator | Commodity infrastructure | Commodity today, may customize later |
| **Team Size** | Dedicated platform/infra squad exists | Small product-focused team | Growing org needing fast launch now |
| **Scale & Unit Cost** | Hyper-scale where vendor markup dominates | Low-to-medium scale (`< 2` FTE equivalent) | Rapid growth approaching pricing cliffs |
| **Compliance / Latency** | Strict air-gapped or sub-ms custom hardware | Standard cloud compliance suffices | Sensitive data tokenized before vendor |
| **Exit Risk** | Full source and runtime ownership | Open protocol with clean export | Thin internal facade isolates vendor API |

---

## ⚠️ Common Mistakes

- **Comparing infra bills to vendor bills:** Ignoring engineering salaries and on-call drag makes "build" look falsely cheap.
- **Underestimating Day-2 operations:** Provisioning a cluster takes a week; zero-downtime upgrades, backups, and incident response last years.
- **Over-indexing on rare edge cases:** Building a whole platform to handle a `1%` feature gap that a thin wrapper could solve.
- **Signing without an exit plan:** Coupling domain logic directly to proprietary APIs turns a 2-week migration into a 12-month rewrite.
- **Treating the choice as permanent:** Good staff decisions include a measurable threshold to revisit as scale changes.

---

## 🎯 Practice Questions

1. **Q: When is it right to build a commodity system in-house?**
   **Model Answer:** Only when vendor unit economics exceed the cost of a dedicated team at your scale, or when hard latency, security, or regulatory constraints rule out every available vendor.
2. **Q: A vendor charges $8,000/month, while raw VMs cost $1,800/month. Why might buying still be cheaper?**
   **Model Answer:** The `$6,200/month` (`$74.4k/yr`) gap is less than half of one fully loaded senior engineer. If self-hosting requires even 0.5 FTE for maintenance and on-call, buying has lower TCO and frees engineers for product work.
3. **Q: How do you protect against vendor price hikes after adoption?**
   **Model Answer:** Use standard protocols, keep vendor calls behind an internal adapter, maintain automated data exports, and negotiate multi-year rate caps or volume tiers before the vendor becomes deeply embedded.
4. **Q: How should you handle a senior engineer who strongly wants to build in-house for learning or control?**
   **Model Answer:** Acknowledge the control benefits, put both options in the same 3-year TCO and scorecard, and ask which product roadmap items they propose cutting to fund the build and ongoing on-call.
5. **Q: What makes a good revisit trigger in a build-vs-buy decision?**
   **Model Answer:** A concrete, observable metric tied to the original assumption—such as monthly vendor spend crossing `$25k/mo`, P99 latency breaching an SLA, or hitting a hard vendor throughput ceiling.
