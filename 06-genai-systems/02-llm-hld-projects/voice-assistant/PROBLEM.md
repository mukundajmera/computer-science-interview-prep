# Real-Time Voice Assistant: Problem Statement

The goal is to design a high-level architecture for a real-time conversational voice assistant capable of low latency interactions, barge-in (interruption) handling, and high concurrency. The problem involves deciding between cascaded architectures (ASR -> LLM -> TTS) and end-to-end speech-to-speech models, selecting appropriate transport protocols like WebRTC, and managing endpointing to know when the user has finished speaking.

## Section: Interactive AI Constraints

The core problem is delivering a highly responsive, conversational AI experience over variable network conditions. Users expect interactions comparable to human conversations, which necessitates a stringent latency budget (e.g., < 800ms TTFA) [Source: Voice Assistant Latency Studies]. The challenge is balancing this requirement against the computational intensity of generative models and the financial cost of running continuous speech processing pipelines at scale (often exceeding $10,000/month for large deployments [Source: Cloud Architecture Cost Models]). Managing interruptions (barge-in) within 150ms and accurately determining turn-taking boundaries further complicate the problem space [Source: Real-Time Communication Standards].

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
