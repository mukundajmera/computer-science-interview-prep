# Design Approach for Bot Detection

The architecture this plan builds toward is in [DESIGN.md](./DESIGN.md): an inline risk engine (< 5ms, fail-open) backed by Redis counters/profiles at the gateway, plus an async behavioral pipeline (SDK telemetry -> Kafka -> Flink features -> Cassandra + Redis) and a challenge/appeal/investigator feedback loop.

## Interview flow (45 minutes)

| Phase | Time | Focus |
|---|---|---|
| Clarify problem | 6 min | account surfaces, remediation policy, FP budget |
| Estimation | 6 min | event rates, prevalence, investigator throughput |
| API + state model | 8 min | account risk state and action lifecycle |
| Architecture | 13 min | feature stream, risk engine, policy action path |
| Deep dives | 9 min | label strategy, anomaly detection, calibration |
| Wrap-up | 3 min | drift playbook and rollout safety |

## Suggested execution order

1. Set business objective and false-positive guardrails.
2. Define risk-state machine for accounts.
3. Build layered detection (rules + supervised + anomaly).
4. Add remediation policy and appeal/investigator feedback loop.
5. Close with adversarial drift and fail-safe operation.

## Framing: The Latency Budget Picks the Architecture

Open with the forcing constraint: the inline risk engine has under 5ms (feature fetch under 2ms from Redis) on a path serving ~52K peak req/sec, while the overall decision budget is < 150ms P95 (PROBLEM). Deep inference cannot live inline. So the design is two-speed: fast rules, Bloom filters, cached profiles, and lightweight models inline; heavy behavioral ML asynchronously. Say the availability rule with it: on timeout the engine fails OPEN - a missed bot is cheaper than a blocked customer, and the trade-off table names the revisit trigger (financial loss from successful attacks).

## Estimation: What Each Number Forces

- 500M DAU, 1.5B gateway requests/day (3 attempts per DAU: 1B legitimate + 500M blocked bot attempts) = ~17.4K avg QPS, ~52K peak (3x burst), ~104 MB/s at 2 KB per request - bandwidth trivial, latency everything.
- Investigator labels: ~1M/day at 100 bytes = ~100 MB/day - labels are scarce and expensive, so label economy (appeals, challenge outcomes) is a design input, not an ops detail.
- Abuse prevalence after heuristics < 1% (PROBLEM): the classifier operates on a pre-filtered stream; base rates make raw accuracy meaningless - precision/recall per action band is the metric.

## API + State Model: Actions, Not Just Scores

- `POST /evaluate` returns `{risk_score, action, challenge_type, reason_code}` - the reason code matters because remediation and appeal both need it.
- Actions are graduated: allow, silent PoW, CAPTCHA-class challenge, step-up MFA for critical actions, hard 403 for high-confidence volumetric attacks. The DESIGN is explicit that PoW/CAPTCHA/MFA are different friction and accessibility controls chosen by risk, not a rigid ladder.
- Appeals and investigator labels are first-class write APIs - they produce the highest-quality training labels in the system.

## Architecture: Inline vs Async Split

1. **Inline:** gateway -> risk engine -> Redis (rate-limit counters via Lua sliding logs, cached risk profiles) -> decision in < 5ms. Multi-dimensional limits: per IP, per subnet, per device fingerprint - so a botnet across thousands of IPs sharing one fingerprint is still throttled.
2. **Async:** SDK telemetry (mouse curvature, keystroke timing, sensor data - batched, consent-gated, category-mapped keys so no PII) -> Kafka -> Flink temporal features -> Cassandra (30-day TTL) + Redis hot profile.
3. **Consistency boundary:** inline block decisions need strongly consistent Redis counters; behavioral profiles are eventually consistent - the accepted "first-hit" window where a new bot gets one or two requests through before the pipeline catches it.

## Deep Dives to Prepare

- **Signal honesty:** JA3/TLS and canvas fingerprints are noisy, version-dependent hints - never deterministic block rules; decay their weight and combine signals (NATs and browser upgrades are the FP populations).
- **Adversarial ML:** headless-browser leaks (navigator.webdriver, missing plugins), IP velocity/geojumping for residential proxies; async because deep inference misses the inline budget.
- **False-positive path:** low-friction challenge for uncertain shared-IP traffic, self-service appeals, accessibility-safe alternatives (audio challenge, email MFA), overturned labels fed back to training.
- **Failure stories:** Redis timeout -> fail-open + async log; Kafka partition down -> SDK retries with backoff, models run on last known state.

## Wrap-Up

Restate: two-speed architecture forced by the latency budget, graduated remediation because false positives are the expensive error, and the label feedback loop because attackers adapt daily.

## Beginner vs Staff

### Beginner
- Designs a classifier with a block button.
### Staff
- Designs the decision policy around the classifier - latency budgets, friction tiers, appeal economics, and the drift playbook - because the model is the easy part.
