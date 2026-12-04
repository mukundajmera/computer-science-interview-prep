# Stack Overflow - Common Pitfalls

## Common pitfalls
1. Storing only a score count and losing which user cast each vote.
2. Updating reputation without considering self-votes, vote changes, or accepted-answer bonuses.
3. Letting any user accept any answer instead of restricting acceptance to the question author.
4. Treating questions and answers as unrelated classes instead of sharing common post behavior.
5. Making search scan every question even though the design calls out tag and keyword lookup.
6. Awarding the +15 accepted-answer bonus without clearing a previously accepted answer. Candidates notice when a question shows two "accepted" answers; the fix is the swap in `acceptAnswer` - unset the old answer's flag, then set the new one (Java v3 and Python both do this).
7. Letting reputation sink to zero or below. Candidates copy the deltas and forget the floor. Java v3 and every Python version clamp with `max(1, reputation + delta)`; Java v1/v2 have no floor at all - `User.addReputation` is a plain addition starting from 0, so a downvote takes a new user negative there.
8. Rejecting a vote change instead of reversing it. When a voter switches from upvote to downvote, the score must move by 2 and the author's reputation must lose the old +10 before taking the -2. Treating the change as an error leaves the voter stuck with a stale vote.
9. Quoting one version's numbers as if they were universal. Java v1/v2 award value x 5 for question votes but value x 10 for answer votes (with no reputation floor), while Java v3 and Python's tested family use +10/-2 with a floor of 1; check the version and the post type under discussion before stating a delta.
10. Forgetting the small product rules: the five-tag cap, case-insensitive lowercase tags, and (Python v3) refusing new answers on a closed question. Each is a one-line check, and interviewers ask about them directly.

## Why these fail interviews
- They break core product rules under ordinary user actions.
- They make vote idempotency and reputation repair difficult.
- They miss the main extensibility point: common post behavior with specialized question and answer rules.

## Mitigations
- Store votes by user id per post so duplicate votes and vote changes are explicit.
- Centralize reputation deltas in the service or a dedicated policy.
- Use an abstract `Post` for shared vote/comment behavior.
- Keep tag indexes and ranking data separate from post mutation logic.
- Floor reputation at 1 so early downvotes cannot push a new user negative.
- Reverse the previous score and reputation delta when a vote changes direction.
- Name the exact version whose numbers you are quoting before stating a delta.

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Scoring rubric](./RUBRIC.md)
- [Code walkthrough](./CODE-WALKTHROUGH.md)
