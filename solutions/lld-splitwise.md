# 🏆 Coach Answer: Splitwise (Expense Sharing) — LLD

> **Type:** Low-Level Design  
> **Difficulty:** Hard  
> **Time Target:** 45 minutes

---

## The problem in one minute

Design an expense-sharing backend like Splitwise that records group expenses, tracks pairwise balances, and computes simplified settlements. The canonical scope assumes a single currency rounded to 2 decimal places (`0.01` tolerance for exact splits), up to 10,000 users per group, and bounded participant lists per expense, with thread-safe balance updates in `v3-optimized`.

## Requirements to confirm

- **Functional:** `addUser`, `addExpense` (supporting `EQUAL`, `EXACT`, and `PERCENTAGE` splits), `getBalance(userId)`, `recordPayment(fromUserId, toUserId, amount)`, and `getSimplifiedSettlements()`.
- **Non-functional:** Reject malformed splits before mutating the ledger; serialize concurrent expense writes to prevent lost balance updates; keep settlement calculation idempotent; avoid `O(N²)` dense matrices for sparse user graphs.

## Core design

The `ExpenseManager` facade coordinates `User`, `Expense`, and `Split` entities. Rather than a full `N×N` matrix, balances live in a sparse nested map (`user -> counterparty -> amount`) updated symmetrically whenever an expense commits: the payer's owed balance increases while each participant's balance decreases.

Splitting rules use the **Strategy Pattern** (`EQUAL`, `EXACT`, `PERCENTAGE`), allowing new variants such as `SHARES` to be added without modifying `ExpenseManager`. For debt simplification, `getSimplifiedSettlements` aggregates net balances from the current ledger and runs a greedy matching algorithm pairing top debtors with top creditors. In Python `v3-optimized`, an `RLock` wraps `ExpenseManager` mutations to keep concurrent `add_expense` calls thread-safe.

## Key trade-offs

- **Greedy `O(N)` debt simplification vs. optimal `O(N!)` minimum-transfer search:** Greedy matching is fast enough for interactive queries, while exact NP-complete minimization is deferred to asynchronous batch jobs.
- **Coarse `RLock` on `ExpenseManager` vs. fine-grained per-user locks:** A single reentrant lock avoids deadlock risks across multi-user splits, at the cost of serializing concurrent writes across unrelated groups.
- **Sparse nested balance maps vs. dense `N×N` matrix:** Nested maps save memory for large groups (up to 10,000 users) where most pairs never transact.

## Failure modes and follow-ups

- **Partial ledger mutation on invalid `EXACT` splits:** If split amounts do not sum to the total within `0.01`, validation must reject the expense before appending to `_expenses` or touching `_balance_sheet`.
- **Floating-point drift:** Rounding to 2 decimal places prevents penny discrepancies from accumulating across repeated percentage splits.
- **Concurrent write lost updates:** Without locking around read-modify-write balance updates, simultaneous expenses overwrite each other's deltas; Python `v3-optimized` closes this with `RLock` (whereas Java v3 assumes single-threaded `HashMap`).

## Go deeper

Please see the primary canonical coach answer and complete reference implementations:
- **[Canonical Strong Answer](../02-lld-projects/splitwise/STRONG-ANSWER.md)**
- `02-lld-projects/splitwise/` for the complete Java and Python source code.


