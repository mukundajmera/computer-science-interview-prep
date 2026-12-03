# Online Auction - Common Pitfalls

## Common pitfalls
1. Treating the auction as a generic key/value store and skipping domain states.
2. Accepting bids without proving the auction is open and the amount is strictly valid.
3. Updating the highest bid before the validation and persistence boundary is clear.
4. Returning read snapshots that can disagree with the canonical auction record.
5. Adding v3 idempotency as a logging note instead of a replay-safe mutation contract.

### Details for pitfalls 6 to 10 (added)

#### 6. Increment declared but not enforced
- **What goes wrong:** bids lower than the current highest are accepted. In the v2 and v3 policies (Python and Java) the check is only "amount at or above start price".
- **Why:** the validation hook receives the highest bid and the candidate, and it is easy to ignore one of them.
- **Notice:** place 150, then 100. Both are accepted.
- **Fix:** compare the candidate with the highest bid plus the increment inside the same locked section.

#### 7. Idempotent replay that skips the checks it should keep
- **What goes wrong:** a replayed key returns success even when the amount differs from the first call, and after the end time the same retry returns false although the first call was accepted (both languages).
- **Why:** the key is looked up after the state and time checks, and the stored bid is not compared with the new request.
- **Notice:** send the same key twice with different amounts.
- **Fix:** store the first result per key and return it, whatever the current state.

#### 8. Empty keys and bool amounts
- **What goes wrong:** an empty key never deduplicates. Python v3 uses `isinstance(amount, int)`, which accepts `True` as the amount 1, while Python v2 uses `type(amount) is int`.
- **Why:** truthiness and subclass rules in Python.
- **Notice:** a test with `True` as the amount.
- **Fix:** reject bools explicitly and require a key.

#### 9. Float money
- **What goes wrong:** Python v1 and Java v1 keep amounts as floats and doubles. Sums and comparisons can drift.
- **Why:** it is the quickest type to write.
- **Notice:** 0.1 + 0.2 does not equal 0.3 in either language.
- **Fix:** use whole units, as v2 and v3 do.

#### 10. Settling before the clock says so
- **What goes wrong:** settling at the end time itself. The code rejects bids after the end time but still accepts one at exactly that time, and settlement needs a time strictly after it (v2 and v3, both languages).
- **Why:** the two checks use `>` and `<=` and are written apart.
- **Notice:** bid and settle at the same timestamp.
- **Fix:** define one boundary rule and test both sides.

## Why these fail interviews
- They allow invalid transitions such as bidding on closed auctions.
- They make concurrent bid races and duplicate retries ambiguous.
- They blur the difference between mutable records, mutation intents, and read snapshots.

## Mitigations
- Name the auction states and the allowed transitions before coding.
- Keep bid validation in a policy that can check amount, bidder, and lifecycle rules.
- Persist the accepted mutation before exposing the new highest-bid snapshot.
- Treat idempotency keys as part of the write contract, not as optional metadata.

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Scoring rubric](./RUBRIC.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
