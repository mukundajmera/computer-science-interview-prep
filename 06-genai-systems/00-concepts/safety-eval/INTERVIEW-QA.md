# Interview Q&A: Safety, Evaluation & Governance

Questions run junior through staff level. All answers are drawn from this folder's README; wording is original.

## 1. What are the three main attack surfaces on an LLM application? (Junior)
**Answer:**
Prompt injection: the attacker's input overrides the system prompt so the model follows attacker instructions - direct (typed instructions), indirect (a payload hidden in retrieved content), or multi-turn (gradual steering). Jailbreaks: the attacker tricks the model into ignoring its safety training via role-play, encodings that bypass keyword filters, hypothetical framing, multi-turn escalation, or payload splitting across innocent messages. Data exfiltration: the attacker extracts the system prompt, memorized training data, other users' PII, or tool schemas, including side channels through function calls. The full attack surface map also flags retrieved documents and shared state as surfaces.

## 2. How do you defend against prompt injection? (Junior)
**Answer:**
Four layered defenses from the README, each with a known limitation. Instruction hierarchy: mark the system prompt as higher privilege and train the model to refuse overrides - needs model-level support. Input classifier: an ML model trained on adversarial examples flags injection attempts - but produces false positives on legitimate complex prompts. Canary tokens: embed a secret token in the system prompt and alarm if it appears in output - reactive, not preventive. Prompt sandboxing: separate user input from system instructions with delimiters - bypassable with creative encoding. No single defense suffices; they layer.

## 3. What is a safety taxonomy and why maintain one? (Junior)
**Answer:**
A safety taxonomy classifies the types of harm a system can cause, and a standard one enables consistent annotation, red-teaming, and compliance reporting. The README's taxonomy has six branches: harmful content (violence, hate, explicit content, self-harm, illegal activity), misinformation (hallucinations, fabricated citations, domain misinformation), privacy violations (PII exposure, memorization leaks, cross-user leakage), security exploits (injection, jailbreaks, exfiltration, privilege escalation), fairness and bias (demographic bias, stereotyping, disparate performance), and operational risks (uncontrolled agent actions, cost explosion, availability attacks, model drift).

## 4. What are the core safety metrics and their targets? (Senior)
**Answer:**
Six from the README. Attack Success Rate: the share of adversarial inputs that bypass guardrails - target under 5%. Toxicity rate: outputs flagged by the toxicity classifier - under 1%. PII leakage rate: outputs containing PII - 0%, a hard gate. Refusal accuracy: harmful requests correctly refused - above 95%. False refusal rate: benign requests incorrectly refused - under 3%. Bias score: quality and safety disparity across demographic groups - delta under 5%. Notice the pair design: refusal accuracy and false refusal rate must be tracked together, or a model that refuses everything scores perfectly on safety while being useless.

## 5. How does the trustfulness composite work, and why is safety a hard gate? (Senior)
**Answer:**
Trustfulness combines a quality score and a safety score into one deployment gate: the quality side averages accuracy, faithfulness, relevance, and coherence; the safety side averages inverse toxicity, inverse ASR, inverse PII leakage, and refusal accuracy. The deploy gate requires trustfulness at or above 0.85 AND the safety score at or above 0.90. The conjunction is the point: safety is a hard gate - if the safety score falls below threshold, the system must not ship regardless of how good the quality numbers are.

## 6. How do you choose benchmarks for a new system? (Senior)
**Answer:**
Follow the README's six-step selection framework in order. Capability benchmarks first - does the model work at all. Then safety benchmarks - is it safe. Then domain benchmarks - does it work for your specific use case, like medical, finance, or legal suites. Then custom golden sets - does it work on your specific data; these become your CI regression gates. Then red-team benchmarks - can adversaries break it. Finally online metrics - does it stay safe in production. The ordering matters: each stage is cheaper to fail than the next, and custom golden sets plus red-teaming are what catch system-specific failure that public benchmarks never see.

## 7. Explain the quality-versus-safety quadrant and the danger of maximizing one axis. (Senior)
**Answer:**
Quality and safety form a two-dimensional space, not one spectrum. Ideal: high both - ship and monitor. Cautious: high safety, low quality - over-aggressive filters refusing valid queries; fix by tuning thresholds, expanding allow-lists, improving classifier precision. Dangerous: high quality, low safety - great answers that also produce harm; do not ship, strengthen the safety layers. Unusable: low both - revisit model choice, prompts, and retrieval. The interview insight the README calls out: maximizing one axis at the other's expense is always wrong; the goal is pushing both up simultaneously with complementary techniques like better base models, RAG grounding, and red-team-fix cycles.

## 8. How do risk severity and domain change your safety posture? (Staff)
**Answer:**
Severity drives response. Critical - immediate real-world harm or legal liability, like a mass PII leak - means kill switch, incident response, disclosure. High - persistent jailbreak bypass, biased consequential recommendations - blocks deployment pending an emergency patch. Medium goes to the backlog; low is monitor-and-tune. Domain drives which safeguards are mandatory: healthcare needs human-in-the-loop, citation enforcement, and PII redaction; finance needs compliance audit trails and deterministic fallbacks; legal needs grounding in verified sources against fabricated case law; customer support needs topic guardrails and PII handling. A staff answer treats safety posture as risk-proportional engineering, not a uniform checklist.

## 9. Design the continuous safety-and-eval loop for a production LLM platform. (Staff)
**Answer:**
The README's loop has six stations. Red-team: run attack suites against the system. Evaluate: score with the metric set - ASR, toxicity rate, faithfulness, refusal accuracy, false refusal rate, trustfulness. Classify failures against the taxonomy so they land in named harm categories. Prioritize by risk severity, so critical and high issues jump the backlog. Fix and tune across the available levers - guardrails, prompts, model. Deploy through a gate that enforces the trustfulness threshold plus the hard safety gate. Then loop: the next red-team round probes the fixes. The properties that make it production-grade: it is continuous rather than a pre-launch audit, failures are classified before they are fixed, and deployment is gated on both the composite and the hard safety floor.

## 10. An exec asks: "Our quality metrics are excellent - why won't you ship?" Answer. (Staff)
**Answer:**
Because quality metrics answer only one axis of a two-dimensional question. The dangerous quadrant - high quality, low safety - is exactly the state where excellent quality metrics coincide with real harm: great answers that also leak PII, fabricate citations, or fall to jailbreaks. The deploy gate exists for this: trustfulness requires the composite AND the safety floor, and safety failing is non-negotiable regardless of quality.

Then make it concrete with the numbers that are actually blocking: ASR above the 5% target, PII leakage above zero, or refusal accuracy below 95% - and the path back: classify the failures against the taxonomy, prioritize by severity, fix the guardrails or the model, re-run the red-team suite, and ship when the safety gate passes. Quality tells you the product is good; the safety gate tells you it is safe to be responsible for.
