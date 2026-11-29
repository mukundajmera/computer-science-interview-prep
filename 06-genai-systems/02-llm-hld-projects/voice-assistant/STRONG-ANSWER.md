# Real-Time Voice Assistant: Strong Interview Answer

This worked answer follows the [GenAI HLD Design Template](../GENAI-DESIGN-TEMPLATE.md) and demonstrates how to present a cohesive, numbers-backed voice assistant architecture in a 45-minute Senior/Staff interview.

> **Currentness & Assumptions Note (As of 2026-11-28):** All traffic targets, latency allocations, and unit prices below are **labeled interview assumptions** constructed to show end-to-end arithmetic. Exact vendor API pricing, context-window limits, and model latencies change frequently; verify against current provider documentation before using in production planning.

---

## 1. 📝 Requirements Clarification

**Say:** "Before drawing the architecture, I want to align on scope, latency semantics, and conversational behavior."

### Functional Requirements
- Full-duplex real-time voice dialogue (user speaks, assistant responds in natural streaming speech).
- **Barge-in (interruption):** User can interrupt mid-sentence; assistant stops audio locally and pivots to the new utterance.
- **Multi-turn memory & tool use:** Maintain conversation context across a 5–10 minute call and execute external tool calls (e.g., order lookup, scheduling) without awkward dead air.
- **Auditability & guardrails:** Support PII redaction and policy filtering before speaking sensitive responses.

### Non-Functional Requirements (Scenario Assumptions)
- **Latency:** `< 500 ms` p50 and `< 800 ms` p95 **post-endpointing TTFA** (distinct from the `300–500 ms` VAD silence-wait window). Barge-in local stop `< 150 ms`.
- **Scale:** `10,000` concurrent active voice sessions at peak; `100,000` calls/day averaging `5 minutes` each (`500,000` call-minutes/day).
- **Availability:** `99.9%` for session setup and active media routing.
- **Network resilience:** Usable on mobile cellular connections with jitter and `1%–5%` packet loss (scenario assumption).

### Out of Scope
- Training custom ASR/LLM/TTS weights from scratch; hardware microphone DSP design.

---

## 2. 📊 Back-of-Envelope Estimation

### Traffic & Bandwidth (Scenario Assumptions)
- **Peak concurrent sessions:** `10,000`
- **Audio codec & bitrate:** Opus at `32 kbps` payload per direction (`64 kbps` full-duplex payload per session)
- **Payload media bandwidth:**
  - Inbound (user -> edge): `10,000 × 32 kbps = 320,000 kbps = 320 Mbps`
  - Outbound (edge -> user): `10,000 × 32 kbps = 320 Mbps`
  - Total full-duplex payload bandwidth: `640 Mbps`
- **Wire bandwidth with `20 ms` packetization overhead:**
  - `32 kbps × 0.020 s / 8 = 80 bytes` audio payload per frame; adding `~40 bytes` IPv4/UDP/SRTP headers gives `120 bytes/frame` (`50` frames/sec -> `48 kbps` on the wire per direction -> `960 Mbps` full-duplex for `10,000` sessions).
- **Packet rate:** At `20 ms` Opus frames (`50` packets/sec per direction -> `100` PPS/session):
  - `10,000 × 100 PPS = 1,000,000 PPS` across all edge gateways.

### Additive Latency Budget (Illustrative `500 ms` Post-Endpointing TTFA)

| Stage | Budget | Calculation / Mechanism |
| :--- | :--- | :--- |
| Network RTT (client <-> edge + edge -> core) | `50 ms` | Edge PoP terminates WebRTC near user; persistent regional backbone to core |
| Endpointing Commit Overhead | `50 ms` | Semantic/prosodic end-of-turn confirmation after silence window triggers |
| Streaming ASR Finalization | `100 ms` | Finalize trailing words from already-running streaming transcript |
| LLM TTFT + First-Clause Buffer | `150 ms` | KV-cache prefix hit + prefill new turn + stream first `6–10` words |
| Streaming TTS First Audio Chunk | `150 ms` | Synthesize first clause into initial Opus frames and emit |
| **Total Post-Endpointing TTFA** | **`500 ms`** | `50 + 50 + 100 + 150 + 150 = 500 ms` |

*(Plus a separate `300–500 ms` adaptive VAD silence-wait window -> `800–1,000 ms` total human-perceived gap from end of speech to first syllable of reply.)*

### Per-Minute & Monthly Cost Arithmetic (Labeled Illustrative Assumptions, As of 2026-11-28)

Assume an illustrative `1-minute` active conversation contains `4` turns (user speaks `30 s`, assistant speaks `25 s`, `5 s` pauses), with edge VAD gating silence so only active speech is billed:

| Component | Illustrative Assumption (As of 2026-11-28) | Arithmetic per Active Minute | Cost / Min |
| :--- | :--- | :--- | :--- |
| **Streaming ASR** | `$0.006 / min` of active user audio (`0.5 min` speech/call-min) | `0.5 × $0.006` | `$0.0030` |
| **LLM Input Tokens** | `4` turns × `1,500` avg input tokens = `6,000` tokens @ `$0.50 / 1M` (with prefix caching) | `(6,000 / 1,000,000) × $0.50` | `$0.0030` |
| **LLM Output Tokens** | `4` turns × `60` output tokens = `240` tokens @ `$1.50 / 1M` | `(240 / 1,000,000) × $1.50 = $0.00036` (rounded) | `$0.0004` |
| **Streaming TTS** | `240` output tokens ≈ `960` chars @ `$0.015 / 1K chars` | `0.96 × $0.015` | `$0.0144` |
| **WebRTC / Edge Infra** | Edge gateway + TURN relay + orchestrator compute | Illustrative amortized infra | `$0.0042` |
| **Total per Active Minute** | | `$0.0030 + $0.0030 + $0.0004 + $0.0144 + $0.0042` | **`$0.0250 / min`** |

- **Daily cost** (`500,000` call-minutes/day): `500,000 × $0.0250 = $12,500 / day`
- **Monthly cost** (`30` days = `15,000,000` call-minutes/month): `15,000,000 × $0.0250 = $375,000 / month`
- **Key insight from the math:** Under these illustrative rates, **TTS (`57.6%` of per-minute cost: `$0.0144 / $0.0250`)** dominates LLM token spend—so caching recurring TTS phrases, keeping replies concise, and evaluating self-hosted TTS at scale yield the largest savings (see [Token Economics: Cost & Latency](../../00-concepts/token-cost-latency/)).

---

## 3. 🔌 API Design

### Session Establishment (REST + WebRTC Signaling)
```text
POST /api/v1/voice/sessions
Request:  { "user_id": "u_123", "locale": "en-US", "recording_consent": false }
Response: { "session_id": "sess_abc", "edge_pop_url": "wss://edge-usw2.example/signal", "ice_servers": [...], "token": "jwt" }
```

### Real-Time Media & Control Plane
- **Media Plane (WebRTC):** Bidirectional Opus (`48 kHz` / `32 kbps`, `20 ms` frames, FEC enabled) over SRTP/UDP.
- **Control Plane (WebRTC DataChannel / Control WebSocket):**
  - Client -> Server: `{"type": "interrupt", "turn_id": 4, "played_audio_ms": 1420}`
  - Server -> Client: `{"type": "transcript_partial", "turn_id": 5, "text": "Can you check..."}`
  - Server -> Client: `{"type": "turn_start", "turn_id": 5}` / `{"type": "tool_status", "turn_id": 5, "state": "running"}`

---

## 4. 🗄️ Data Model

- **Active Session State (In-Memory Store, e.g., Redis, TTL = session duration + 15 min):**
  - `session:{id}` -> `{turn_id, active_locale, pinned_system_prompt_hash, rolling_summary, recent_turns[], recording_policy}`
- **Durable Call Metadata & Redacted Transcripts (Relational DB, e.g., PostgreSQL):**
  - `voice_sessions (session_id PK, tenant_id, user_id, started_at, ended_at, duration_sec, recording_consent, total_input_tokens, total_output_tokens, total_tts_chars)`
  - `voice_turns (turn_id PK, session_id FK, role, redacted_text, interrupted_at_ms, ttfa_ms, created_at)`
- **Audio Recordings (Object Storage, opt-in only):** Encrypted per-tenant KMS keys with automated lifecycle TTL deletion.

---

## 5. 🏗️ High-Level Architecture

See [architecture.mmd](./diagrams/architecture.mmd), [edge_placement.mmd](./diagrams/edge_placement.mmd), and [interruption_sequence.mmd](./diagrams/interruption_sequence.mmd).

1. **Client SDK:** Captures mic audio with hardware/WebRTC AEC + noise suppression, streams Opus via WebRTC, plays incoming Opus, and handles immediate local stop on barge-in.
2. **Edge PoP (WebRTC Media Gateway + Edge VAD):** Terminates ICE/DTLS/SRTP close to the user, manages jitter buffers, gates silence via VAD (with a `250 ms` pre-roll ring buffer), and forwards active audio + control events over persistent gRPC streams to the regional core.
3. **Regional Voice Orchestrator:** Owns the session state machine (`turn_id` epoch), drives streaming ASR -> semantic endpointing -> streaming LLM -> clause chunker -> streaming TTS, and coordinates tool execution and barge-in cancellation.
4. **AI Inference Tier:** Streaming ASR pool, LLM router (fast model default, larger model for complex reasoning, KV-cache prefix routing), and streaming TTS pool (plus optional S2S path behind the same orchestrator interface).
5. **Observability & Safety Plane:** Incremental moderation on transcripts/clauses, async PII redaction, and per-turn latency/cost telemetry.

---

## 6. 🔍 Deep Dives — Classical

- **Scaling Edge Gateways:** Media gateways are stateful per WebRTC peer connection. Route new sessions via Geo-DNS / Anycast to the nearest healthy PoP, scale pods on active sessions + PPS (packet-per-second) utilization, and drain gracefully on deploy by rejecting new sessions while letting active calls finish.
- **Failure & Reconnection:** If an edge node fails, the client detects ICE disconnect and renegotiates with a standby PoP using the same `session_id`; the new orchestrator pod hydrates conversation context from Redis so the call resumes without losing history.
- **Caching:** Cache pre-synthesized Opus audio for static phrases (greetings, tool-call fillers, disclaimers) at the edge/orchestrator, and cache frequent read-only tool results with short TTLs.

---

## 7. 🔍 Deep Dives — GenAI-Specific

### 7.1 🎯 Token & Context Budget Planning
- Keep a fixed, versioned system prompt + tool definitions (`~800` tokens) at the very start of every LLM request to maximize KV-cache prefix reuse (see [Streaming & KV-Cache](../../00-concepts/streaming-kv-cache/)).
- Retain the last `6–8` verbatim turns (`~1,200` tokens) and asynchronously compress older turns into a `~300`-token running summary so input tokens stay bounded regardless of call length. As of 2026-11-28, exact context-window limits vary by model; bounding prompt size protects TTFT far before hitting hard window limits.

### 7.2 📚 RAG vs. Fine-Tuning Decision
- Use **RAG / Tool Calls** for dynamic enterprise knowledge (account status, policies, schedules) because facts change in real time and require per-user ACL checks. Reserve lightweight fine-tuning (or prompt/style tuning) only for concise, spoken-style phrasing (short sentences, no Markdown bullets or URLs).

### 7.3 🔀 LLM Routing / Model Selection
- Default to a low-TTFT small/medium streaming model for routine conversational turns; escalate to a stronger reasoning model only when intent classification or multi-step tool planning requires it, with a fast fallback endpoint on timeout.

### 7.4 🛡️ Safety / Moderation / Red-Teaming Hooks
- **Input:** Scan streaming ASR transcripts for prompt injection and abuse; redact PII before logging.
- **Output:** Buffer LLM tokens into speakable clauses (`1` sentence / `8–12` words) and run a low-latency safety classifier on each clause before sending it to TTS. If a clause trips policy, cancel generation and play a cached safe refusal clip.

### 7.5 📈 Evaluation and Feedback Loops
- **Offline:** Replay recorded/synthetic audio suites (varying accents, background noise, interruptions) measuring ASR WER, endpointing false-cut rate, tool-call accuracy, and spoken naturalness.
- **Online:** Track p50/p95/p99 TTFA, barge-in stop latency, repeat-yourself rate (user repeats a query), hang-up rate mid-turn, and per-minute cost (As of 2026-11-28, reconcile token/character counters against actual provider invoices).

---

## 8. ⚖️ Trade-offs

- **Cascaded (`ASR -> LLM -> TTS`) vs. End-to-End S2S:** Choose **Cascaded** as the default for enterprise/tool-heavy voice assistants because text boundaries make RAG, tool auditing, PII redaction, and component-level cost tuning straightforward. Use **S2S** (or a **Hybrid** router) when paralinguistic expressiveness and ultra-low turn latency outweigh text auditability (see [COMPARISON.md](./COMPARISON.md)).
- **WebRTC vs. WebSocket:** Choose **WebRTC (UDP/SRTP/Opus)** for client-to-edge media to avoid TCP head-of-line blocking and gain native AEC/jitter handling; use **gRPC/WebSocket** only on low-loss edge-to-core cloud links.
- **Aggressive vs. Conservative Endpointing:** Aggressive silence timeouts lower TTFA but cause frustrating cut-offs; pairing acoustic VAD with semantic endpointing gives low latency on complete sentences without interrupting mid-thought pauses.

---

## 9. 🔮 Follow-up Questions

Be prepared to go deeper on barge-in history truncation, multi-language code-switching, speaking fillers during slow tool calls, call-recording privacy/residency, and self-hosting vs. API break-even economics — all worked out by level in [FOLLOW-UPS.md](./FOLLOW-UPS.md).
