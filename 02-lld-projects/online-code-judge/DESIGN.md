# Design: Online Code Judge

## 1. Class Diagram

```mermaid
classDiagram
    class CodeJudge {
        -Map problems
        -Map submissions
        -SubmissionQueue queue
        -List workers
        +submit(Submission)
        +getVerdict(submissionId) Verdict
        +addProblem(Problem)
    }

    class Submission {
        -String id
        -String userId
        -String problemId
        -String code
        -Language language
        -Verdict verdict
        +updateVerdict(Verdict) boolean
    }

    class Problem {
        -String id
        -List~TestCase~ testCases
        -int timeLimitMs
        -int memoryLimitKb
    }

    class TestCase {
        -String input
        -String expectedOutput
    }
    
    class Verdict {
        <<enumeration>>
        PENDING
        RUNNING
        AC
        WA
        TLE
        MLE
        CE
    }

    class LanguageAdapter {
        <<interface>>
        +execute(code, input, timeLimit, memoryLimit) ExecutionResult
    }
    
    class FakePythonAdapter {
        +execute(code, input, timeLimit, memoryLimit) ExecutionResult
    }

    class FakeJavaAdapter {
        +execute(code, input, timeLimit, memoryLimit) ExecutionResult
    }
    
    CodeJudge o-- Submission
    CodeJudge o-- Problem
    Submission --> Verdict
    Problem o-- TestCase
    LanguageAdapter <|-- FakePythonAdapter
    LanguageAdapter <|-- FakeJavaAdapter
```

## 2. Component Design
- **CodeJudge**: The main facade class interacting with the client. Stores problems, submissions, and routes to a thread-safe queue.
- **LanguageAdapter**: A simulated execution interface. `FakePythonAdapter` and `FakeJavaAdapter` deterministically map known test strings to verdicts (AC, WA, TLE, MLE, CE).
- **Worker/Dispatcher**: Continuously polls the queue, fetches problem constraints, invokes `LanguageAdapter.execute`, and securely sets the terminal verdict exactly once, rejecting duplicate or delayed updates.

### How a submission moves
1. `submit` stores the submission by id and puts it on a queue (v3, Python and Java). In v1 and v2, in both languages, `submit` runs the judge in the caller's thread and there is no queue.
2. A worker takes it and moves the verdict from `PENDING` to `RUNNING`. If that update is refused because a final verdict exists, the worker stops.
3. A missing problem gives `CE`.
4. For each test case the fake runner returns an output, a time and a memory figure. The checks run in this order: error flag (`RE`), time (`TLE`), memory (`MLE`), output (`WA`). The first failure ends the run. If all pass, the verdict is `AC`.
5. `update_verdict` accepts a change only while the verdict is `PENDING` or `RUNNING` (v2 and v3). A later update is ignored, which is how the final verdict stays fixed. v1 only accepts a change from `PENDING`. The check is guarded by a lock in Python v3 and by a compare-and-set loop in Java v3, and has no guard in v2.

### Worked example
The numbers are illustrative. A problem has a 1,000 ms limit and a 65,536 KB limit. The fake runner reports 2,000 ms for code containing the text `TLE`, so that run is `TLE`. For code containing `MLE` it reports 1,000,000 KB, which is above 65,536 KB, so `MLE`. Otherwise it echoes the input, so a test with input `in` passes only if the expected output is `in`.

### Where the code differs from the text above
- The runners match substrings of the submitted code (`TLE`, `MLE`, `RE`, `WA`), in both languages. Code that merely contains the capital letters `RE` becomes `RE`, because that check comes before `WA`.
- The class diagram lists `FakePythonAdapter` and `FakeJavaAdapter`. Python v3 and Java v3 use one `FakeRunner` for every language. Python v2 has a `JavaRunner` that calls `PythonRunner`, and Java v2 returns `PythonRunner` for every language.
- The verdict list in the diagram has no `RE`, but the code defines it in v1, v2 and v3.
- The v1 judge compares no output.

### Failure handling
- A worker loop ignores exceptions (Python `except Exception: pass`, Java `catch (Exception e)` with a comment). If processing raises after the verdict became `RUNNING`, the submission stays `RUNNING`. In Python the queue's `task_done` call is skipped as well.
- Workers poll every 100 ms and `stop` waits for them (Python joins with a 2 second timeout).
- Nothing here runs user code. A real judge needs an external sandbox, as PROBLEM.md says.
