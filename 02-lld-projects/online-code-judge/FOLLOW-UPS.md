# Follow-Ups: Online Code Judge (Optional Staff Follow-Ups)

1. **How would you distribute the workers across multiple machines?**
   - **Answer**: I would replace the in-memory queue with a message broker like Kafka or RabbitMQ. Workers on different machines would consume from this distributed queue, process the code, and write the verdict to a distributed database (like DynamoDB or PostgreSQL) and emit an event.
   - *Expected direction:* the producer-consumer shape survives intact; only the queue and the verdict store move across the network. The API keeps returning an acceptance immediately.

2. **How do you handle a malicious user submitting an infinite loop or resource exhaustion attack?**
   - **Answer**: Standard library execution timeouts are not a security sandbox. We must document a separately approved VM/container boundary (e.g., Docker, Firecracker microVMs) with strict filesystem, network, CPU, memory, output, and process controls. The orchestrator forcefully terminates processes exceeding constraints, yielding a `TLE` or `MLE` verdict.
   - *Expected direction:* name the boundary honestly: timeouts are a simulation convenience, isolation is a separate, approved mechanism, and conflating the two is the dangerous version of this answer.

3. **How would you scale to handle peak coding contest traffic?**
   - **Answer**: Implement auto-scaling for the worker nodes based on queue depth. The API layer would simply accept the submission and return a 202 Accepted, placing it on a Kafka topic, ensuring the web servers don't get bogged down by execution loads.
   - *Expected direction:* queue depth is the scaling signal because it directly measures work waiting; web tier and worker tier scale independently on opposite sides of the queue.

4. **How do you support custom per-problem time and memory limits?**
   - *Answer*: The limits travel with the `Problem` definition (the example use case passes `time_limit_ms` and `memory_limit_kb` to `add_problem`). The fake adapter receives them with each submission and reports `TLE`/`MLE` against those values, so a new problem needs no engine changes.
   - *Expected direction:* limits are data on the problem, not constants in the judge; that is what makes the engine problem-agnostic.

5. **How would you handle a verdict callback arriving twice or out of order?**
   - *Answer*: Verdicts are immutable once terminal (per the requirements). The engine ignores duplicate or late callbacks for a submission already in a terminal state, so `AC` can never be overwritten by a stale `WA`.
   - *Expected direction:* the state machine (pending, running, terminal) is the guard; idempotency lives in the terminal check, not in the transport.

6. **How do you rank users on a contest leaderboard in near real time?**
   - *Answer*: On each terminal verdict, update a per-contest score keyed by user (accepted count, then penalty time). A sorted-set structure gives O(log n) updates and O(log n) rank queries.
   - *Expected direction:* the leaderboard is a consumer of the verdict event, not part of the judging path; judging latency never pays for ranking.

7. **How would you add a new programming language?**
   - *Answer*: Implement the `LanguageRunner` (adapter) interface for the new language and register it. No changes to the queue, the engine, or the verdict logic; the Strategy pattern confines the change to one class.
   - *Expected direction:* the cost of a new language is the measure of the design; if it touches anything but a new adapter, the seam failed.

8. **How do you handle submissions that arrive while workers are down?**
   - *Answer*: They accumulate in the durable queue as `PENDING`. When workers return, they drain the backlog oldest-first. The API stays available throughout because acceptance and execution are decoupled.
   - *Expected direction:* the queue is the buffer that converts a worker outage from data loss into latency.

## Mid vs Senior vs Staff
- **Mid** probes features: new languages via the adapter interface, per-problem limits, leaderboard.
- **Senior** probes the pipeline: queue semantics, duplicate callbacks, autoscaling signals, graceful worker shutdown.
- **Staff** probes the boundary: what the simulation promises versus what production isolation must separately guarantee, and who approves that boundary.

## Probes Worth Volunteering
- Verdict immutability as the correctness invariant: duplicate, late, or cancelling callbacks cannot move a terminal verdict.
- Fast-fail as a resource policy: the first failing test case ends the run, so a contest spike of wrong answers costs one execution each, not one hundred.

## Questions to Ask Back
- "Is real code execution in scope?" Here it is explicitly not: the system is a trusted fake-adapter simulation, and production isolation is a documented external boundary.
- "What does the caller see while judging runs?" An accepted submission with a `PENDING` status, polled or pushed later.

## Extension Interactions Worth Naming
- Distributed workers plus duplicate callbacks: once the queue crosses machines, at-least-once delivery makes the verdict immutability rule load-bearing, not optional.
- Autoscaling plus fast-fail: scale-down must drain in-flight submissions first; killing a worker mid-run manufactures false `PENDING` hangs.
- Leaderboard plus terminal verdicts: ranking consumes only terminal events, so a retracted verdict never corrupts a score.

## Beginner vs Staff
A beginner describes a compiler pipeline. A Staff candidate describes a queue, a state machine, and an honest security boundary, in that order, and keeps saying "simulated" every time the adapter answers.
