# 🏆 Coach Answer: Library Management System — LLD

> **Type:** Low-Level Design
> **Difficulty:** Medium
> **Time Target:** 45 minutes

## The problem in one minute
Design a library management system handling catalog inventory, member accounts, borrowing/returning workflows, and overdue fines. Standard rules enforce a 14-day borrowing period, $0.50/day late fines, and role-based borrow limits (`STUDENT`: 3 books, `TEACHER`: 5 books), scaling to 100,000+ books. The main engineering focus is fast catalog lookup and preventing double-checkout races on the last copy.

## Requirements to confirm
- **Functional:** `borrowBook(memberId, isbn)`, `returnBook(loanId)`, and `searchByTitle(title)` (plus author/ISBN search), tracking active loans, due dates, and overdue fines.
- **Non-functional:** `O(1)` borrow/return lookups, fast search over large catalogs, thread-safe concurrent checkouts, and idempotent returns.
- **Constraints:** Reject loans gracefully when a member hits their borrow limit or no copies are available; handle missing or empty IDs without mutating state.

## Core design
- **`Library`:** Singleton controller/facade managing book, member, and loan registries (`ConcurrentHashMap` in `v3-optimized`).
- **`Book`:** Holds metadata (ISBN, title, author) and availability status (`AVAILABLE` vs. `BORROWED`).
- **`Member`:** Tracks borrower details, role (`STUDENT`/`TEACHER`), and `canBorrow()` limit enforcement.
- **`Loan`:** Represents an active checkout transaction with due dates and overdue fine calculation.

During `borrowBook`, `Library` validates `memberId` and `isbn`, checks `member.canBorrow()`, locks the target `Book` object, creates a `Loan`, and updates the book status to `BORROWED`. During `returnBook`, it marks the loan returned, restores the book to `AVAILABLE`, and computes any overdue fine. Overall space complexity is `O(B + M + L)` for books, members, and active loans.

## Key trade-offs
- **HashMap scan vs. Trie or Inverted Index:** Scanning books is `O(N)` per query; maintaining a Trie or inverted index improves `searchByTitle` to `O(log N)` or `O(1)` at the cost of extra index memory.
- **Per-book lock + `ConcurrentHashMap` vs. coarse global lock:** Locking only the specific `Book` during checkout allows parallel checkouts of different books while serializing contention on the same copy.
- **Flat fine rate vs. Strategy pattern:** A fixed $0.50/day calculation is simple for `v1`, whereas a `FineStrategy` interface supports weekend waivers or tiered penalties without modifying `Loan`.

## Failure modes and follow-ups
- **Concurrent last-copy race condition:** Without synchronization, two threads both read `status == AVAILABLE` and issue two loans; locking the target `Book` makes the check-and-checkout atomic.
- **Idempotency and invalid inputs:** Missing `memberId` or `isbn` returns `null` immediately, and calling `returnBook` on an already-returned loan is a safe no-op returning `0`.
- **Mid-transaction failure and persistence:** If saving a `Loan` fails mid-checkout, the system rolls back `Loan` creation and restores `AVAILABLE`; in production, replace in-memory maps with RDBMS ACID transactions.

## Go deeper
**[Canonical Library Management Answer](../02-lld-projects/library-management/STRONG-ANSWER.md)**
