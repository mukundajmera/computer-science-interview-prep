# Task Planner - Interview Scoring Rubric

## Scoring Dimensions

| Dimension | Weight | Strong signal |
| --- | --- | --- |
| Object-Oriented Design | 30% | Correctly uses polymorphism and abstraction for task types. Understands composite pattern for hierarchical tasks. |
| Business Logic Integrity | 30% | Enforces single active sprint. Prevents completing stories with open subtasks. |
| Code Quality | 20% | Clean code, proper naming, modular structure. Uses enums for statuses. |
| Testability | 20% | Core logic (state transitions, active sprint guard) is highly unit testable without mocking the whole system. |

## Performance Bands
- **Strong Hire**: Implements all constraints flawlessly, elegant Composite pattern, handles edge cases around sprint rollover.
- **Hire**: Completes basic state transitions and nested subtasks checks, but code might be slightly monolithic.
- **No Hire**: Fails on hard failure gates.

## Hard Failure Gates
- Allowing multiple ACTIVE sprints at the same time.
- Allowing a Story to be marked DONE while it has OPEN subtasks.

## Weak vs Strong per Dimension
- **OO design:** weak answers use a type string and parentId; strong answers show the composite with the completion rule living on `Story`.
- **Business logic:** weak answers enforce the gates in UI-shaped code or comments; strong answers make both gates atomic checks in the service.
- **Code quality:** weak answers compare status strings; strong answers use enums and transition tables.
- **Testability:** weak answers need the whole service to test a transition; strong answers test the guard and the composite in isolation.

## Red Flags
- A delayed flag stored on the task.
- A start-sprint check split into separate read and write steps.
- Rollover hardcoded to one destination with no policy seam.
- Subtasks creatable under Bugs or Features without addressing the stated scope.

## Mid-Interview Probes
- Two users start sprints at the same moment: which line decides the winner?
- A story with three subtasks, two DONE: what does the completion call return, and where is that checked?
- A task rolls over three sprints running: what does your system do by default, and where would a policy live?

## Anchoring a Score
Score the two hard gates on their atomicity and placement; everything else is craftsmanship around them.

Rubric band thresholds are rubric artifacts that steer scoring conversations, not factual claims about the code.

## Beginner vs Staff
A beginner models the nouns and stops. A Staff candidate models the rules: each invariant has one home, one atomic check, and one test, and the extension story never asks an existing class to change.

## Cross-links
- [Problem](PROBLEM.md)
- [Design](DESIGN.md)
Use the probes to separate pattern-naming from invariant-keeping.
Weight the two hard gates above every dimension; a gate failure ends the round.
Score behavior under concurrency, not diagrams on the board.
