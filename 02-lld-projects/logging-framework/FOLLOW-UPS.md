# Logging Framework - Follow-Up Questions

## Follow-up questions
1. **How would you implement Mapped Diagnostic Context (MDC)?**
   - Use `ThreadLocal` storage to keep a map of contextual data (e.g., request ID, user ID). The `LogEvent` captures a copy of this map at creation time so it can be formatted appropriately, even if processed asynchronously by a different thread.
   - *Expected direction:* the copy-at-creation detail is the whole answer; reading the `ThreadLocal` in the worker thread would see the wrong request's context.

2. **How would you handle logging failures (e.g., disk full)?**
   - Introduce an internal error reporting mechanism or fallback appender (like standard error). The application itself should not crash due to an `IOException` in an appender.
   - *Expected direction:* appender exceptions are caught at the dispatch boundary and counted or redirected; the NFR says logging must never crash the application.

## Variants and extensions
- **Rolling File Appender:** Implement an appender that writes to a file and rotates the file based on size (e.g., > 10MB) or time (e.g., daily).
  - *Expected direction:* rotation is a rename plus a fresh file, serialized inside the appender; in-flight events finish on the old file descriptor.
- **Zero-Allocation Logging:** For ultra-low latency systems, avoid creating new `LogEvent` objects. Use an LMAX Disruptor ring buffer where events are pre-allocated and updated in place, requiring a garbage-free path.
  - *Expected direction:* pre-allocation trades immutability for GC pressure; the trade is only worth it where allocation rate is measurable.

## Interviewer probes to prepare
- "What happens to the latency of `logger.info()` if the asynchronous queue is entirely full?"
  - *Direction:* the configured policy decides: block means the caller pays the consumer's speed, drop means the caller stays fast and loses the event. Name both and the default.
- "If `com.app` has a FileAppender and `com.app.service` has a ConsoleAppender, how many times is a log printed, and where, when logging to `com.app.service`?"
  - *Direction:* twice with default additivity: console from the logger itself, file from the ancestor; setting `additive=false` on `com.app.service` stops the walk.
- "How do you ensure thread safety when modifying the `Logger`'s level at runtime?"
  - *Direction:* a volatile level reference for reads, and copy-on-write for appender lists, so the log path never takes a lock.

## Mid vs Senior vs Staff
- **Mid** probes mechanics: MDC, rolling files, the additivity trace.
- **Senior** probes failure: full-queue policy, appender exceptions, reconfiguration races.
- **Staff** probes cost: zero-allocation paths, per-call complexity of the two tree walks, and when sync beats async.

## Beginner vs Staff
A beginner writes a logger with a level and a print. A Staff candidate separates the whether (level walk) from the where (additivity walk), keeps the hot path lock-free, and can defend the full-queue policy as a deliberate reliability choice.

## Cross-links
- [Design](DESIGN.md)
- [Pitfalls](PITFALLS.md)

## How to Run the Discussion
- Answer the MDC question with the copy-at-creation detail first; everything else is decoration.
- Keep the rolling-appender answer inside the appender boundary; rotation must not leak into the worker loop.

## Signals Interviewers Listen For
- The two walks (level vs additivity) kept conceptually separate.
- A stated default for the full-queue policy.
- Appender failure contained at the dispatch boundary.
- Disruptor-style zero allocation framed as a measured trade, not a reflex.
Depth on one question beats naming every extension.
The additivity probe is the most-asked question; rehearse the trace.
Keep each extension behind the appender interface; the core never changes shape.
