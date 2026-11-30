# Bot Detection — Strong Answer Outline (Time-Boxed)

Say: "I will separate fast inline risk scoring from slower investigation loops, then tune enforcement by false-positive budget so the system blocks abuse without punishing legitimate users."

This outline expands each segment with the specific moves a strong answer makes. All numbers trace to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md).

## 0-6 min: Requirements
- Clarify abuse surfaces, FP budget, and policy response model.
- Fix the error economics first: a false positive blocks a paying user; a false negative lets one request through. That asymmetry drives everything - graduated remediation, fail-open timeouts, appeal paths.
- Scope: account-level adversarial detection, not generic content moderation. Targets: < 150ms P95 decision latency, 99.9% availability, abuse prevalence < 1% after heuristics.

## 6-12 min: Estimation
- Estimate event throughput and reviewer label capacity.
- 500M DAU x 3 attempts = 1.5B gateway requests/day (~17.4K avg QPS, ~52K peak at 3x burst), ~104 MB/s at 2 KB/request - bandwidth trivial.
- The forcing pair: ~52K peak req/sec against a < 5ms inline risk budget with < 2ms feature fetch - deep ML cannot run inline, so the two-speed architecture is forced.
- Labels: ~1M investigator labels/day. Scarcity makes label economy (appeals, challenge outcomes, active learning) a design input.

## 12-20 min: API + risk-state model
- Define evaluate/status/appeal/label contracts and state machine.
- `POST /evaluate` -> `{risk_score, action, challenge_type, reason_code}`; the reason code is load-bearing for appeals and policy tuning.
- Graduated actions: allow, silent PoW, CAPTCHA-class challenge, MFA step-up for critical actions, hard 403 only for high-confidence volumetric attacks - distinct friction controls chosen by risk, not a rigid ladder.
- Appeals and investigator labels are write APIs that produce the system's best training data.

## 20-34 min: Architecture
- Present layered detection, policy actions, and feedback loop.
- Inline: gateway -> risk engine -> Redis (Lua sliding-log rate limits per IP/subnet/fingerprint + cached profiles) -> decision under 5ms, fail-open on timeout.
- Async: SDK telemetry (consent-gated, category-mapped keys, 30-day TTL) -> Kafka -> Flink temporal features -> Cassandra + Redis hot profile.
- Consistency boundary: inline counters strongly consistent; behavioral profiles eventually consistent - state the accepted "first-hit" window explicitly.
- Degraded mode: ML serving down -> pure heuristics + rate limiting; Redis down -> fail-open + async logging; Kafka partition down -> SDK backoff, models on last known state.

## 34-42 min: Deep dives
- Adversarial drift, calibration by action band, active learning.
- Signal honesty: JA3/canvas fingerprints are noisy hints (NATs, browser upgrades) - weighted and decayed, never deterministic.
- Adversarial layer: headless-browser leaks, IP velocity/geojumping for residential proxies - async because it misses the inline budget.
- Drift playbook: monitor solve rates and feature distributions, retrain daily/weekly on fresh labels, canary by cohort, heuristic fallback stays warm.

## 42-45 min: Wrap-up
- Explain why graded enforcement balances trust and abuse impact.
- Restate: two-speed architecture (latency-forced), graduated remediation (FP-economics-forced), feedback loop (adversary-forced).
- One evolution step: at 10x, fingerprint-cardinality pressure on Redis pushes rate limiting toward Count-Min Sketch.

## Numbers to Have on Call

- 500M DAU, 1.5B requests/day, ~52K peak QPS, < 5ms inline budget, < 2ms feature fetch.
- ~1M investigator labels/day; abuse prevalence < 1% after heuristics.
- Retention: behavioral telemetry 30 days, client fingerprints ~24h.

Reciting the forcing pair (52K QPS x 5ms) before naming any tool is what makes the architecture sound derived rather than memorized.

## Beginner vs Staff

### Beginner
- Pitches a model and a block button.
### Staff
- Pitches the decision system around the model - budgets, friction tiers, appeal economics, drift operations - and knows exactly which errors it makes on purpose.
