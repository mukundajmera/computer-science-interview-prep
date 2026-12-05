# Real-Time Voice Assistant

Streaming voice pipeline: VAD endpointing, streaming ASR, streaming LLM, streaming TTS, barge-in cancellation, and per-session conversation state, under a 500ms time-to-first-audio budget.

## Status

| Version | Track | State |
|---------|-------|-------|
| v1-basic | `python/v1-basic/` | Done: in-memory pipeline with deterministic fake media/model stages behind interfaces; no network, no provider SDK |
| v2-extended | `python/v2-extended/` | Done: v1 plus barge-in history truncation: an interrupted reply keeps the words that were played and an interrupted marker in the session context |
| v3-optimized | `python/v3-optimized/` | Done: v1 plus clause-level streaming from the language model to speech synthesis, so the first audio chunk follows the first clause; not combined with v2 |

See [PROBLEM.md](PROBLEM.md), [DESIGN.md](DESIGN.md), [APPROACH.md](APPROACH.md), [RUBRIC.md](RUBRIC.md), [PITFALLS.md](PITFALLS.md).
