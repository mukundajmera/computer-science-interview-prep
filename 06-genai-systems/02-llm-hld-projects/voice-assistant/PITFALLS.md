# Real-Time Voice Assistant: Common Pitfalls

Designing real-time voice systems introduces failure modes that never appear in text-based chat: acoustic echo, premature turn cut-offs, stale audio continuing after an interruption, and runaway per-minute compute costs. Below are the most common architectural and interview pitfalls and how to prevent them.

## 1. Misconfigured VAD & Endpointing Thresholds
- **What goes wrong:** Relying on a single fixed silence timeout breaks down across speakers. A very short threshold (e.g., `200 ms`, illustrative scenario) cuts users off whenever they pause mid-thought or say "um"; a very long threshold (e.g., `1,200 ms`, illustrative scenario) makes every turn feel sluggish even when LLM TTFT is fast.
- **Impact:** Premature cut-offs force users to repeat themselves; excessive waits inflate total perceived latency (`silence wait + post-endpointing TTFA`).
- **Fix:** Combine acoustic VAD with **semantic/prosodic endpointing**—a lightweight classifier over the partial ASR transcript and pitch contour that waits longer after an incomplete clause ("I want to book a flight to...") and commits quickly after a complete sentence ("What time is it?").

## 2. Incomplete Barge-In Cancellation & Conversation History Drift
- **What goes wrong:** The client mutes playback on barge-in, but the backend fails to cancel the in-flight LLM and TTS streams—wasting GPU tokens—or leaves the entire *unspoken* LLM response in conversation history. On the next turn, the model refers to information the user never heard.
- **Impact:** Confusing multi-turn dialogue and wasted compute on discarded audio frames.
- **Fix:** Tag every turn with a monotonic `turn_id` (epoch), propagate cancellation immediately to LLM and TTS workers, flush queued audio frames with stale IDs, and truncate the stored assistant message to the character/word offset corresponding to `played_audio_ms` (see [interruption sequence](./diagrams/interruption_sequence.mmd)).

## 3. Acoustic Echo Causing Self-Interruption Loops
- **What goes wrong:** On speakerphone or laptops without headphones, the microphone picks up the assistant's own TTS audio. The VAD mistakes the assistant's voice for a user barge-in and cuts itself off repeatedly.
- **Impact:** Unusable choppy playback where the assistant stops itself after every few words.
- **Fix:** Enforce client-side **Acoustic Echo Cancellation (AEC)** (built into WebRTC audio stacks) and optionally require higher speech-confidence thresholds or a brief onset confirmation (e.g., `100–150 ms` of sustained vocal energy, illustrative scenario) before triggering a hard barge-in.

## 4. Buffering the Full LLM Response Before Starting TTS
- **What goes wrong:** Waiting for the LLM's end-of-sequence token before calling TTS turns a `150 ms` TTFT into a multi-second TTFA, destroying conversational flow.
- **Impact:** For example, generating `60` output tokens at `40` tokens/sec takes `1,500 ms` before TTS even starts, adding `1.5 s` of avoidable dead air.
- **Fix:** Stream LLM tokens into a **clause/sentence chunker** that flushes the first speakable phrase (e.g., punctuation boundary or first `6–10` words) immediately to streaming TTS while the LLM continues generating.

## 5. Using TCP/WebSocket for Lossy Client Audio Without Jitter Handling
- **What goes wrong:** Streaming microphone and speaker audio over a raw WebSocket on mobile cellular networks triggers TCP head-of-line blocking: one dropped packet freezes playback until retransmission completes, followed by a burst of sped-up or clipped audio.
- **Impact:** Audio stalls and robotic distortion under mobile packet loss (e.g., `1%–5%` scenario assumption).
- **Fix:** Use **WebRTC over UDP/SRTP** with Opus forward error correction (FEC), packet loss concealment (PLC), and an adaptive jitter buffer between client and edge PoP (see [COMPARISON.md](./COMPARISON.md)).

## 6. Ignoring Cascading Errors Across ASR -> LLM -> TTS
- **What goes wrong:** A minor ASR homophone error (e.g., transcribing a domain acronym or proper noun incorrectly) causes the LLM to hallucinate or call the wrong tool, which TTS then speaks with complete confidence.
- **Impact:** Downstream stages amplify upstream transcription errors rather than correcting them.
- **Fix:** Supply domain vocabulary / phrase-biasing hints to streaming ASR, pass ASR confidence scores into the orchestrator so low-confidence entities trigger a quick clarification ("Did you mean..."), and normalize numbers/units/acronyms before TTS synthesis.

## 7. Streaming Silence to Metered ASR or S2S Endpoints
- **What goes wrong:** Keeping streaming ASR or end-to-end S2S connections open and transmitting silent audio frames during idle pauses bills for unused audio minutes and exhausts concurrent connection quotas. As of 2026-11-28, exact per-minute pricing varies by provider, so un-gated silence can double effective ASR/S2S spend when a user speaks for only half of a call.
- **Impact:** Unnecessary per-minute bill inflation and wasted concurrent stream slots.
- **Fix:** Gate upstream audio with edge VAD (retaining a small `200–300 ms` pre-speech ring buffer so word onsets are not clipped) and idle-timeout abandoned sessions gracefully.

## 8. Leaving Dead Air During Slow Tool Calls or RAG Lookups
- **What goes wrong:** When the LLM invokes an external API (e.g., checking flight availability for `1.5–3 seconds`, illustrative scenario), the user hears total silence, assumes the call dropped, and says "Hello?", triggering a spurious barge-in that cancels the tool call.
- **Impact:** Failed transactions and repeated user retries.
- **Fix:** Emit a short, natural acknowledgement ("Let me check that for you") or subtle earcon before executing slow tools, run the tool asynchronously with a strict timeout, and handle "are you still there?" utterances without cancelling in-flight read-only tools.

## 9. Hairpinning Media Across Distant Regions
- **What goes wrong:** Terminating WebRTC in a single central cloud region forces international users to traverse `150–250 ms` of public internet RTT (illustrative scenario) before VAD or ASR even begins, consuming nearly half the latency budget before inference starts.
- **Impact:** Regional users experience sluggish turn-taking and elevated packet loss.
- **Fix:** Deploy WebRTC + VAD media gateways at **edge PoPs** near users and backhaul compressed streams to regional AI clusters over dedicated cloud backbone links (see [edge placement diagram](./diagrams/edge_placement.mmd)).

## 10. Unbounded Conversation History & KV-Cache Thrashing
- **What goes wrong:** Appending every verbose turn (or raw audio tokens in S2S) indefinitely bloats the LLM context window (As of 2026-11-28, exact context-window limits and input-token pricing vary by model and provider), inflating both TTFT prefill latency and per-minute cost on long calls.
- **Impact:** Turns late in a long call become noticeably slower and more expensive than early turns.
- **Fix:** Keep a pinned static system prompt (for KV-cache prefix reuse; see [Streaming & KV-Cache](../../00-concepts/streaming-kv-cache/)), retain a sliding window of recent verbatim turns, and asynchronously summarize older turns into a compact memory block.

## 11. Skipping Consent, PII Redaction, and Audio Retention Controls
- **What goes wrong:** Logging raw call audio and unredacted transcripts indefinitely in debug buckets creates severe privacy and regulatory exposure (payment card numbers, health details, or biometric voiceprints).
- **Impact:** Compliance violations and broad blast radius during security incidents.
- **Fix:** Announce recording/processing consent at call start, redact PII on transcripts before persistent storage or offline evaluation, encrypt audio at rest with short TTLs (or disable raw audio storage by default), and honor tenant-level deletion policies.

## Quick Checklist

- [ ] **Additive Latency Budget:** Verify `network + endpointing + ASR + LLM TTFT + TTS first chunk` actually sums to your stated TTFA target, with the VAD silence-wait window called out separately.
- [ ] **Full-Duplex Barge-In:** Confirm the client halts audio locally without waiting for a server round-trip and propagates `turn_id` + `played_audio_ms` to truncate conversation history.
- [ ] **Echo Cancellation:** Ensure client-side AEC is enabled so assistant TTS output never triggers self-interruption.
- [ ] **Streaming Overlap:** Verify ASR streams partials, LLM streams tokens, and TTS starts on the first clause rather than waiting for full generation.
- [ ] **Transport Resilience:** Use WebRTC (UDP/SRTP/Opus) for client-to-edge audio with TURN/TLS fallback, and gRPC/WebSocket only on low-loss cloud links.
- [ ] **VAD Cost Gating:** Confirm silence is gated at the edge (with a short pre-roll ring buffer) so idle time does not burn ASR/S2S minutes.
- [ ] **Tool-Call UX:** Provide spoken fillers or status cues during slow external tool calls so users do not barge in thinking the line dropped.
- [ ] **Context & KV-Cache Hygiene:** Pin the static system prompt prefix for cache hits and summarize older turns to bound prefill latency and token cost.
- [ ] **Safety & Privacy:** Redact PII before logging transcripts, apply incremental output moderation before TTS, and enforce explicit audio retention TTLs.
- [ ] **Voice Telemetry:** Instrument p50/p95/p99 TTFA, barge-in stop latency, VAD false-cut rate, and per-minute session cost (As of 2026-11-28, reconcile against actual provider billing).
