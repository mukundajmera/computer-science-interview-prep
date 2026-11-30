# Logging Framework - Interview Scoring Rubric

## Scoring Dimensions

| Dimension | Weight | Strong signal |
| :--- | :--- | :--- |
| **Hierarchy Management** | 20% | Correct implementation of dot-separated logger names, parent-child linking, and effective level inheritance. |
| **Concurrency & Async** | 30% | Correct usage of BlockingQueue, thread safety in Logger/Appender state, and safe producer-consumer background worker. |
| **Additivity Propagation** | 15% | Properly traverses parents to invoke appenders unless additivity flag halts it. |
| **Design Patterns** | 15% | Clear separation of concerns using Factory, Strategy (Appenders), and Chain of Responsibility. |
| **Graceful Shutdown** | 20% | Ensures no logs are dropped during application shutdown; background thread flushes pending events. |

## Performance Bands

- **Strong Hire:** Implements all core features flawlessly, including hierarchical loggers and level inheritance. Asynchronous processing is robust, properly handles thread safety, and includes a graceful shutdown mechanism. Can discuss Disruptor pattern or MDC.
- **Hire:** Implements the core hierarchy and async processing. May have minor bugs in additivity or shutdown sequence, but understands and can fix them when prompted.
- **Lean Hire:** Missing one or two features (e.g., additivity, or hierarchical parent linking is flat instead of tree-based). Asynchronous logging is somewhat naive but functionally works.
- **No Hire:** Synchronous I/O blocks worker threads significantly. Broken logger hierarchy inheritance. Significant memory leaks or thread safety issues (e.g., unsynchronized shared state leading to race conditions).

## Weak vs Strong per Dimension
- **Hierarchy:** weak answers flatten loggers into a map keyed by full name with copied levels; strong answers link parents and walk up on demand.
- **Concurrency & async:** weak answers synchronize the log method or use an unbounded queue; strong answers keep the hot path lock-free and state the full-queue policy.
- **Additivity:** weak answers duplicate events or skip ancestors; strong answers trace the walk and stop it cleanly at `additive=false`.
- **Patterns:** weak answers put formatting and I/O inside the logger; strong answers keep appender, formatter, and processor behind separate interfaces.
- **Shutdown:** weak answers kill the worker; strong answers stop intake, drain, and only then exit.

## Red Flags
- String concatenation evaluated before the level check on the hot path.
- An appender exception reaching application code.
- A queue with no bound and no policy.
- Parent links built by re-splitting the name on every log call.

## Mid-Interview Probes
- A log to `com.app.service` with appenders at two levels: trace every write and name the flag that stops the walk.
- The async queue fills during a burst: what happens to `logger.info()` latency, under which policy?
- A shutdown arrives with 500 queued events: what does the worker do, in what order?

## Anchoring a Score
Score the async pipeline on the full-queue policy and the drain sequence; those two details separate operated systems from sketched ones.

Rubric band thresholds are rubric artifacts that steer scoring conversations, not factual claims about the code.

## Beginner vs Staff
A beginner implements levels and a print statement. A Staff candidate holds three boundaries at once: cost (level check first), failure (appenders cannot crash the caller), and loss (bounded queue, drained shutdown), and can defend each as a deliberate contract.

## Cross-links
- [Problem](PROBLEM.md)
- [Design](DESIGN.md)
- [Pitfalls](PITFALLS.md)
Use the probes to separate candidates who ran a logging system from those who read one.
Weight the async dimension heaviest in practice; it carries the concurrency story.
