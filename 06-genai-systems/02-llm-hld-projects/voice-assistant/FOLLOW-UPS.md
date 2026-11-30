# Real-Time Voice Assistant: Follow-Up Questions

Interviewers use follow-up questions to probe whether you understand the real-time media, ML systems, and operational realities behind a voice pipeline. Questions below are grouped by target level (**Mid**, **Senior**, **Staff**) and cover the seven core voice-assistant deep-dive areas.

## Mid-Level Follow-Ups

### 1. Barge-In Handling: How do you stop the assistant cleanly when the user interrupts?
- **Strong Answer:** Separate **local audio stop** from **backend cancellation**. The client runs Acoustic Echo Cancellation (AEC) so it does not trigger on its own speaker output; as soon as user speech is confirmed, the client flushes its local playback buffer immediately (avoiding a network round-trip) and sends `interrupt(turn_id, played_audio_ms)` over the control channel. The Voice Orchestrator bumps the session's monotonic `turn_id` epoch, cancels the in-flight LLM and TTS streams, drops any queued audio packets with the old `turn_id`, and truncates the assistant's message in conversation history to the approximate word offset spoken at `played_audio_ms` (see [interruption sequence](./diagrams/interruption_sequence.mmd)).
- **Follow-up probe:** What happens if the user says a brief backchannel like "uh-huh" or "yeah"? Distinguish soft backchannels (do not hard-cancel) from sustained speech or semantic interruption cues (hard-cancel).

### 2. Endpointing Tuning: How do you avoid cutting users off while still feeling responsive?
- **Strong Answer:** A fixed silence timer always trades off premature cut-offs against sluggish replies. Use a **two-stage endpointer**:
  1. **Acoustic VAD** at the edge detects speech onset and candidate silence pauses (e.g., `250–300 ms` initial pause trigger, illustrative scenario).
  2. **Semantic / Prosodic Endpointing** inspects the streaming ASR partial transcript and pitch contour: if the utterance ends on a complete syntactic boundary ("Book the 3 PM slot"), commit immediately (`~300 ms` total silence); if it ends mid-clause ("I'd like to reschedule my appointment to..."), extend the patience window (e.g., to `700–1,000 ms`, illustrative scenario) before committing.
- **What to measure:** Track `false cut-off rate` (user resumes speaking within `500 ms` of assistant start) alongside `p95 turn-taking pause`.

### 3. Jitter and Packet Loss: How does the system stay intelligible on poor cellular networks?
- **Strong Answer:** Use **WebRTC over UDP/SRTP** with the **Opus** codec rather than TCP/WebSockets, avoiding TCP head-of-line blocking where one lost packet stalls all following frames. Enable:
  - **Adaptive Jitter Buffer** at both the client and edge gateway to absorb arrival-time variance without introducing excessive fixed delay.
  - **In-Band Forward Error Correction (FEC)** and **Packet Loss Concealment (PLC)** in Opus so moderate random packet loss (e.g., `1%–5%` scenario assumption) degrades smoothly instead of causing robotic clicks or freezes.
  - **Adaptive Bitrate & DTX (Discontinuous Transmission):** Step audio bitrate down (e.g., `32 kbps -> 16 kbps`) under congestion and suppress silent frames while sending comfort-noise updates.

## Senior-Level Follow-Ups

### 4. Multi-Language Support & Code-Switching: How do you support users who switch languages mid-call?
- **Strong Answer:**
  - **Detection & Routing:** Run streaming language identification (LID) in the first `0.5–1.0 s` of speech or use a multilingual streaming ASR model that handles intra-sentence code-switching (for example, English + Hindi or English + Spanish) without resetting the session.
  - **Voice Consistency:** Map each detected language (or bilingual pair) to a multilingual TTS voice that shares the same speaker embedding so the assistant's vocal identity does not abruptly change when switching languages.
  - **Pipeline Guardrails:** Ensure the LLM system prompt and output moderation rules cover every supported language; otherwise, safety filters trained only on English will silently miss policy violations in other languages.

### 5. Tool Calls While Speaking: How do you execute slow API calls (`1–3 s`) without dead air?
- **Strong Answer:**
  - **Proactive Filler / Acknowledgement:** Instruct the LLM (or orchestrator) to emit a brief spoken acknowledgement ("Let me check your order status") before emitting the structured tool-call block, so TTS starts speaking immediately while the tool runs in parallel.
  - **Asynchronous Execution & Timeouts:** Run tool calls with strict per-tool timeouts and progress hooks. If a lookup exceeds a threshold (e.g., `2.5 s`, illustrative scenario), play a subtle status cue or short progress update rather than silence.
  - **Interrupt-Safe Tool Semantics:** Differentiate **read-only tools** (safe to cancel or keep warming in cache if the user says "Are you still there?") from **side-effecting tools** (bookings, payments), which require explicit confirmation, idempotency keys, and clear cancellation rules before execution.

## Staff-Level Follow-Ups

### 6. Privacy, Consent, and Call Recording Compliance: How do you handle regulated voice data at scale?
- **Strong Answer:** Voice carries both **spoken PII** (account numbers, medical details) and **biometric voiceprints**.
  - **Consent & Policy Enforcement:** Play or require explicit consent at session establishment, and attach a `recording_policy` flag to the session token so edge gateways enforce "no raw audio persistence" at the media plane when opted out.
  - **In-Stream Redaction:** Run streaming PII detection on ASR transcripts before writing to long-term storage or analytics pipelines; for regulated fields (such as payment card digits), pause recording/logging or switch to a DTMF/secure input flow.
  - **Data Residency & Retention:** Pin regional edge PoPs and core clusters to the tenant's jurisdiction (e.g., EU-only media and inference), encrypt any permitted recordings with tenant-managed keys (KMS/CMEK), enforce short retention TTLs, and support right-to-erasure across transcripts, audio blobs, and evaluation datasets.

### 7. Per-Minute Session Cost at Scale: How do you cut unit economics without breaking `< 500 ms` TTFA?
- **Strong Answer:** As of 2026-11-28, exact ASR, LLM, TTS, and S2S API pricing varies widely by vendor and volume tier, so start by decomposing **cost per minute** into four measurable buckets: `(1) WebRTC/TURN bandwidth + edge gateway CPU`, `(2) streaming ASR audio minutes`, `(3) LLM input + output tokens`, and `(4) TTS synthesized characters` (see worked arithmetic in [STRONG-ANSWER.md](./STRONG-ANSWER.md)).
- **High-Leverage Staff Optimizations:**
  1. **Edge VAD Gating:** Stop sending silent frames to metered ASR/S2S streams (keeping a `200–300 ms` pre-roll buffer), cutting billed ASR seconds to active speech time only.
  2. **KV-Cache Prefix Reuse & Context Compaction:** Keep the system prompt and tool schemas byte-identical across turns to maximize prefix cache hits, and asynchronously summarize old turns so per-turn input tokens stay bounded instead of growing quadratically with call length (see [Streaming & KV-Cache](../../00-concepts/streaming-kv-cache/)).
  3. **Model Tiering & Audio Phrase Caching:** Route simple intents (greetings, confirmations, FAQs) to a small fast LLM and cache pre-synthesized Opus clips for recurring system phrases (disclaimers, fillers, hold cues), bypassing both LLM and TTS on cache hits.
  4. **Build vs. Buy Threshold:** At sustained high concurrency (e.g., thousands of concurrent sessions), evaluate self-hosting quantized open-weights ASR/LLM/TTS on dedicated GPU pools with continuous batching vs. managed APIs, factoring in on-call engineering overhead and peak-to-average utilization ratios (see [Token Economics: Cost & Latency](../../00-concepts/token-cost-latency/)).
