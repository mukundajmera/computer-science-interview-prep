# Real-Time Voice Assistant: Problem Statement

## Problem Statement

Design a high-level architecture for a real-time conversational voice assistant that supports natural, low-latency spoken dialogue, mid-sentence user interruptions (barge-in), and high concurrent call volume over unpredictable consumer networks.

Unlike text chat, where users tolerate multi-second pauses before reading a paragraph, spoken conversation feels broken when turn-taking pauses stretch too long or when the assistant talks over a user who is trying to interrupt. The core architectural challenge is coordinating real-time audio transport, turn-boundary detection (Voice Activity Detection and endpointing), streaming model inference, and interruption cancellation under a tight latency and per-minute cost budget.

**Related Concept Docs:**
[Streaming & KV-Cache](../../00-concepts/streaming-kv-cache/) · [Token Economics: Cost & Latency](../../00-concepts/token-cost-latency/) · [LLM System Design](../../00-concepts/llm-system-design/) · [Safety & Governance](../../00-concepts/safety-governance/)

**Diagrams:**
[Architecture](./diagrams/architecture.mmd) · [Edge Placement](./diagrams/edge_placement.mmd) · [Interruption Sequence](./diagrams/interruption_sequence.mmd)

## Functional Requirements

- **Full-Duplex Voice Dialogue:** Stream user speech to the backend while simultaneously playing synthesized assistant audio back to the user.
- **Barge-In (Interruption Handling):** Detect when the user starts speaking during assistant playback, stop playback promptly, cancel in-flight model and synthesis work, and commit only the portion of the assistant turn the user actually heard.
- **Turn-Taking & Endpointing:** Distinguish natural mid-sentence pauses from end-of-turn silences so the assistant neither cuts users off prematurely nor stalls awkwardly.
- **Multi-Turn Context & Tool Use:** Maintain conversation state across turns and support calling external tools (for example, calendar lookup or order status checks) without leaving unexplained dead air.
- **Pipeline Flexibility:** Support evaluating and choosing between a cascaded pipeline (streaming ASR -> streaming LLM -> streaming TTS), an end-to-end speech-to-speech (S2S) model, or a hybrid design.

## Non-Functional Requirements (Scenario Assumptions)

All numeric targets below are illustrative interview scenario assumptions, not industry benchmarks:

| Dimension | Scenario Target | Notes |
| :--- | :--- | :--- |
| **Time-to-First-Audio (TTFA)** | `< 500 ms` p50, `< 800 ms` p95 (post-endpointing) | Measured from end-of-turn commit to first audible speech frame at the client |
| **Barge-In Stop Time** | `< 150 ms` | Measured from user speech onset to local audio playback halt |
| **Concurrency** | `10,000` simultaneous active voice sessions | Drives edge gateway sizing, GPU inference concurrency, and bandwidth |
| **Availability** | `99.9%` for session establishment and active media routing | Graceful fallback if a single region or model endpoint degrades |
| **Audio Transport** | Resilient to mobile jitter and `1%–5%` packet loss | Prefer UDP-based real-time media (WebRTC) over head-of-line-blocked TCP |
| **Unit Economics** | Track explicit per-minute session cost | As of 2026-11-28, vendor API pricing and GPU hosting rates vary by provider; model with labeled assumptions and arithmetic |

## Key Design Decisions to Resolve

1. **Pipeline Architecture:** Cascaded (ASR -> LLM -> TTS) vs. end-to-end speech-to-speech vs. hybrid routing (see [COMPARISON.md](./COMPARISON.md)).
2. **Transport Protocol:** WebRTC (UDP/SRTP/Opus) vs. WebSockets (TCP) for mobile and browser clients.
3. **Edge vs. Core Placement:** Terminating media and running lightweight VAD at edge PoPs while keeping heavy GPU inference in regional core clusters.
4. **Cost & Latency Control:** Controlling continuous streaming compute, KV-cache prefix reuse, and per-minute session economics at scale.

## Out of Scope

- Training acoustic models, foundation LLMs, or custom neural vocoders from scratch.
- Hardware microphone array DSP design (assume client SDKs provide standard acoustic echo cancellation and noise suppression).
- Billing ledger and telephony carrier (PSTN/SIP) regulatory licensing details, though SIP gateway integration is a valid follow-up.

## Section: Interactive AI Constraints

The core problem is delivering a highly responsive, conversational AI experience over variable network conditions. Users expect interactions comparable to human conversations, which necessitates a stringent latency budget (e.g., < 800ms TTFA). The challenge is balancing this requirement against the computational intensity of generative models and the financial cost of running continuous speech processing pipelines at scale (often exceeding $10,000/month for large deployments). Managing interruptions (barge-in) within 150ms and accurately determining turn-taking boundaries further complicate the problem space.

## Why this is hard

The hard part is not any single component; ASR, LLMs, and TTS all exist as commodities. The hard part is the composition: making three stochastic, latency-heavy stages feel like one human-speed conversation. Endpointing (knowing when the user finished), barge-in (knowing when to stop talking), and cascading errors (a mishearing steering the reply) are all boundary problems that text systems never face.

## Clarifications to ask before designing

- Cascaded pipeline or end-to-end speech-to-speech, and who decides?
- What TTFA budget does the product promise, and measured where?
- Is barge-in required at launch, and what cancellation latency is acceptable?
- What concurrency must a single deployment hold (persistent connections are the constraint)?
- Which languages and acoustic environments are in scope?

## End-to-end scenario

1. The client opens a WebRTC session to the nearest edge node.
2. Edge VAD detects speech start; audio streams to ASR, which emits partial transcripts.
3. Endpointing decides the user finished; the final transcript goes to the LLM.
4. The LLM streams tokens; early text is chunked to TTS, which streams audio back.
5. Mid-response, the user speaks: barge-in detects it, generation aborts, history records an interrupted turn, and the new utterance is processed.

## Constraints

- Latency budget and barge-in responsiveness as stated above (scenario assumptions with sources cited in the original text).
- Persistent WebRTC connections bound concurrency per node.
- Continuous ASR plus LLM inference set the cost floor per active minute.

## Out of scope

- Wake-word detection and device hardware.
- Telephony integration (PSTN gateways).
- Voice cloning or speaker personalization.

## Non-Goals for the Interview Answer

- Do not design the ASR or TTS models themselves; treat them as services with latency and cost characteristics.
- Do not spend the hour on the LLM's conversational quality; the problem is the real-time pipeline around it.

## Signals the problem is testing

- Whether you notice that voice changes the interface contract: full-duplex, interruptible, and latency measured in audio time.
- Whether cost appears unprompted, because continuous speech pipelines are expensive per minute compared to text.

## Glossary for the Interview

- **TTFA**: time-to-first-audio; the latency the user actually feels.
- **VAD**: voice activity detection; decides when speech is present.
- **Endpointing**: deciding the user has finished a turn.
- **Barge-in**: the user interrupting the assistant mid-response.
- **Cascaded pipeline**: ASR, then LLM, then TTS as separate stages.
- **S2S**: end-to-end speech-to-speech models skipping the text intermediate.

## Cross-links

- [Approach](./APPROACH.md)
- [Pitfalls](./PITFALLS.md)
- [Rubric](./RUBRIC.md)
