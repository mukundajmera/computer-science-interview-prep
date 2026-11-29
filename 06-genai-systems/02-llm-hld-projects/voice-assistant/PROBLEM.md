# Real-Time Voice Assistant: Problem Statement

## Problem Overview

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
