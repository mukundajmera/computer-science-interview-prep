# Meeting Room Scheduler - Interview Scoring Rubric

## Scoring rubric

| Dimension | Weight | Strong signal |
| --- | --- | --- |
| **Requirements Gathering** | 10% | Identifies constraints like interval mechanics `[start, end)` and concurrency. |
| **Entity Design** | 20% | Clean separation of `MeetingRoom`, `Meeting`, `Interval`, and `User`. |
| **Interval Math** | 20% | Correctly implements overlap logic `(s1 < e2 && s2 < e1)` without off-by-one errors. |
| **Concurrency & Thread Safety** | 30% | Protects room booking with fine-grained locking or synchronization. Avoids global locks. |
| **Extensibility (Patterns)** | 20% | Uses Strategy for allocation and Observer for notifications. |

## Performance bands
- **Strong Hire**: Implements thread-safe booking, correct interval overlap, and clean patterns within 45 mins.
- **Hire**: Working code with minor bugs in interval logic or sub-optimal locking (e.g., global lock).
- **No Hire**: Fails to prevent double booking or incorrect interval collision logic.

## Cross-links
- [Problem Description](PROBLEM.md)
- [Design Document](DESIGN.md)

## Weak vs Strong by Dimension
- **Requirements:** weak answers start coding rooms and meetings; strong answers pin the half-open interval convention and the concurrency requirement first.
- **Entity design:** weak answers put booking lists on the scheduler; strong answers put them on the room, because the room is the lock unit.
- **Interval math:** weak answers enumerate overlap cases; strong answers derive the single formula and test the boundary neighbors.
- **Concurrency:** weak answers synchronize the facade; strong answers make check-and-insert atomic per room and re-validate the strategy's hint under the lock.
- **Extensibility:** weak answers hardcode best-fit and email; strong answers name the Strategy and Observer seams and what each absorbs.

## Red Flags
- Any `<=` in the overlap test, or special-casing back-to-back meetings.
- A single global lock around `bookMeeting`.
- Notifications fired before the booking is recorded.
- The strategy's result used as the final availability verdict.

## Mid-Interview Probes
- "Two threads book the same room for the same slot: narrate both interleavings." The strong answer has the loser re-check under the lock and fail cleanly.
- "Why does the room, not the scheduler, own the booking list?" Because the lock boundary should match the contention boundary.
- "Add a cleaning buffer." One line: the room's blocked interval extends past the meeting's end.

## Anchoring a Score
Concurrency is the heaviest dimension for a reason: double-booking is the system's definition of broken. A candidate with correct interval math and a global lock sits at Hire; the per-room atomic check-and-insert is what moves them to Strong Hire.

## Evidence to Ask For
- The exact overlap expression and the two boundary tests that pin it.
- The lock acquisition point relative to the availability check; "before" is the only passing answer.
- Where notifications fire in the booking sequence.

## Common Borderline Calls
- Correct per-room locking but notifications inside the lock: works, but a slow listener serializes bookings; note it as a Hire/Strong-Hire separator.
- Strategy pattern present but unused by the booking path: pattern-name-dropping earns nothing; the seam must carry the call.

Rubric weights and bands are rubric artifacts that steer the evaluation conversation, not factual claims about the code.

## Beginner vs Staff
A beginner scores points on entity design and interval math. A Staff candidate banks the concurrency dimension early with one sentence, "check and insert are atomic per room," and spends the saved time on the failure traces.
