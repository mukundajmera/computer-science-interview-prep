# Grading Rubric: Streaming Token Aggregator

*Note: This rubric applies to the core implementation. Optional extensions are handled in follow-ups.*
Assess candidates based on their handling of concurrency, memory management, and edge cases inherent in streaming data to unpredictable clients.

## 1. Concurrency & Synchronization (40%)
- **Excellent:** Correctly uses `threading.RLock()` and condition variables (`wait`/`notify_all`). Handles spurious wakeups by wrapping the `wait()` call in a `while self._size == 0 and not self._closed:` loop checking the `size` condition. Safely releases locks before yielding chunks (`yield chunk.text` outside `with self._lock:`) to prevent deadlocks with the HTTP framework.
- **Adequate:** Uses locks for thread safety but might use sleep/polling (`time.sleep()`) instead of condition variables, resulting in higher latency or CPU burn.
- **Poor:** Fails to use locks, leading to race conditions on the `_head`/`_tail` pointers, or holds the lock while blocked on network I/O (`yield` inside the lock).

## 2. Memory & Buffer Management (30%)
- **Excellent:** Implements a fixed-size ring buffer (`self._buffer = [None] * self._max_size`) to achieve a zero-allocation profile during the hot path. Correctly uses modulo arithmetic (`(self._tail + 1) % self._max_size`) for index wrapping. Invariants like `self._size <= self._max_size` are strictly maintained.
- **Adequate:** Uses dynamic collections (like a standard List or unbounded Queue) but implements explicit caps and truncations.
- **Poor:** Allows unbounded buffer growth, risking Out-Of-Memory (OOM) errors if the client connection stalls.

## 3. Backpressure Policy (15%)
- **Excellent:** Explicitly defines and implements a backpressure strategy (e.g., dropping the oldest token). Defends the choice as protecting the expensive LLM producer from slow consumer clients. When `self._size == self._max_size`, correctly overwrites the oldest data, increments `_dropped`, and advances `_head`.
- **Adequate:** Fails on buffer full (e.g., raises an Exception), terminating the stream but protecting the server.
- **Poor:** Blocks the producer thread indefinitely waiting for the client to read, creating severe vulnerability to stalling/Slowloris attacks.

## 4. Timeout Budgeting (15%)
- **Excellent:** Calculates an absolute deadline (`time.monotonic() + timeout_sec`) *before* the wait loop, recalculating the `time_left = deadline - time.monotonic()` for each iteration to handle spurious wakeups without exceeding the total budget.
- **Adequate:** Applies a static timeout to individual `wait()` calls, meaning multiple wakeups could cause the total wait time to exceed the intended limit.
- **Poor:** Blocks indefinitely (`wait()` with no timeout) causing permanent thread leaks if the producer hangs.

## Weak vs strong across dimensions

- The concurrency dimension dominates (40%) because every other guarantee depends on it: a candidate who nails buffer management but races on `_head`/`_tail` has built nothing.
- Strong candidates volunteer the `yield` outside the lock; weak ones discover the deadlock only when asked about the HTTP framework thread.
- Strong memory answers name the invariant (`_size <= _max_size`) and where it is maintained; weak answers describe the buffer shape without invariants.

## Red flags

- `time.sleep()` polling instead of condition variables.
- Lock held across a network `yield`.
- Unbounded buffer with no drop policy.
- `wait()` without a timeout and no deadline math.

## Probes that separate bands

- "The client stalls for ten minutes. Walk the buffer, the producer, and the drop counter."
- "Why `while` around `wait()` instead of `if`?" (spurious wakeups.)
- "Your timeout is per-iteration. How long can the total wait actually be?" (unbounded; deadline must be absolute.)

## Borderline calls

- Correct locking with sleep-polling sits between Adequate and Excellent on concurrency; latency and CPU cost are the deciding argument.
- Drop-oldest implemented but not defended as a policy choice earns Adequate on backpressure, not Excellent.

## Evidence to ask for

- The condition-variable wait loop and its predicate.
- The ring-buffer index arithmetic and the `_dropped` counter.
- The deadline computation and where `time_left` is recalculated.

*Note: dimension weights in this rubric are grading artifacts for interview calibration, not measurements of any production system.*
