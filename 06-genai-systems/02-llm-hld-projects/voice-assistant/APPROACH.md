# Real-Time Voice Assistant: Approach

Approaching a real-time voice assistant design in a system design interview requires thinking in **milliseconds of perceived turn-taking latency** rather than total request completion time. The single most important metric is **Time-to-First-Audio (TTFA)**: the elapsed time from when the user finishes speaking to when the client plays the first audible frame of the assistant's reply.

This guide outlines a structured approach to scoping the latency budget, overlapping streaming stages, handling barge-in cleanly, and controlling unit economics.

## 1. Anchor on an Additive Latency Budget First

Before drawing boxes, write down a latency budget that actually adds up. Interviewers quickly spot hand-wavy latency claims where component numbers exceed the stated end-to-end target.

Under an illustrative `500 ms` post-endpointing TTFA target (scenario assumption):

| Stage | Illustrative Budget | What Happens Here |
| :--- | :--- | :--- |
| Network RTT (client <-> edge PoP + edge -> core) | `50 ms` | Edge PoP terminates WebRTC close to the user; core link uses persistent regional backbone |
| Endpointing Commit Overhead | `50 ms` | Semantic/prosodic end-of-turn confirmation after silence detection triggers |
| Streaming ASR Finalization | `100 ms` | Finalize trailing tokens from an already-running streaming transcript |
| LLM Time-to-First-Token (TTFT) + Clause Buffer | `150 ms` | Prefill prompt + KV-cache lookup + generate first speakable clause (e.g., 5–10 words) |
| Streaming TTS First Audio Chunk | `150 ms` | Synthesize and packetize the first Opus audio frame and transmit to client |
| **Total Post-Endpointing TTFA** | **`500 ms`** | `50 + 50 + 100 + 150 + 150 = 500 ms` |

Notice what is **not** hidden inside that `500 ms`: the **VAD silence-wait window** (for example, `300–600 ms` of quiet before the system concludes the user finished a sentence). Call this out explicitly in the interview. Total user-perceived pause equals `silence-wait window + post-endpointing TTFA`. Keeping those two quantities distinct shows real production awareness.

## 2. Terminate Media at the Edge, Run Heavy Inference in the Core

See [edge placement diagram](./diagrams/edge_placement.mmd).

- **Edge PoP Responsibilities:** Terminate WebRTC (ICE/DTLS/SRTP), decode/normalize Opus frames, run lightweight acoustic Voice Activity Detection (VAD), and manage the jitter buffer. Terminating UDP close to the user avoids transcontinental packet-loss recovery loops.
- **Regional Core Responsibilities:** Host stateful Voice Orchestrators and GPU pools for streaming ASR, LLM inference, and streaming TTS. Connect edge PoPs to the nearest core region over persistent, multiplexed gRPC streams so TCP/TLS handshake overhead is amortized across thousands of sessions.
- **Chunk Sizing Trade-Off:** Opus commonly frames audio in `20 ms` packets. Sending smaller network frames reduces packetization delay, whereas aggregating frames into larger batches (e.g., `60–100 ms`) lowers per-packet header and syscall overhead at the cost of extra buffering latency. For example, at `20 ms` framing (`50` packets/sec) vs. `60 ms` framing (`16.7` packets/sec), packet rate triples, so edge gateways must be sized for packet-per-second (PPS) load as well as raw Mbps.

## 3. Overlap Every Stage via Streaming (Pipeline Parallelism)

A naive sequential pipeline (`record full utterance -> transcribe -> generate full LLM reply -> synthesize full audio`) easily takes `3–6 seconds`. To stay near `500 ms` TTFA, overlap every stage:

1. **Streaming ASR:** Stream `20 ms` audio frames continuously while the user speaks. By the time the user stops talking, most of the transcript is already decoded, leaving only the trailing word(s) to stabilize (`~100 ms` in our illustrative budget).
2. **Speculative / Early Prefill:** Once partial ASR hypotheses stabilize, pre-fetch user profile context or warm the LLM KV-cache prefix (see [Streaming & KV-Cache](../../00-concepts/streaming-kv-cache/)).
3. **Clause-Level LLM -> TTS Streaming:** Do not wait for the LLM's final token. Buffer tokens only until a natural prosodic boundary (comma, period, question mark, or a small word count) and stream that clause immediately into streaming TTS. While TTS synthesizes clause 1 and the client plays it, the LLM is already generating clauses 2 and 3.

## 4. Design Barge-In as a First-Class State Machine

See [interruption sequence diagram](./diagrams/interruption_sequence.mmd).

Full-duplex conversation requires a strict **turn-ID (generation epoch)** protocol:
- Every assistant response is tagged with a monotonically increasing `turn_id`.
- When client-side or edge VAD detects user speech during playback (after acoustic echo cancellation filters out the assistant's own voice), the client **immediately stops local audio playback** (no round-trip wait) and sends an `interrupt(turn_id, played_audio_ms)` control event.
- The orchestrator increments the session epoch, cancels in-flight LLM and TTS streams via context cancellation, drops any queued audio frames tagged with the stale `turn_id`, and **truncates the assistant's message in conversation history** to the approximate text spoken up to `played_audio_ms`. Without truncation, the LLM believes the user heard sentences that were never played.

## 5. Choose the Right Architecture & Transport

- Evaluate **Cascaded (ASR -> LLM -> TTS)** vs. **End-to-End Speech-to-Speech (S2S)** vs. **Hybrid** based on tool-calling reliability, auditability, prosody requirements, and latency targets (detailed in [COMPARISON.md](./COMPARISON.md)).
- Choose **WebRTC** for client-to-edge audio transport to avoid TCP head-of-line blocking under packet loss, and reserve **WebSockets** for server-to-server or controlled-network fallback scenarios.

## 6. Model Cost Early and Build Concrete Levers

Voice sessions are continuous and expensive if left unoptimized. As of 2026-11-28, exact ASR, LLM, TTS, and S2S API pricing changes frequently across providers, so frame cost modeling in the interview using explicit labeled assumptions (see [Token Economics: Cost & Latency](../../00-concepts/token-cost-latency/) and the worked arithmetic in [STRONG-ANSWER.md](./STRONG-ANSWER.md)).

Key levers to highlight:
- **VAD Gating:** Never bill streaming ASR or S2S audio tokens for silence; gate upstream audio when VAD is inactive (keeping a short ring buffer, e.g., `200–300 ms`, so initial consonants are not clipped).
- **Prefix / Prompt Caching:** Reuse the static system prompt and tool definitions in the LLM KV-cache across turns in a multi-turn call.
- **Model Tiering & Semantic Caching:** Route simple intents (timers, FAQs, confirmations) to a smaller, faster model or a cached audio/text response, reserving larger models for complex reasoning.
- **Audio & Weight Compression:** Use Opus (`24–32 kbps`) on the wire and quantized self-hosted weights (e.g., 8-bit vs. 16-bit halves raw weight memory by arithmetic) when operating dedicated GPU fleets.

## 7. Close with Safety, Privacy, and Evaluation

- **Guardrails in Streaming Mode:** Run fast input checks on transcripts and incremental output checks on sentence buffers before committing audio to TTS; have a clean fallback phrase if a downstream check trips.
- **Voice-Specific Telemetry:** Track `VAD false-cut rate`, `barge-in stop latency`, `p50/p95/p99 TTFA`, `ASR word error rate (WER)` on sampled audio, and `cost per active minute` (As of 2026-11-28, track actual provider bills alongside token/audio-second counters).

## Section: Edge Computing Strategy

The approach for a real-time voice assistant must minimize latency across the ASR, LLM, and TTS pipelines. We leverage edge computing for WebRTC termination and Voice Activity Detection (VAD) to reduce Time-To-First-Audio (TTFA). Caching mechanisms at the edge can serve frequent requests to reduce LLM API costs by 30-40%. Streaming chunk sizes must be tuned: smaller chunks (e.g., 50ms) reduce latency but increase network overhead by 15%. Furthermore, we consider Speech-to-Speech (S2S) models as an alternative to cascaded pipelines to capture paralinguistic cues and reduce overall processing delays by 200ms.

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
