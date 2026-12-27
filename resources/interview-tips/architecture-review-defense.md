# 🛡️ Architecture Review Defense Guide

In staff-level interviews and real Architecture Review Boards (ARBs), your design is only half the test. Evaluators watch how you present trade-offs, handle sharp pushback without getting defensive, and lock down clear decisions.

For delivery habits, pair this with [Communication Guide](communication-guide.md) and [HLD Checklist](hld-checklist.md). For quantitative backing, see [Capacity Planning & Cost](capacity-planning-and-cost.md) and [Build vs. Buy](build-vs-buy.md).

---

## 🧭 6-Step Architecture Review Defense Flow

1. **Send a crisp pre-read (2 pages max):** Lead with the problem, non-goals, key constraints, recommended option, and top 2 risks—never bury the verdict on page 8.
2. **Open with invariants and non-goals:** Spend the first 2 minutes aligning on what *must* be true (consistency, SLA, compliance) and what is explicitly out of scope.
3. **Walk the happy path, then break it:** Show the core data flow briefly, then proactively present your top failure modes and bottlenecks before reviewers ask.
4. **Steel-man every serious objection:** Restate the reviewer's concern in its strongest form before answering so they know you understood the real risk.
5. **Separate reversible from one-way doors:** Concede reversible details quickly; defend irreversible invariants with data, failure scenarios, or explicit trade-offs.
6. **Close with a written decision record:** Recap what was approved, what changed, who owns open spikes, and when the decision should be revisited.

---

## 🧠 Steel-Manning Objections & What to Concede

Handling pushback well means restating the strongest version of a concern and knowing which decisions are reversible.

Handling pushback effectively means acknowledging the strongest version of a reviewer's concern and distinguishing reversible choices from core invariants.

Handle pushback constructively by proving you understand the reviewer's strongest concern and distinguishing reversible choices from hard invariants.

Handling pushback well requires proving you understand the reviewer's strongest concern and knowing which decisions are negotiable.

### How to Steel-Man an Objection
- **Weak response:** "That probably won't happen because our traffic is steady."
- **Steel-man response:** "Your concern is that if downstream retries spike during a partial outage, our synchronous billing call will exhaust worker threads and cascade into checkout. That's a real risk—here is the bulkhead and circuit breaker bound we added, and here is what still fails if the outage lasts over 10 minutes."

### What to Concede vs. What to Hold
- **Concede fast (two-way doors):** Naming, initial service boundaries that can be refactored, secondary metrics, phased rollout order, or a 2-day load-test spike to settle an open assumption.
- **Hold the line (one-way doors):** Data-loss invariants (e.g., idempotency keys, double-entry ledger integrity), security boundaries, and explicit SLA/cost budgets—unless stakeholders formally accept the relaxed requirement in writing.

---

## 📝 Short Decision Record Template

```markdown
# ADR-XXX: <Short Decision Title>
- **Status / Date:** Proposed | Accepted | Superseded — YYYY-MM-DD
- **Context:** What problem, scale constraint, or failure forces a decision now?
- **Options Considered:**
  1. Option A (Recommended) — core pros/cons
  2. Option B (Alternative) — why not chosen
- **Decision:** Clear one-paragraph statement of the chosen architecture and invariants.
- **Consequences & Risks:** Accepted trade-offs, migration cost, and top failure mode + mitigation.
- **Revisit Trigger:** Concrete metric or date that invalidates this choice.
```

---

## 🧮 Worked Example: Defending a Billing Service Extraction

This section covers Stated Assumptions, Handling Two Tough Objections, and Resulting Mini Decision Record.

### Stated Assumptions
- **Proposal:** Extract invoice generation and payment capture out of a shared e-commerce monolith into an isolated Billing Service to enforce strict ledger auditing and independent deploys.
- **Scale & Constraints:** `500` peak checkout TPS, zero double-charge tolerance, `99.95%` availability target, 1-quarter migration window with `6` engineers.

### Handling Two Tough Objections
1. **Objection (Principal Engineer): "Splitting the database breaks ACID transactions between Orders and Billing."**
   - *Steel-man:* "You're flagging that an order could commit while payment capture fails or hangs, leaving orders and invoices permanently out of sync."
   - *Defense:* "We replace the single DB transaction with a transactional outbox in Orders plus idempotent payment capture keyed by `order_id`. If capture fails, an async reconciler resolves pending orders within 60 seconds."
2. **Objection (Security Lead): "Why build custom retry queues before proving the monolith DB is actually the bottleneck?"**
   - *Steel-man:* "You're asking whether we are adding distributed-system complexity prematurely when a modular monolith schema split might give us audit isolation faster."
   - *Concession:* "Fair point on sequencing. Let's keep the strict audit invariant, but split this into Phase 1 (isolated billing schema + internal module boundary in 4 weeks) and only extract the network service in Phase 2 once deploy contention or audit scope requires it."

### Resulting Mini Decision Record
- **Decision:** Enforce logical schema isolation and idempotent capture interfaces in Phase 1; defer network extraction to Phase 2.
- **Consequences:** Cuts Q1 delivery risk in half while preserving clean extraction boundaries; retains shared monolith deploy coupling for one more quarter.
- **Revisit Trigger:** Monolith deploy queue exceeds 4 hours/week or compliance requires separate VPC isolation.

---

## ⚖️ Defense Response Trade-Offs

| Response Move | Best Used When... | Strength | Risk if Misused |
|---------------|-------------------|----------|-----------------|
| **Concede Immediately** | Reversible detail or clearer simplification | Builds trust and momentum | Eroding core invariants if used on one-way doors |
| **Time-Boxed Spike** | Disagreement hinges on an unmeasured number | Replaces opinion with data | Delays shipping if scope isn't capped (e.g., 2 days) |
| **Hold with Trade-Offs** | Reviewer asks to break an agreed SLA/invariant | Protects system integrity | Looks stubborn if you don't cite concrete constraints |
| **Escalate with Options** | Cross-team priority or budget conflict | Unblocks deadlocked owners | Burns goodwill if escalated without a recommendation |

---

## ⚠️ Common Mistakes

- **Defending ego instead of invariants:** Arguing every minor comment makes reviewers distrust your judgment on major risks.
- **Hiding known weaknesses:** If a reviewer discovers an obvious failure mode you omitted, the whole proposal loses credibility.
- **Answering a straw-man version of feedback:** Brushing off valid edge cases with "we'll fix that later" signals lack of operational maturity.
- **Leaving the room without written decisions:** Verbal alignment drifts within a week; always log the decision, owner, and revisit trigger.
- **Over-indexing on unanimous approval:** Staff engineers aim for "disagree and commit" with documented risks, not endless consensus loops.

---

## 🎯 Practice Questions

1. **Q: A senior reviewer challenges an assumption you cannot prove on the spot. What do you say?**
   **Model Answer:** Own the gap directly: "I don't have benchmark data for that payload size yet. Let's mark it as an open risk, run a 1-day load test before Phase 2, and fall back to Option B if P99 exceeds 150ms."
2. **Q: How do you prepare for an architecture review when two partner teams have conflicting goals?**
   **Model Answer:** Meet both leads before the review to surface their constraints, put both goals explicitly in the pre-read's trade-off table, and propose a recommendation with clear escalation criteria if they still disagree.
3. **Q: Why put "Non-Goals" at the top of an architecture review doc?**
   **Model Answer:** Non-goals prevent the review from derailing into adjacent problems, protect the timeline, and force explicit agreement on what the system will *not* optimize for today.
4. **Q: When should you reject a reviewer's suggestion to make a design "more flexible for future use"?**
   **Model Answer:** When the flexibility adds immediate operational complexity or latency without a concrete 6–12 month requirement. Propose a clean interface boundary instead so flexibility can be added when a real trigger arrives.
5. **Q: What belongs in a decision record's "Revisit Trigger" field?**
   **Model Answer:** A measurable condition—such as traffic doubling, cost crossing a budget ceiling, or a new compliance mandate—that tells future engineers *when* the original trade-off no longer holds.
