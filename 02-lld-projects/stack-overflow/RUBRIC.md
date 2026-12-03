# Stack Overflow - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies question, answer, comment, tag, voting, acceptance, reputation, and search scope |
| Domain modeling | 20% | Separates `User`, abstract `Post`, `Question`, `Answer`, `Vote`, `Comment`, `Tag`, and service operations |
| Voting and reputation correctness | 30% | Enforces one vote per user per post, no self-voting, vote changes, accepted-answer rules, and consistent reputation deltas |
| Search and ranking design | 15% | Supports tag and keyword lookup with answer/question ranking without coupling search to post mutation |
| Concurrency and communication | 20% | Explains thread-safe voting, cached scores, answer ranking, and v1 to v3 progression without premature distributed design |

### What weak, solid and strong look like per criterion
- **Requirements clarity.** Weak: starts coding after hearing "Q&A site". Solid: lists posting, voting, acceptance, comments, tags, reputation and search before designing. Strong: also pins the product rules - one vote per user per post, no self-votes, five-tag cap, only the author accepts.
- **Domain modeling.** Weak: one flat `Question` class with everything inline. Solid: separate `User`, `Question`, `Answer` and a service facade. Strong: factors shared voting behavior into an abstract `Post` (Java v3, and Python's `stack_overflow.py` in all versions) so questions and answers inherit one implementation, and scopes comments correctly: Java v3 and Python v2 only.
- **Voting and reputation correctness.** Weak: a bare score counter with no record of who voted - Java v1/v2's `vote(int value)` works this way and cannot reject duplicate votes. Solid: a per-user vote map that rejects self-votes and repeat votes, applies +10/-2, and floors reputation at 1, as Python's tested family does from v1. Strong: also reverses the old delta on a vote change, ranks answers accepted-first, and states the reputation thresholds for privileged actions.
- **Search and ranking.** Weak: no search story. Solid: case-insensitive substring search over title and body (O(n) over questions) plus a tag-to-questions index for O(1) tag lookup. Strong: proposes an inverted index built at post time and prices the write-side cost.
- **Concurrency and communication.** Weak: never mentions races. Solid: names the lost-update race when two threads vote on the same post. Strong: points at the actual guards - per-post vote locks in Python v3, synchronized reputation updates in Java v3 - and explains what remains unprotected.

## Performance bands
- `1/5`: CRUD-only Q&A model with no vote identity, reputation rules, or acceptance ownership checks.
- `3/5`: working service with posts, tags, comments, basic votes, and search, but weak concurrency or vote-change handling.
- `5/5`: consistent content model with safe voting, reputation updates, accepted answers, indexed search paths, and clear ranking tradeoffs.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
