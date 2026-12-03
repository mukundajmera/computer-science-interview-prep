# Splitwise - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies users, groups, split types, settlements, currency, rounding, and audit scope |
| Split validation | 25% | Validates equal, exact, and percentage splits against total amount and participant rules |
| Balance correctness | 25% | Maintains accurate owed/owed-by views without self loops, sign errors, or stale derived data |
| Settlement design | 20% | Explains derived balances, transaction history, and greedy debt simplification tradeoffs |
| Extensibility and communication | 15% | Evolves from equal splits to groups, settlements, notifications, and v3 concurrency cleanly |

### Weak, solid, and strong by dimension

- **Requirements clarity.** Weak: "split everything equally." Solid: asks about exact and percentage splits, groups, settlements, and rounding. Strong: also asks which version ships what - Python v1 already has all three split types, while Java grows them across v1 (equal factory) and v2 (exact/percentage classes).
- **Split validation.** Weak: trusts caller input. Solid: validates that splits sum to the total within 0.01 (Python's `_validate_splits` in all versions, Java v3's EPSILON check; Java v1/v2 have no sum check) and rounds percentages per share (Java v2's `PercentageSplit.getAmount`; Java v3 and Python do not round). Strong: adds the equal-split remainder rule - Java v1/v2 give leftover cents to the first participant, while Java v3 and Python divide raw with only the tolerance.
- **Balance correctness.** Weak: one unsigned map entry per debt, never netted. Solid: nets pairwise balances with no self-loops (payer skipped at write), and can say whether their version nets at read (Java v1/v2) or at write (Java v3, Python). Strong: states the invariant (all net positions sum to zero) and the $0.01 cutoff Java v1/v2 apply at read.
- **Settlement design.** Weak: "users just pay each other." Solid: v3's `recordPayment`/`record_payment` caps at the current debt and mirrors both directions under a lock. Strong: contrasts Java v3's deterministic max-heaps (at most n-1 transfers, user-id ties) with Python v3's insertion-ordered greedy lists, and names greedy versus NP-hard optimal.
- **Extensibility and communication.** Weak: "add currencies later." Solid: walks v1 to v3 per language. Strong: cites the byte-identical files as evidence - Java's shared v1/v2 core, Python's unchanged `split.py` - to show what each version actually changed.

## Performance bands
- `1/5`: stores pairwise debts ad hoc and skips split validation.
- `3/5`: supports core split types and balance display with partial rounding and settlement handling.
- `5/5`: invariant-driven expense ledger with validated splits, accurate derived balances, settlement audit, and clear simplification limits.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Payment System rubric](../payment-system/RUBRIC.md)
