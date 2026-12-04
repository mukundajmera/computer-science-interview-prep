# Stack Overflow

## Problem Statement

Design a Q&A platform similar to Stack Overflow where users can ask questions, post answers, vote on content, and build reputation through participation.

---

## Functional Requirements

1. **Post Question**: Users can ask questions with title, body, and tags
2. **Post Answer**: Users can answer questions
3. **Voting**: Upvote/downvote questions and answers
4. **Accept Answer**: Question author can accept best answer
5. **Comments**: Add comments on questions and answers
6. **Tags**: Categorize questions with tags
7. **Reputation System**: Track user reputation based on activity
8. **Search**: Find questions by keywords or tags

---

## Non-Functional Requirements

1. **Scalability**: Handle millions of questions and answers
2. **Performance**: Fast search and retrieval
3. **Concurrency**: Handle simultaneous votes safely
4. **Consistency**: Accurate reputation calculations
5. **Availability**: High uptime for read operations

---

## Constraints & Assumptions

- Users must have minimum reputation to perform certain actions
- One vote per user per post (can change vote)
- Question author cannot vote on own question
- Answer author cannot vote on own answer
- Maximum 5 tags per question
- Reputation change: +10 for upvote, -2 for downvote
- Accepting an answer awards +15 reputation to the answer author
- Reputation never drops below 1
- Only the question author can accept an answer
- Re-voting the same way is a no-op; switching a vote reverses the old effect before applying the new one
- Tag names are case-insensitive and stored lowercase
- A closed question does not accept new answers
- All state is in-memory for this exercise; persistence and moderation tooling are out of scope

---

## Example Scenarios

### Scenario 1: Vote change reverses reputation
Bob's answer sits at score 0 and Bob has 1 reputation. Charlie upvotes it: the answer's score becomes 1 and Bob moves to 11 reputation (+10). Charlie then switches to a downvote: the score drops by 2 (from 1 to -1) and Bob loses the 10 he gained plus 2 more, landing at 1 because reputation is floored at 1.

### Scenario 2: Accepting a different answer
Alice's question has two answers. She accepts Bob's, giving Bob +15 reputation. Diana then posts a stronger answer and Alice accepts that instead: Bob's answer loses its accepted flag, Diana's answer becomes the single accepted answer, and Diana receives +15.

### Scenario 3: Tag limit and lookup
Alice asks a question with tags "java", "jvm", "gc", "memory", "tuning" and tries to add a sixth tag "performance". In Java v3 and in Python, the question keeps only the first five tags; Java v1/v2 have no cap. Tag search exists in Java v3 and Python (matched case-insensitively, so "JAVA" finds the question); Java v1/v2 offer only keyword search. The cap's enforcement also differs: Java v3's service indexes the question under the sixth tag even though the question drops it, Python v1/v2 index every tag the same way, and only Python v3 skips indexing a tag the question refuses.

---

## Sample Interactions

```text
1. Alice asks question about "Java memory management"
2. Bob answers the question with detailed explanation
3. Charlie upvotes Bob's answer (+10 rep for Bob)
4. Diana also upvotes and adds a comment
5. Alice accepts Bob's answer (+15 rep for Bob)
6. Eve downvotes Charlie's competing answer (-2 rep for Charlie)
7. Alice searches for questions with tag "java"
```

---

## Entities to Identify

| Entity | Responsibility |
|--------|---------------|
| User | Profile, reputation, questions, answers |
| Question | Title, body, tags, votes, answers |
| Answer | Body, votes, acceptance status |
| Comment | Text on question or answer |
| Vote | User's vote on a post |
| Tag | Category for questions |
| StackOverflowService | Main operations facade |

---

## Version Roadmap

| Version | Features |
|---------|----------|
| v1-basic | Users, questions, answers, basic voting |
| v2-extended | Comments, tags, reputation, search |
| v3-optimized | Thread-safe voting, answer ranking |
