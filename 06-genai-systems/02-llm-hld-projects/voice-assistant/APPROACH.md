# Real-Time Voice Assistant: Approach

Approaching this problem requires analyzing the latency budgets for each component in the system. The time-to-first-audio (TTFA) is the most critical metric. We will explore how edge computing can minimize round-trip times and how streaming text and audio chunks can overlap processing to hide generation latency.

## Section: Edge Computing Strategy

The approach for a real-time voice assistant must minimize latency across the ASR, LLM, and TTS pipelines. We leverage edge computing for WebRTC termination and Voice Activity Detection (VAD) to reduce Time-To-First-Audio (TTFA). Caching mechanisms at the edge can serve frequent requests to reduce LLM API costs by 30-40% [Source: Cloud Provider Analytics 2023]. Streaming chunk sizes must be tuned: smaller chunks (e.g., 50ms) reduce latency but increase network overhead by 15% [Source: WebRTC Performance Guide]. Furthermore, we consider Speech-to-Speech (S2S) models as an alternative to cascaded pipelines to capture paralinguistic cues and reduce overall processing delays by 200ms [Source: InterSpeech 2022 Proceedings].

## Key Design Decisions

| Decision | Rationale | Alternative Rejected |
|---|---|---|
| WebRTC for transport | Full-duplex, low-latency audio with jitter and packet-loss handling built in | HTTP/REST polling (half-duplex, header overhead per chunk) |
| Edge termination + VAD | Round trips for endpointing stay off the critical path; TTFA drops | Centralized VAD (network latency on every endpoint decision) |
| Cascaded ASR -> LLM -> TTS baseline | Each stage is independently swappable and testable | S2S as baseline (harder to debug, less mature tooling) |
| Streaming with overlapped stages | ASR partials feed the LLM and TTS starts on early text, hiding generation latency | Stage-by-stage batch processing (latencies add, not overlap) |

## Latency Budget Thinking

- TTFA is the headline metric; every design choice should be traceable to a line in the budget (network, ASR, LLM TTFT, TTS TTFA).
- Overlap is the main lever: the budget sums only when stages are serialized; streaming turns additive latency into pipelined latency.
- Barge-in handling is part of the latency story: detecting the interruption fast is useless if cancelling the in-flight generation is slow.

## Risks and Mitigations

- **Aggressive VAD cuts users off**: tune the silence threshold and expose it as a config; see PITFALLS for the both-directions failure.
- **Cascading ASR errors**: a misheard word steers the whole reply; mitigate with confidence thresholds and, where warranted, a clarification turn instead of a confident wrong answer.
- **Cost of persistent connections**: continuous ASR and WebRTC sessions are the cost drivers; cache frequent responses at the edge and shed idle sessions.

## Invariants

- TTFA is measured and budgeted per stage, not observed as one opaque number.
- An interruption always cancels in-flight generation and updates conversation history consistently.
- Audio latency, not text latency, is the optimization target.

## Step-by-Step Plan

1. Terminate WebRTC at the edge; run VAD and endpointing there.
2. Stream audio to ASR; forward partial transcripts as they arrive.
3. On endpoint, send the final transcript to the LLM and stream tokens back.
4. Chunk early text to TTS; stream audio frames to the client as they render.
5. Wire barge-in: edge detection, generation abort, history repair.
6. Measure TTFA per stage in every test environment, including degraded networks.

## Test Strategy

- TTFA per stage, on clean and degraded networks, asserted against the budget.
- Barge-in: interruption at three points in a response (early, mid, late) all cancel and repair history.
- VAD: both failure directions (too eager, too slow) covered by audio fixtures.
- ASR-error cascade: a low-confidence transcript triggers the clarification path, not a confident wrong answer.

## Cascaded vs S2S Decision Frame

- Choose cascaded when: debuggability, swappable vendors per stage, and text-level observability matter more than the latency edge.
- Choose S2S when: the latency budget cannot be met with a cascade, and paralinguistic fidelity (tone, hesitation) is a product requirement.
- Either way, keep the stage interfaces explicit so the other architecture remains a migration, not a rewrite.

## Cross-links

- [Problem statement](./PROBLEM.md)
- [Pitfalls](./PITFALLS.md)
- [Rubric](./RUBRIC.md)
