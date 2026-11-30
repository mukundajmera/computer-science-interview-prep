# Logging Framework - Approach

## Entity Identification
The core of the system revolves around `Logger` instances created by a `LoggerFactory`. Each `Logger` contains an explicit `LogLevel` (or inherits it) and a list of `Appender`s. The `Appender` relies on a `Formatter` to turn a `LogEvent` into a final string or payload.

## Logger Hierarchy Tree & Level Inheritance
Loggers are typically identified by dot-separated names (e.g., `com.app.service`). This naturally forms a tree structure where `com` is the parent of `com.app`, which is the parent of `com.app.service`.
When a logger's level is queried, the system checks the logger itself; if unset, it traverses up the tree to find the nearest ancestor with an explicitly set level. The `root` logger always has a default level (e.g., `INFO`).
- The traversal is read-only and runs on every log call, so it must stay cheap: parent references, not string splitting per call.

## Appender Additivity Propagation
By default, log events are passed not only to the current logger's appenders but also to the appenders of all its ancestors. This is known as additivity. The traversal stops if a logger sets its `additivity` flag to false.
- Additivity and level inheritance are separate walks up the same tree: one decides whether to log, the other decides where.

## Synchronous vs Asynchronous Logging
- **Synchronous Logging:** The thread making the log call executes the appender logic (e.g., disk I/O, network call). This blocks the application thread, potentially reducing throughput.
- **Asynchronous Logging:** The application thread places the `LogEvent` into a thread-safe queue (or ring buffer) and returns immediately. A separate background worker thread (or pool of threads) consumes events from the queue and dispatches them to the appenders.

## Ring Buffer / Producer-Consumer Model
For the asynchronous processor, a bounded blocking queue (acting as a basic ring buffer pattern) is used.
- **Producer:** Application threads generating logs.
- **Consumer:** A dedicated logging thread continuously taking events from the queue and writing them out.
- **Graceful Shutdown:** During shutdown, the processor must be signaled to stop accepting new logs and to flush all pending logs before terminating.
- **Full-Queue Policy:** The contract names the two acceptable behaviors, block or drop; which one applies must be a configuration, not an accident.

## Key Decisions
| Decision | Choice | Why |
| --- | --- | --- |
| Level storage | Nullable per logger, resolved by walking up | Inheritance falls out of the tree with no copied state. |
| Appender lists | Copy-on-write | Reads on the hot path never lock; reconfiguration swaps the list. |
| Async handoff | Bounded blocking queue | Producers stay fast; a full queue applies a stated policy. |
| Shutdown | Stop flag plus queue drain | The last seconds of logs survive application exit. |

## Time-Boxed Plan (45 minutes)
- **0-10m:** Entities, the hierarchy tree, and the two walks (level, additivity).
- **10-25m:** `Logger`, `LoggerFactory`, `LogEvent`, `Appender`, `Formatter`; synchronous path working.
- **25-35m:** `AsyncLogProcessor` with the bounded queue and worker loop.
- **35-45m:** Shutdown flush, full-queue policy, and reconfiguration thread-safety.

## Risks to Name Early
- String interpolation before the level check turns disabled logging into real CPU cost.
- Unbounded queues convert a slow appender into an OOM; bound the queue and say so.

## Assumptions to State
- Standard library only; the point is to rebuild the Log4j mental model, not to import it.
- In-memory demonstration; file and network appenders are sketched behind the same interface.
- Dynamic configuration reload is explicitly out of scope for the core version.
Anchor every claim to a named entity from the problem's entity list.
The full-queue policy is a decision to make aloud, not a detail to improvise.
