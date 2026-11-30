# Conversation Memory Store

Multi-turn conversation memory with configurable strategies: buffer, sliding window, summary, and token-limited retention behind a per-conversation registry.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/src/` (memory.py, message.py, summarizer.py, entity_memory.py) | Done |
| v3-optimized | `python/src/memory_v3.py` | Done: BoundedTokenMemory (truly bounded storage with oldest-first eviction and O(1) token counters), SynchronizedMemory (thread-safe wrapper), streaming iter_context; v1 strategies untouched |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md), [RUBRIC.md](RUBRIC.md), [PITFALLS.md](PITFALLS.md), [FOLLOW-UPS.md](FOLLOW-UPS.md).
