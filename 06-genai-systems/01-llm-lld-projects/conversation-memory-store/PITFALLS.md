# Common pitfalls and mitigation strategies

## Common pitfalls
1. Unbounded buffer memory growth leading to OOM or context window exhaustion.
2. Inaccurate token budgeting due to naive character slicing instead of token/word estimation.
3. Leaking conversation history across different user sessions or tenants.
4. Loss of critical system instructions when sliding window evicts early messages.
5. Inconsistent conversation state when branching/forking without deep-copying messages.
6. Synchronous, blocking summarization in the request path causing latency spikes.
7. **Treating a message window as a token cap:** `WindowMemory` counts messages, not tokens. A window of 20 long messages can still overflow the model's input limit, while 20 short ones waste budget. Choose `TokenLimitedMemory` when the binding constraint is tokens and reserve `WindowMemory` for turn-count semantics.
8. **Not resetting derived state on `clear()`:** `SummaryMemory` holds a `running_summary` alongside the message list. If `clear()` empties messages but keeps the summary, the next conversation on the same instance inherits a summary of events that never happened to it.
9. **Wiring `NullSummarizer` into a real path:** `NullSummarizer` exists for tests and for configurations that intentionally never compact. As a production default it silently disables summarization, so long conversations grow until eviction starts dropping content the user still needs. The tell is a memory footprint that climbs monotonically with conversation length; the fix is an explicit configuration check at startup.
10. **Sharing one strategy instance across conversations:** `MemoryStore` manages one `MemoryStrategy` per conversation ID. Reusing a single instance across IDs merges different users' histories into one stream, which is both a correctness bug and a privacy breach. Notice it by creating two conversations and asserting that neither sees the other's messages after several turns on each; the fix is to construct a fresh strategy per ID inside `create_conversation`.

## Why these fail interviews
- Demonstrates lack of production awareness regarding LLM token context limits.
- Violates multi-tenant isolation and security principles.
- Poor architectural separation between storage, retrieval, and compression.

## Mitigations
- Enforce strict TokenLimitedMemory and WindowMemory caps.
- Retain SystemMessage pin-at-head across all eviction policies.
- Deep copy message lists on conversation fork.
- Pluggable asynchronous background summarization.
- Choose the strategy by the constraint that actually binds: turn count (`WindowMemory`), tokens (`TokenLimitedMemory`), or length with compaction (`SummaryMemory`), and test `clear()` against every derived field. When summarization is on, verify the summary plus the retained recent messages stay under the budget after every compaction, not just the first.

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Design details](./DESIGN.md)
