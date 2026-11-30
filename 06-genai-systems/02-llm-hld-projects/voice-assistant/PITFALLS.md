# Real-Time Voice Assistant: Common Pitfalls

Designing real-time voice systems introduces unique challenges not present in text-based chat. From dealing with noisy audio and aggressive VAD models that cut users off, to the complexities of cancelling inflight generations during an interruption, this document covers what can go wrong.

## Section: Latency and Cost Oversights

A major pitfall is improper VAD configuration. If the silence threshold is too short (<300ms), the system cuts users off; if too long (>1000ms), the assistant feels sluggish [Source: UX Research on Conversational Agents]. Another pitfall is ignoring the cost of WebRTC persistent connections and LLM inference, which can escalate quickly to $0.15/minute [Source: LLM API Pricing Tiers]. Additionally, cascading errors—where ASR mistakes (5% WER [Source: Speech Recognition Baselines]) propagate to the LLM and then to TTS—can severely degrade the user experience. Neglecting network jitter and packet loss handling in the WebRTC configuration is also a common oversight that leads to choppy audio.

## Additional pitfalls to prepare

1. **Barge-in that does not actually cancel.** *Signal:* the assistant keeps talking over the user, or the history contains a reply to a question that was abandoned. *Fix:* propagate the interruption to the in-flight generation (abort upstream) and mark the turn as interrupted in history. *Validation:* an interruption fixture asserting generation stops and history is consistent.
2. **Optimizing text latency instead of audio latency.** *Signal:* LLM TTFT looks great but users still wait; the TTS stage was never measured. *Fix:* budget and measure TTFA end to end, per stage. *Validation:* a per-stage latency breakdown in the test report.
3. **Noisy-environment VAD false positives.** *Signal:* the assistant wakes on background speech and answers nobody. *Fix:* tune VAD aggressiveness for the deployment environment and require a minimum speech duration before endpointing starts. *Validation:* fixtures with background-noise audio.
4. **Jitter and packet loss untreated.** *Signal:* choppy audio on real networks despite good lab numbers. *Fix:* use WebRTC's jitter buffer and loss concealment, and test on degraded networks, not localhost. *Validation:* a network-impairment test pass.

## The pattern underneath

Voice systems fail at the boundaries: silence detection, interruption, network degradation, and the ASR-to-LLM handoff. Text-chat instincts underweight all four because text has no endpointing problem and no continuous-media cost model.

## Review cues

- Does the candidate measure TTFA per stage or quote one number?
- Is barge-in designed as cancellation plus history update, or just detection?
- Is cost per active minute estimated with both compute and connection time?

## Recovery moves

- If VAD is a magic box, ask for the threshold and both failure directions.
- If the pipeline is drawn as strict stages, ask what overlaps.
- If cost is hand-waved, ask for the per-minute breakdown.

## Pre-submission checklist

- [ ] TTFA budget exists per stage.
- [ ] Barge-in cancels in-flight work and repairs history.
- [ ] VAD thresholds are configurable and justified.
- [ ] Jitter and loss handling are in the transport config.
- [ ] Cost per active minute is estimated.

## Level expectations

- **Mid-level**: VAD both-directions failure and the cascaded-error problem.
- **Senior**: barge-in as cancellation plus history repair, and per-stage TTFA measurement.
- **Staff**: cost modeling per active minute and degraded-network validation as a launch gate.

## Cross-links

- The APPROACH file's latency budget is where these pitfalls show up as numbers.
- The RUBRIC's red flags map one-to-one onto the checklists here.

## Two more worth naming

1. **Conversation history that ignores interruptions.** *Signal:* after a barge-in, the model responds to context the user already abandoned. *Fix:* interrupted turns are recorded as interrupted; the model sees the truncation. *Validation:* history inspection after an interruption fixture.
2. **Chunk-size dogma.** *Signal:* a fixed small chunk size is applied everywhere, burning overhead on fast networks. *Fix:* adaptive chunking tied to measured network conditions. *Validation:* overhead measurement at two chunk sizes on two network profiles.

## Interview calibration note

A candidate who names only the VAD threshold issue has read the file; a candidate who adds barge-in cancellation, per-stage measurement, and cost modeling has designed the system. Score for the second list.

## One-line summary for review

Voice pitfalls are boundary failures: silence detection, interruption, network reality, and stage handoffs; check each boundary before trusting the architecture diagram.

*Keep the two failure directions of every threshold in view: too tight and too loose are both user-facing bugs.*
