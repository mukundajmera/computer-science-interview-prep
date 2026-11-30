# Real-Time Voice Assistant: Architecture & Transport Comparisons

Designing a production voice assistant hinges on two foundational choices: **how audio is processed into a spoken response** (cascaded vs. end-to-end speech-to-speech vs. hybrid) and **how audio travels between client and server** (WebRTC vs. WebSocket).

> **Currentness Note (As of 2026-11-28):** Exact latency, prosody quality, tool-calling accuracy, and per-minute API pricing for speech-to-speech and cascaded providers evolve rapidly. Treat the architectural trade-offs below as structural properties and verify vendor-specific metrics against current provider documentation before committing to a stack.

## 1. Speech Processing Pipeline: Cascaded vs. End-to-End S2S vs. Hybrid

See [architecture diagram](./diagrams/architecture.mmd) for how the cascaded and speech-to-speech paths sit behind the same Voice Orchestrator.

| Dimension | Cascaded (`ASR -> LLM -> TTS`) | End-to-End Speech-to-Speech (`S2S`) | Hybrid (Cascaded + S2S / Fast-Path) |
| :--- | :--- | :--- | :--- |
| **How It Works** | Streaming ASR transcribes audio to text -> LLM streams text tokens -> streaming TTS synthesizes audio | Single multimodal model consumes audio tokens directly and emits audio tokens directly | Routes latency-sensitive chitchat/prosody turns to S2S and complex tool/RAG/compliance turns to cascaded |
| **Latency Profile** | Higher structural floor due to three serialized hops (`ASR finalization + LLM TTFT + TTS first chunk`) | Eliminates separate ASR and TTS serialization hops; lowest structural TTFA floor | Low TTFA on fast-path turns; cascaded latency on tool-heavy or regulated turns |
| **Paralinguistic Cues (Tone, Emotion, Pace)** | Lost at the ASR text bottleneck unless separate prosody classifiers are added | Preserved natively in both input understanding and output vocal delivery | Preserved on S2S turns; text-only on cascaded turns |
| **Tool Calling, RAG & Guardrails** | Mature and transparent: inspect, redact, log, and moderate exact text before LLM and before TTS | Harder to audit and moderate mid-stream; tool calling and strict grounding are less uniform across providers (As of 2026-11-28) | Keeps strict text auditability where compliance or complex tool chains require it |
| **Modularity & Vendor Lock-In** | High modularity: swap ASR, LLM, or TTS independently for language coverage or unit economics | High vendor lock-in to a single multimodal model provider | Moderate complexity: requires maintaining two inference integrations and a router |
| **Debugging & Eval** | Easy to isolate failures (ASR WER vs. LLM reasoning vs. TTS pronunciation) | Harder to attribute whether an error came from hearing, reasoning, or vocalization | Requires unified turn-level tracing across both execution paths |
| **Unit Economics** | Predictable component-level optimization (smaller LLM, cheaper TTS, prompt caching) | Audio-token billing can be expensive on long multi-turn calls if full audio history stays in context (As of 2026-11-28) | Balances unit economics by using cheaper cascaded tiers for routine or text-heavy turns |

### Pipeline Recommendation

- **Default for Enterprise, Regulated, or Tool-Heavy Assistants:** Start with a **Cascaded Streaming Pipeline (`ASR -> LLM -> TTS`)**. Its component boundaries make PII redaction, RAG grounding, deterministic tool-call auditing, and independent cost optimization straightforward, while still hitting `< 500–800 ms` post-endpointing TTFA when all three stages stream in parallel.
- **When to Choose End-to-End S2S:** Choose S2S when natural vocal expressiveness, overlapping speech, or minimal turn-taking delay is the primary product differentiator (for example, language tutoring or consumer companion apps) and strict text-level compliance auditing is secondary.
- **When to Evolve to Hybrid:** Adopt a hybrid router once traffic justifies the operational overhead—using S2S or a fast small-model path for conversational turns and falling back to a cascaded pipeline with explicit text guardrails for transactions, RAG lookups, or regulated disclosures.

## 2. Real-Time Audio Transport: WebRTC vs. WebSocket

| Dimension | WebRTC (`UDP / SRTP / Opus`) | WebSocket (`TCP / TLS`) |
| :--- | :--- | :--- |
| **Underlying Transport** | UDP with ICE/STUN/TURN NAT traversal and SRTP encryption | Single persistent TCP connection upgraded from HTTP/HTTPS |
| **Packet Loss & Jitter Behavior** | Drops late packets rather than stalling the stream; Opus FEC/PLC masks minor loss smoothly | **TCP head-of-line blocking:** one lost packet stalls all subsequent audio frames until retransmission completes |
| **Built-In Media Stack** | Native browser/mobile acoustic echo cancellation (AEC), automatic gain control (AGC), noise suppression, and adaptive bitrate | None built-in; client must capture raw PCM/Opus, manage AEC/jitter buffers, and handle playback scheduling manually |
| **Operational Complexity** | Higher: requires signaling server, ICE/STUN, TURN relays for strict corporate firewalls, and stateful media gateways at edge PoPs | Lower: traverses standard port `443` proxies and load balancers with minimal infrastructure |
| **Latency on Lossy Mobile Networks** | Stable and predictable even under moderate packet loss (e.g., `1%–5%` scenario assumption) | Spikes sharply under packet loss as TCP backs off and retransmits stale audio |
| **Best Fit** | Browser and mobile end-user voice clients over consumer Wi-Fi or cellular networks | Server-to-server streaming (e.g., telephony/SIP gateway to AI orchestrator) or tightly controlled corporate networks where UDP is blocked |

### Transport Recommendation

- **Client <-> Edge PoP:** Use **WebRTC over UDP** as the primary transport, with **TURN over TLS (port 443)** as the automatic fallback for restrictive enterprise firewalls. Never build a consumer mobile voice client on raw WebSockets if you care about barge-in responsiveness on cellular networks.
- **Edge PoP <-> Core AI Cluster:** Use persistent, multiplexed **gRPC (HTTP/2) or WebSocket** streams over a low-loss cloud backbone. Inside the cloud data-center network, packet loss is negligible, so TCP-based streaming simplifies load balancing, observability, and service-mesh routing.
- **Control Plane (Signaling & Barge-In Metadata):** Pair WebRTC media tracks with either a **WebRTC DataChannel** or a lightweight control WebSocket for structured JSON events (`interrupt`, `transcript_partial`, `tool_status`, `turn_id` acknowledgments).

## 3. Summary Decision Matrix

| Decision | Primary Recommendation | Fallback / Exception |
| :--- | :--- | :--- |
| **AI Pipeline** | Streaming Cascaded (`ASR -> LLM -> TTS`) | End-to-End S2S for expressive consumer voice; Hybrid at scale |
| **Client Transport** | WebRTC (Opus over UDP/SRTP) | TURN/TLS or WebSocket only when UDP is blocked by firewall |
| **Edge-to-Core Transport** | Persistent gRPC bidirectional streams | Managed regional WebSocket gateway for third-party APIs |
| **Session State Store** | In-memory store (e.g., Redis) for active turn state + durable store for transcripts | Single-node memory only for local prototypes |
