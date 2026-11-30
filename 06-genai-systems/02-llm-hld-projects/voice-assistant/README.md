# Real-Time Voice Assistant

Streaming voice pipeline: VAD endpointing, streaming ASR, streaming LLM, streaming TTS, barge-in cancellation, and per-session conversation state, under a 500ms time-to-first-audio budget.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done: in-memory pipeline with deterministic fake media/model stages behind interfaces; no network, no provider SDK |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md), [RUBRIC.md](RUBRIC.md), [PITFALLS.md](PITFALLS.md).
