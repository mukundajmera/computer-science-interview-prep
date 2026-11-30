# Logging Framework - Code Walkthrough

## 1. LogLevel and LogEvent
`LogLevel` is implemented as an Enum with relative integer values to easily compare severities (e.g., `DEBUG` < `INFO`).
`LogEvent` is an immutable value object capturing the context of the log message: the logger name, the level, the actual message, the current timestamp, and the name of the thread that generated the log.
- Immutability matters twice here: the event crosses from the application thread to the worker thread, so any mutable field would be a data race.

## 2. Logger
The `Logger` class is the central component.
- **Level Checking:** The `getEffectiveLevel()` method climbs the tree using the `parent` reference until it finds a non-null level. If the current event's level is lower than the effective level, the log is ignored.
- **Additivity:** When an event is logged, it is dispatched to all `appenders` attached to the current logger. If `additive` is true, it recursively dispatches to the parent's appenders.
- Runtime level changes ride on a volatile reference, so a reconfiguration is visible to other threads without locking the log path.

## 3. LoggerFactory
The `LoggerFactory` manages the tree structure. It maintains a singleton `Map` of logger names to `Logger` instances. When `getLogger("com.myapp.service")` is called, it ensures that `com`, `com.myapp`, and `com.myapp.service` loggers are created and properly linked with parent-child relationships. The `root` logger is the ultimate parent of all loggers.

## 4. Appenders
The `Appender` interface exposes an `append(LogEvent)` method.
- `ConsoleAppender`: Synchronously writes the formatted event to standard output.
- `InMemoryAppender`: Stores logs in a thread-safe list, primarily used for testing and validation.
- A `FileAppender` follows the same interface; the pattern layout lives in the shared `Formatter`, not per appender.

## 5. AsyncLogProcessor
The `AsyncLogProcessor` isolates disk I/O or network calls from the main application threads.
- It maintains a `BlockingQueue` of wrapper objects containing the `LogEvent` and its target `Appender`s.
- A background worker thread loops, reading from the queue and calling `append()` on the respective appenders.
- **Graceful Shutdown:** The `stop()` method sets a volatile flag and interrupts the thread (or poisons the queue), allowing it to flush the remaining queue elements before terminating to prevent log loss on application exit.

## One Log Statement, End to End
1. `logger.info("msg")` asks `getEffectiveLevel()` whether INFO is enabled.
2. Enabled: an immutable `LogEvent` is created with timestamp and thread name.
3. Synchronous mode dispatches straight to this logger's appenders, then up the additivity chain.
4. Async mode enqueues the event with its resolved appender targets and returns.
5. The worker drains the queue, formats, and appends; on `stop()`, the queue empties fully before the thread dies.

## Correctness Invariants
- The level check always precedes event creation, so disabled logging costs one comparison.
- Appender dispatch never mutates the event; formatting is a pure function of it.
- The queue has a bound and a stated full policy; logging errors degrade to dropped logs, never to application crashes.

## Reading Order for the Code
1. `LogLevel` and `LogEvent` to fix the vocabulary.
2. `Logger.log` for the two tree walks.
3. `LoggerFactory.getLogger` for tree construction.
4. `AsyncLogProcessor` for the producer-consumer handoff and shutdown.

## What to Point at in the Room
- The early level check: one comparison guards all downstream cost.
- The volatile level and copy-on-write appender list: reconfiguration without hot-path locks.
- The drain-on-stop loop: where graceful shutdown actually lives.
