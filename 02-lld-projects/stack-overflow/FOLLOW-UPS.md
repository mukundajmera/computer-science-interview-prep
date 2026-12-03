# Stack Overflow - Follow-Up Questions

## Follow-up questions
1. How would you make voting idempotent when the same user clicks upvote twice?
2. What reputation changes occur when a user switches from upvote to downvote?
3. How would you prevent two concurrent accept-answer requests from leaving two accepted answers?
4. How would you index tags and keywords while keeping post writes simple?
5. How would you rank answers using score, acceptance, age, and author reputation?

### Strong-answer outlines
1. **Idempotent voting**: keep one `Vote` per user id on each post (`Map<String, Vote>` in Java v3, a dict in Python). A repeat vote with the same type is rejected, so a double-click is a no-op. Trade-off to name: one object per vote costs more memory than a bare counter but is the only way to detect duplicates.
2. **Upvote to downvote**: reverse the old effect first - subtract the old vote value from the cached score and undo the author's old reputation delta - then apply the new one. The score moves by 2 and the author's net swing is 12 points before the reputation floor (+10 removed, -2 applied). Trade-off: this requires retaining each voter's previous vote type.
3. **Concurrent accept-answer**: Java v3's service rejects a caller who is not the question author; Java v1/v2 and all Python versions perform no caller check. the swap that unsets the previously accepted answer before flagging the new one exists only in Java v3 and Python (all versions) - Java v1/v2's `Answer.accept()` just sets the flag, so two sequential accepts leave two accepted answers there. Even where the swap exists it is check-then-set with no lock (Python v3's post lock covers votes, not accepts), so two racing accepts can flag two answers. Trade-off to name: last-write-wins is simple; rejecting a re-accept once one exists is stricter but surprises users who change their minds.
4. **Tag and keyword indexing**: maintain a tag-to-questions index at post time (Python v3's `_tag_questions` - v1/v2 use the `tags` dict of sets - and Java v3's `Tag` objects), which makes tag search O(1) while writes stay a constant-time map update. Keyword search is a case-insensitive substring scan, O(n) over questions; the upgrade path is an inverted index from word to question ids, trading write time and memory for query speed.
5. **Answer ranking**: the implementations sort accepted-first, then by score descending (`getSortedAnswers` in Java v3, `get_ranked_answers` in Python v3 only). Extending to age or author reputation means adding comparator keys; sorting on read is O(k log k) for k answers, fine until a question accumulates thousands of answers, at which point you precompute a rank score on each vote.

## Variants and extensions
1. Close and reopen workflows with reputation thresholds.
2. Badge awards through observer-style reputation events.
3. Moderation queues for flagged posts and comments.
4. Search relevance with tag filters and full-text ranking.

## Interviewer probes to prepare
- "What key enforces one vote per user per post?"
- "Who is allowed to accept an answer?"
- "Where should reputation policy live?"

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Common pitfalls](./PITFALLS.md)
