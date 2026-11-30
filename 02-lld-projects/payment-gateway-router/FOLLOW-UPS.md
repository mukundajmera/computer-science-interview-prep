# Payment Gateway Router - Follow-Up Questions

## Follow-up questions

1. **How would you implement distributed two-phase commit with external banks?**
   - Typically impossible since external APIs don't support 2PC locks. Instead, we use asynchronous reconciliation and compensation (Sagas) rather than distributed locks.
   - *Expected direction:* name why 2PC fails here (no prepare/rollback across third-party APIs), then describe the saga: reserve, attempt, compensate on failure, reconcile nightly.

2. **How would you implement smart dynamic fee routing?**
   - We could extend `RoutingStrategy` to query a bin-lookup service to determine the issuer card type and route transactions to the provider offering the lowest fee for that card.
   - *Expected direction:* the Strategy interface absorbs this without touching `GatewayRouter`; the new input is a fee table plus a bin lookup, and health still gates the candidate set first.

3. **How do we handle discrepancies between our system and the bank?**
   - Asynchronous reconciliation batch jobs against bank settlement files. Every day, ingest the settlement file, match transaction IDs, and alert on mismatches (missing funds, unrecorded payments).
   - *Expected direction:* this is the safety net for the timeout-ambiguity problem; the router's ambiguity is resolved after the fact by matching, not guessed at request time.

## Mid vs Senior vs Staff
- **Mid** probes mechanics: sagas over 2PC, fee-aware strategies, settlement reconciliation.
- **Senior** probes state: where the idempotency store lives at scale, how breaker state shards, what HALF_OPEN probes cost.
- **Staff** probes boundaries: which promises survive a router crash mid-fallback, and what webhook dedup shares with request dedup.

## Variants and extensions
- **Webhook Deduplication**: Handling duplicated webhooks sent by Stripe. This shares the same idempotency store logic but operates asynchronously to update transaction statuses.
  - *Expected direction:* key the store by the gateway's event ID; a duplicate webhook finds the existing record and no-ops, exactly like a duplicate request key.
- **Cost-aware routing**: extend the strategy to blend success rate, latency, and per-transaction fees into one score; keep health gating as a filter, not a factor.

## Interviewer probes to prepare
- "What if the request to Stripe times out? How do you know if the user was charged or not before failing over to Razorpay?"
  - *Direction:* you do not know; query Stripe's status API if one exists, or reconcile later. State the ambiguity, then justify the failover policy against it.
- "How large will the sliding window for success rates get in memory?"
  - *Direction:* bounded per gateway: a fixed-size ring of recent outcomes or a decayed counter, so memory is O(gateways), not O(requests).

## Probes Worth Volunteering
- Breaker flapping during a brown-out: HALF_OPEN admits one probe, not a flood.
- A definitive decline must never fall over to another gateway, or customers get double-charged across providers for one purchase.

## Beginner vs Staff
A beginner treats fallback as a loop that retries everything. A Staff candidate splits outcomes into retryable, ambiguous, and definitive, gives each a different path, and closes the loop with reconciliation for the ambiguous ones.

## How to Run the Discussion
Pick the probe the interviewer leans toward and trace it through the idempotency store and breaker state, not around them.

Every strong answer here ends at the same place: the system's records must stay honest when the network lies, which is what reconciliation exists for.

## Signals Interviewers Listen For
- "Ambiguous" applied to timeouts without prompting.
- Saga or compensation named for multi-step money movement instead of 2PC.
- Webhook dedup recognized as the same idempotency problem wearing async clothes.
- Bounded memory for health windows, stated as a number of entries per gateway.
Depth on one probe beats a tour of all of them.
Keep each answer anchored to a class that exists in the v3 tree.
The reconciliation question is the one that reveals production instinct.
