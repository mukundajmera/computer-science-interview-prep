# Splitwise - Follow-Up Questions

## Follow-up questions
1. How would you represent money to avoid rounding drift across equal splits?
2. Should balances be stored, derived on demand, or cached with invalidation?
3. How would settlement records affect future balance calculations?
4. What changes when expenses are added concurrently to the same group?
5. How would you explain the difference between greedy simplification and optimal minimization?

### Strong-answer outlines

**1. Representing money without drift.** Outline: name what the code does first - Java v1/v2 round each equal share to 2 decimals and hand the remainder to the first participant; Java v3 and Python keep raw floats and lean on a 0.01 sum tolerance (`_validate_splits`, Java v3's EPSILON), which clean cases like 100/3 never trip. A strong answer proposes integer cents or a decimal type. Trade-off: exactness versus refactoring every split and balance computation in both languages.

**2. Stored versus derived balances.** Outline: both languages store pairwise balances (Java v1/v2 net at read in `getBalance`; Java v3 and Python net at write), while expenses remain the audit ledger. Fully derived balances are always reconcilable but cost O(e) per query; stored balances read fast but must mirror every mutation. Note the design doc claims derived balances while the code stores them - name the difference. Trade-off: read cost versus consistency risk.

**3. How settlements change balances.** Outline: only v3 records settlements - Java's `recordPayment` and Python's `record_payment` cap the payment at the current debt and mirror it on the reverse pair, so future `getBalance` calls shrink; v1 and v2 in both languages have no settlement recording at all. Trade-off: capping at the debt prevents negative balances but silently drops overpayments.

**4. Concurrent expense adds.** Outline: Java v3 serializes mutations with a `ReentrantLock`, Python v3 with an `RLock`; v1 and v2 in both languages are unsynchronized (plain HashMap and dict). Trade-off: one coarse lock is simple and correct at this scale; per-group locks scale but complicate cross-group balances.

**5. Greedy versus optimal simplification.** Outline: Java v3's max-heaps settle the largest debtor against the largest creditor; Python v3's two-list pass pairs debtors and creditors in insertion order with no sort. Both are greedy and guarantee at most n-1 transfers (the sample's three users settle in 2 - Alice's $125 first in Java, Bob's $5 first in Python). Optimal minimization is NP-hard, as the design notes. Trade-off: greedy is O(n log n) and near-minimal; exact minimization explodes for large groups. Java's heap order is deterministic (amount, then user id); Python's list order follows dict insertion order.

## Variants and extensions
1. Recurring expenses with scheduled split creation.
2. Expense categories, attachments, and audit export.
3. Multi-currency expenses with conversion and settlement currency choices.
4. Group notifications when expenses or settlements are added.

## Interviewer probes to prepare
- "What invariant keeps balances reconcilable?"
- "How do you handle the leftover cent in equal splits?"
- "Is `Balance` source data or derived data?"

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Common pitfalls](./PITFALLS.md)
