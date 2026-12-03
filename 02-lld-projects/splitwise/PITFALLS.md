# Splitwise - Common Pitfalls

## Common pitfalls
1. Skipping validation that exact splits sum to the expense and percentage splits sum to 100%.
2. Using floating-point money math without a rounding policy for equal splits.
3. Updating cached balances without preserving the underlying expense and settlement history.
4. Creating self-loops or duplicate opposite-direction balances between the same users.
5. Treating debt simplification as exact optimal minimization without explaining the greedy tradeoff.

6. **Claiming v1 is equal-split-only.** Python v1 already handles equal, exact, and percentage splits in `_create_splits`, called from `add_expense`; on the Java side v1 and v2 share byte-identical `Expense`/`Split` files, with exact and percentage arriving as classes in v2's `ExactSplit.java`. Notice it by reading the split factory, not the roadmap. Fix: name the language and version for each split-type claim.
7. **Expecting one rounding rule everywhere.** Java v1/v2 round each equal share to 2 decimals and assign the leftover cents to the first participant (`createEqualExpense`); Java v3 dropped that for raw division plus an EPSILON check, matching Python's raw division and 0.01 tolerance; no BigDecimal or Decimal exists despite the design note. Fix: state the rounding rule per language.
8. **Assuming one balance storage model.** Java v1/v2 store directional debts and net at read (dropping nets under $0.01); Java v3 mirrors at write and returns the stored row; Python nets at write with mirrored updates. "The balance table" means different things per language. Fix: say where and when netting happens.
9. **Saying simplification ships in v2.** The roadmap lists simplify for v2, but Java's v2 `ExpenseManager` is byte-identical to v1 and has no simplification; Java v3 adds the max-heap version and Python v3 the greedy two-list pass. Fix: version-scope the feature.
10. **Treating greedy settlements as deterministic across languages.** Java v3's heaps tie-break by amount then user id, so runs agree; Python v3's debtor/creditor lists follow dict insertion order, so equal amounts can settle in different orders between runs. Fix: name the tie-break per language before promising reproducible output.

## Why these fail interviews
- They produce balances users cannot reconcile from the expense ledger.
- They make rounding drift accumulate across groups and settlements.
- They hide whether balance is source-of-truth data or derived from audit history.

## Mitigations
- Validate every split type before accepting an expense.
- Use decimal money semantics and assign rounding remainders deterministically.
- Treat expenses and settlements as the audit trail; derive or carefully invalidate cached balances.
- Normalize pairwise balances so each user pair has one direction and no self debt.

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Scoring rubric](./RUBRIC.md)
- [Design patterns](../../01-design-patterns/README.md)
