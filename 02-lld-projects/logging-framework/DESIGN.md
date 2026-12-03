# Logging Framework - Design

## System Architecture
The application retrieves a `Logger` from the `LoggerFactory`. When a logging method (e.g., `info()`) is called, the logger checks if the event's level is enabled. If it is, a `LogEvent` is created and either sent directly to the `Appender`s (synchronous) or added to an `AsyncLogProcessor` queue (asynchronous).

### Level lookup and additivity

In the Python v1 code (the Java v1 `Logger` does the same), `get_effective_level` walks from the logger to its parents and returns the first level that is set, falling back to INFO if none is. For `com.app.db`, the factory creates the parent `com.app` and then `com`, with `root` at the top, by cutting the name at the last dot. When an event is dispatched, the appender list is collected from the logger and each parent, and the walk stops at the first logger whose `additive` flag is false.

### Worked example (illustrative)

Root has level INFO and a console appender. `com.app` has no level and an in-memory appender. `com.app.db.warn(...)` is enabled because the effective level is INFO, and WARN is above it. The event goes to the appenders of `com.app.db` (none), `com.app` (in-memory) and root (console). If `com.app` had `additive = false`, root's console would be skipped.

### Async pipeline and failure handling

In Python v1 and Java v1 the factory gives every logger the same `AsyncLogProcessor` with a queue of 10,000 tasks. In Python v1 `submit` waits up to 1 second for room and then drops the event (Java v1 differs, see below). The worker catches an exception from any appender, prints it, and carries on, so one bad appender does not stop the rest. `stop` clears the running flag and joins the worker for up to 5 seconds (5000 ms in Java) so queued events drain.

The v3 processor, in both languages, adds a batch size (default 100): after taking one task the worker pulls more (`get_nowait` in Python) until it has a batch, then appends them in order. This reduces wake-ups when many threads log at once.

### Where Java differs

The Java v1 `AsyncLogProcessor` calls `queue.put`, which waits until there is room, while Python v1 and the Java v3 processor give up after 1 second. A full queue therefore stalls the caller in Java v1 and drops an event in the other two, which is the "block or drop" choice named in the problem statement.

## Class Diagram

```mermaid
classDiagram
    class LoggerFactory {
        - Map loggers
        - Logger rootLogger
        + getLogger(String name)
    }
    
    class Logger {
        - String name
        - LogLevel level
        - Logger parent
        - List Appender appenders
        - boolean additive
        + info(String msg)
        + debug(String msg)
        - log(LogLevel level, String msg)
        + getEffectiveLevel()
    }
    
    class LogEvent {
        - String loggerName
        - LogLevel level
        - String message
        - long timestamp
        - String threadName
    }
    
    class LogLevel {
        <<enumeration>>
        TRACE, DEBUG, INFO, WARN, ERROR, FATAL
    }
    
    class Appender {
        <<interface>>
        + append(LogEvent event)
    }
    
    class ConsoleAppender {
        + append(LogEvent event)
    }
    
    class InMemoryAppender {
        - List logs
        + append(LogEvent event)
    }
    
    class AsyncLogProcessor {
        - BlockingQueue queue
        - Thread worker
        + submit(LogEvent event, List appenders)
        + stop()
    }
    
    LoggerFactory --> Logger : manages
    Logger --> Logger : parent
    Logger --> LogLevel
    Logger --> Appender
    Logger ..> LogEvent : creates
    ConsoleAppender ..|> Appender
    InMemoryAppender ..|> Appender
    AsyncLogProcessor --> LogEvent : processes
```

## Sequence Diagram: Async Logging Pipeline

```mermaid
sequenceDiagram
    participant App as Application Thread
    participant L as Logger
    participant ALP as AsyncLogProcessor
    participant Q as BlockingQueue
    participant WT as Worker Thread
    participant A as Appender

    App->>L: info("User login")
    L->>L: check getEffectiveLevel()
    L->>L: create LogEvent
    L->>ALP: submit(event, appenders)
    ALP->>Q: put(event)
    ALP-->>L: return
    L-->>App: return
    
    WT->>Q: take()
    Q-->>WT: return event
    WT->>A: append(event)
```

## Design Patterns Used
- **Chain of Responsibility:** Hierarchy tree for level inheritance and appender additivity.
- **Factory:** `LoggerFactory` to create and manage logger singletons per name.
- **Strategy:** `Appender` interface allows plugging in different logging destinations.
- **Producer-Consumer:** Used in `AsyncLogProcessor`.

## Cross-links
- [Problem Statement](PROBLEM.md)
- [Approach](APPROACH.md)
