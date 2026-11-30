# Logging Framework - Common Pitfalls

## 1. String Interpolation Before Level Check
- **Signal:** Passing expensive string concatenations or method calls directly to log methods (e.g., `logger.debug("Data: " + serialize(largeObject))`).
- **Root Cause:** The expression is evaluated before the logging framework decides if the `DEBUG` level is enabled.
- **Mitigation:** Use parameterized logging (e.g., `logger.debug("Data: {}", largeObject)`) or explicitly check the level first (`if (logger.isDebugEnabled()) { ... }`).
- **Validation:** Check CPU profiling during high-traffic trace-level operations.

## 2. Deadlock During Logger Reconfiguration
- **Signal:** Application threads freeze when logging configuration is dynamically reloaded.
- **Root Cause:** Acquiring multiple locks in different orders when updating appender lists or levels across the logger hierarchy.
- **Mitigation:** Use concurrent data structures (e.g., `CopyOnWriteArrayList` for appenders, volatile references for levels) to avoid holding explicit locks during standard logging operations.

## 3. Unbounded Queue Causing OOM
- **Signal:** OutOfMemoryError during traffic spikes.
- **Root Cause:** The async logging queue is unbounded, and producers are much faster than the slow I/O consumer thread.
- **Mitigation:** Use a bounded blocking queue with a defined policy for when the queue is full (e.g., drop latest, drop oldest, or block producer temporarily).
- **Validation:** Stress test logging with a high concurrency load and measure memory usage.

## 4. Missing Graceful Shutdown
- **Signal:** Logs from the last few seconds of application life are lost.
- **Root Cause:** Background threads are marked as daemon threads or forcefully killed without flushing the queue.
- **Mitigation:** Register JVM shutdown hooks or expose an explicit `stop()` method that flushes the remaining queue before allowing the thread to die.

## 5. Additivity Double-Writes
- **Signal:** The same line appears twice in the same destination.
- **Root Cause:** The logger and its ancestor share an appender, and the additive walk visits both without deduplication.
- **Mitigation:** Document that additivity propagates the event to each attached appender once per logger, and set `additive=false` where a subtree owns its output.
- **Validation:** The classic probe (`com.app` file, `com.app.service` console) prints exactly twice to two places, never twice to one.

## 6. Appender Exceptions Crashing the Caller
- **Signal:** A full disk or closed file kills the business thread mid-request.
- **Root Cause:** `append()` throws are allowed to propagate through `logger.info()` into application code.
- **Mitigation:** Catch at the dispatch boundary; report to an internal fallback and keep the application alive, as the reliability NFR requires.
- **Validation:** An appender that always throws leaves the application responsive and the failure visible internally.

## Pattern Across the Six
Every pitfall is a boundary leak: cost leaking past the level check, failure leaking past the dispatch boundary, or duplication leaking past the additivity walk. The framework exists to hold those boundaries.

## Rehearsal Traces
- A burst filling the queue under each policy: block, drop latest, drop oldest.
- Two threads reconfiguring while a third logs: no lost events, no deadlock.
- A crash-free `stop()` with a half-full queue: every pending event lands.
Six pitfalls, one theme: boundaries hold or the framework is broken.
Lead with pitfall 1; it is the cheapest bug and the most common.
Each mitigation maps to a component that exists in the design.
A pitfall volunteered unprompted outweighs one answered well.
Rehearse the double-write trace; it hides in plain sight.
