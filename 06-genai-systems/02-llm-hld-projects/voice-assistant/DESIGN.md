# Real-Time Voice Assistant: System Design

This document details the chosen architecture for the voice assistant. It outlines the WebRTC signaling flow, the integration of Voice Activity Detection (VAD) algorithms, the orchestration of the AI pipeline, and the sequence of events during a user barge-in.

## 1. 📝 Requirements Clarification

### Functional Requirements
- Real-time conversational interface with voice input/output
- Low-latency response times
- Barge-in capabilities (user can interrupt the assistant)

### Non-Functional Requirements
- High availability (`99.9%` scenario target)
- Strict latency limits (`TTFA < 500 ms` post-endpointing scenario target)
- Scalability to handle high concurrent sessions

### GenAI-Specific Requirements
- Fast LLM inference with streaming text output
- High-quality streaming TTS synthesis
- Robust VAD for accurate endpointing

## 2. 📊 Back-of-Envelope Estimation

All values below are illustrative scenario assumptions:

- Target Latency: `< 500 ms` post-endpointing TTFA
- Concurrent Sessions: `10,000`
- Audio Bitrate: `32 kbps` (Opus, per direction)
- Network Bandwidth: `10,000 × 32 kbps = 320 Mbps` per direction (`640 Mbps` full-duplex before packet-header overhead)

## 3. 🏗️ Architecture Design

See the diagrams directory for detailed Mermaid visualizations.

### Latency Budget Table (Illustrative Scenario Assumption)

| Component | Target Latency | Notes |
| :--- | :--- | :--- |
| Network RTT | `50 ms` | Optimized via Edge PoPs |
| VAD / Endpointing Commit | `50 ms` | End-of-turn commit overhead (separate from the tuned silence-wait window) |
| ASR Processing | `100 ms` | Streaming chunk finalization |
| LLM TTFT | `150 ms` | Time to first text token / speakable clause |
| TTS Synthesis | `150 ms` | First audio chunk generation |
| **Total Post-Endpointing TTFA** | **`500 ms`** | `50 + 50 + 100 + 150 + 150 = 500 ms` |

## Section: Gateway Architecture

The design centers around a WebRTC gateway deployed at edge PoPs. This gateway handles media negotiation and forwards audio streams to a centralized processing cluster via gRPC. The processing cluster orchestrates the ASR, LLM, and TTS services. We employ an event-driven architecture to manage asynchronous tasks such as user barge-in. State is maintained in a fast in-memory store (such as Redis) to track active session contexts with low lookup latency, enabling stateless orchestration services to scale horizontally as concurrent call volume grows.

## 📊 Diagrams

- [Edge placement](./diagrams/edge_placement.mmd) - shows user traffic routed to a nearby edge PoP for low-latency voice processing.
- [Interruption sequence](./diagrams/interruption_sequence.mmd) - shows the barge-in sequence: a user interruption over WebRTC propagating to stop playback and generation.
