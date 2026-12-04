# Splitwise

## Problem Statement

Design an expense sharing application (like Splitwise) that allows users to add expenses and split them among group members using various splitting strategies.

---

## Functional Requirements

1. **User Management**: Add and manage users
2. **Add Expense**: Record expenses with payer and participants
3. **Split Types**: 
   - Equal split (divide equally)
   - Exact split (specify exact amounts)
   - Percentage split (specify percentages)
4. **Balance Calculation**: Calculate who owes whom
5. **Group Expenses**: Create groups for recurring splits
6. **Settle Up**: Record payments between users
7. **Show Balances**: Display all outstanding balances
8. **Simplify Debts**: Minimize number of transactions

---

## Non-Functional Requirements

1. **Data Consistency**: Balances must always be accurate
2. **Scalability**: Support many users and expenses
3. **Concurrency**: Handle simultaneous expense additions (v3)
4. **Audit Trail**: Track all expenses and payments

---

## Constraints & Assumptions

- All amounts in same currency
- No interest on balances
- Users are pre-registered
- Amounts rounded to 2 decimal places
- Percentages must sum to 100%
- Exact splits must sum to total expense

---

## Sample Interactions

```text
1. Add users: Alice, Bob, Charlie
2. Alice pays $300 for dinner (split equally)
   - Bob owes Alice $100
   - Charlie owes Alice $100
3. Bob pays $150 for movie (split: Alice 50%, Bob 30%, Charlie 20%)
   - Alice owes Bob $75
   - Charlie owes Bob $30
4. Show balances:
   - Bob owes Alice $25 (100-75)
   - Charlie owes Alice $100
   - Charlie owes Bob $30
5. Simplify:
   - Charlie pays Alice $100
   - Charlie pays Bob $30
   - Bob pays Alice $25
```

---

### Concrete example scenarios

1. **Equal-split rounding (per language).** A $100 expense split 3 ways: Java v1/v2's `Expense.createEqualExpense` rounds each share to $33.33, gets $99.99, and adds the $0.01 remainder to the first participant's share ($33.34). Java v3 and Python (all versions) divide raw - 100/3 = 33.333333333333336 per share, and three such shares sum to exactly 100.0, so the 0.01 sum tolerance (Python's `_validate_splits`, Java v3's EPSILON) is not exercised here; drift shows on less clean inputs (0.1 + 0.2 = 0.30000000000000004).
2. **Pairwise netting (per language).** Bob owes Alice $100 from dinner and Alice owes Bob $75 from the movie. Java v1/v2 store both directions and net only when `getBalance` runs, so they report Bob owes Alice $25; Java v3 and Python mirror the reverse pair at write time and arrive at the same $25 by a different path.
3. **Greedy settle-up (v3, both languages).** From the sample above, net positions are Alice +125, Bob +5, Charlie -130. Java v3's max-heaps (largest first, ties by user id) emit Charlie pays Alice $125, then Charlie pays Bob $5; Python v3's insertion-order pairing emits the same two transfers in the other order (Bob's $5 first, verified by running the sample) - at most n-1 transfers for n users, versus the 3 pairwise payments the sample lists.

## Clarifying Questions to Ask

1. "What split types need to be supported?"
2. "Do we need groups or just individual splits?"
3. "Should we track expense categories?"
4. "Do we need to simplify debts (minimize transactions)?"
5. "Is there a notion of currency?"
6. "Should we support recurring expenses?"
7. "How to handle rounding differences?"
8. "Do we need expense history/audit?"

---

## Entities to Identify

| Entity | Responsibility |
|--------|---------------|
| User | Person who can pay or owe money |
| Expense | A single expense with payer and splits |
| Split | How much each user owes for an expense |
| Group | Collection of users for shared expenses |
| Balance | Amount owed between two users |
| ExpenseManager | Main service to manage expenses |

---

## Split Strategies

| Strategy | Description |
|----------|-------------|
| Equal | Divide total equally among participants |
| Exact | Specify exact amount for each participant |
| Percentage | Specify percentage for each participant |

---

## Version Roadmap

| Version | Features |
|---------|----------|
| v1-basic | Users, expenses, equal split, balance calculation |
| v2-extended | Exact/percentage splits, groups, simplify debts |
| v3-optimized | Thread-safe, optimized settlement algorithm |
