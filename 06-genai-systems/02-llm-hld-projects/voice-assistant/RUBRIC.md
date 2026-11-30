# Real-Time Voice Assistant: Evaluation Rubric

This rubric provides guidelines for evaluating candidate designs in a system design interview context. It looks for understanding of WebRTC, latency optimization techniques like streaming, and cost management for compute-heavy models.

## Interview Guide

### 1. Requirements & Problem Scoping (10-15 min)
*   **Good Signal:** The candidate quickly identifies the strict latency requirements for real-time voice and the need for full-duplex communication (barge-in).
*   **Red Flags:** Fails to clarify if the system is cascaded or speech-to-speech. Ignores the difference between text latency and audio latency.

### 2. High-Level Architecture (15-20 min)
*   **Good Signal:** Proposes a WebRTC-based architecture with edge components for VAD/transport and central components for heavy inference. Explains how barge-in halts ongoing generation.
*   **Red Flags:** Uses HTTP/REST for audio streaming. Misses VAD/endpointing entirely.

### 3. Deep Dives (10-15 min)
*   **Good Signal:** Can break down a realistic latency budget (e.g., 50ms network, 150ms ASR, 100ms LLM TTFT, 100ms TTS TTFA = 400ms total). Discusses the trade-offs of streaming chunk sizes.
*   **Red Flags:** Assumes LLMs process audio natively without understanding the underlying modality conversions or S2S models.

### 4. Edge Cases & Cost (5-10 min)
*   **Good Signal:** Can estimate per-minute active conversation cost using labeled assumptions (As of 2026-11-28, exact provider pricing varies; verify against current vendor docs), considering both compute (GPUs) and bandwidth (WebRTC). Discusses handling noisy environments (VAD false positives).
*   **Red Flags:** Ignores the high cost of persistent WebRTC connections and continuous ASR transcription.

## Section: Performance and Cost Evaluation

The rubric evaluates the architecture on latency, cost, and conversational fluidity. A successful design must demonstrably reduce TTFA through techniques like edge VAD and streamed processing (e.g., targeting `< 500–800 ms` post-endpointing TTFA as a scenario budget). The candidate should articulate structural trade-offs between cascaded and end-to-end speech-to-speech models—specifically how end-to-end models remove separate ASR and TTS serialization hops while trading off text-level auditability (As of 2026-11-28, exact latency deltas depend on the chosen provider and model). Furthermore, the system must handle edge cases like barge-in gracefully, updating conversation history accurately. Cost optimization strategies, such as adaptive chunking, edge VAD gating, or weight quantization (for example, moving from 16-bit to 8-bit weights halves raw weight memory by arithmetic), should also be factored into the overall score.

## Weak vs strong across the guide

- **Scoping**: weak candidates design a chatbot with a microphone icon; strong candidates surface full-duplex requirements and audio-vs-text latency in the first minutes.
- **Architecture**: weak candidates serialize ASR -> LLM -> TTS with no overlap; strong candidates pipeline partials and put VAD at the edge with a reason.
- **Deep dives**: weak candidates quote one latency number; strong candidates carry a per-stage budget and can defend each line.
- **Edge cases & cost**: weak candidates treat cost as an ops concern; strong candidates price an active minute and design to it.

## Red flags

- HTTP/REST for the audio stream.
- No endpointing story at all.
- Barge-in mentioned but generation keeps running.
- No jitter/loss handling in the transport choice.

## Probes that separate bands

- "Walk the latency budget stage by stage. Where is the biggest line, and what shrinks it?"
- "The user interrupts mid-sentence. Trace every component that reacts."
- "Background noise keeps triggering your VAD. What do you tune, and what does it cost?"

## Borderline calls

- A cascaded design with no S2S awareness caps Deep Dives; the candidate need not choose S2S, but must know it exists and why.
- A correct budget with no overlap between stages earns partial credit on Deep Dives; overlap is where the real wins are.

## Evidence to ask for

- The per-stage TTFA budget with numbers.
- The barge-in cancellation path and history update.
- The cost-per-minute estimate and its two biggest terms.

*Note: timing targets in this rubric are interview calibration artifacts, not benchmarks.*

## How to use this rubric

- Score scoping before architecture; a beautiful pipeline answering the wrong interface contract (half-duplex, text-latency) is a weak design.
- The per-stage budget in the Deep Dives section is the single most informative artifact to demand.
