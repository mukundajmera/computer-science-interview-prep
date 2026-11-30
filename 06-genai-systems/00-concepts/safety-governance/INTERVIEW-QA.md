# Interview Q&A: Safety & Governance

Questions run junior through staff level. All answers are drawn from this folder's README; wording is original.

## 1. What is hallucination and what are the three complementary mitigation strategies? (Junior)
**Answer:**
Hallucination is when the model generates plausible-sounding but factually incorrect content. The README layers three strategies. Grounding via retrieval: fetch authoritative documents and inject them into context, instructing the model to answer only from the provided context. Citation enforcement: every claim maps to a source ID, and references are verified to exist. Post-generation verification: confidence scoring gates low-confidence outputs to an "I don't know" response, and a fact-check pass - a second model call or rule check - validates claims against sources. For knowledge-intensive tasks, grounding plus citation enforcement is the strongest mitigation.

## 2. Compare the four toxicity and bias detection approaches. (Junior)
**Answer:**
Keyword and regex blocklists: high precision but low recall - easy to evade. ML classifiers: high precision and high recall, the standard workhorse. LLM-as-judge: a strong model scoring output against a rubric - very high on both, at higher cost. Human review: the escalation queue for edge cases - highest precision, variable recall, and it does not scale. Mitigation is separate from detection and runs from pre-training data curation through fine-tuning and alignment, system-prompt guardrails, output rewriting that removes bias while preserving intent, and demographic parity audits with published bias reports.

## 3. Describe the layered content-filtering architecture. (Junior)
**Answer:**
Defence in depth: an input filter chain before the model and an output filter chain after it. Input side: prompt-injection detector (a classifier trained on adversarial examples), topic blocklist (embedding similarity against a deny-list), abuse rate limiter (token bucket per user or IP), and PII redaction (NER plus regex). Output side: toxicity classifier, PII scanner using the same NER pipeline, format and schema validation against the output contract, and a hallucination checker cross-referencing claims with retrieved context. No single layer catches everything, which is exactly why the architecture is layered.

## 4. Walk through correct PII handling end to end. (Senior)
**Answer:**
Detect with NER models plus regex for structured patterns like SSNs and card numbers. Mask before the model call: replace each detection with a placeholder token like [EMAIL] or [SSN], so raw PII never enters model context without explicit consent. Store the original-to-token mapping in an encrypted, short-lived tokenized vault. Optionally re-hydrate after generation, swapping placeholders back for the originals in the response. Around the pipeline: strip PII from prompt and completion logs with a retention TTL of 30 days or less, gate processing on the PII categories the user consented to, and keep an audit trail logging every PII access into the observability stack.

## 5. What latency does a full safety stack add, and how do you budget it? (Senior)
**Answer:**
The README's P95 budget: input filters 20-50ms, RAG retrieval 100-300ms, model inference 500-2000ms, output filters 30-80ms - roughly 650-2400ms total. So the safety layers themselves add on the order of 50-130ms synchronous, small next to inference but not free. The design consequences: keep filters cheap classifiers rather than extra large-model calls where possible; when safety overhead would exceed the latency SLA, move to asynchronous moderation instead of synchronous blocking - but never skip moderation entirely. And per-technique costs vary widely: a fact-check chain adds 500-1000ms while confidence scoring is negligible.

## 6. Technical filters are in place. What organizational frameworks complete safety? (Senior)
**Answer:**
Six from the README. Red-teaming: a dedicated adversarial team probes for jailbreaks, bias, and safety gaps before and after launch. Human-in-the-loop: high-risk actions like financial or medical ones require human approval, and low-confidence outputs escalate. Kill switches: feature flags or circuit breakers that instantly disable LLM features when safety metrics breach thresholds. Canary deployments: roll out to a small segment and compare safety metrics before full release. Incident response playbook: pre-defined detect, triage, mitigate, post-mortem steps with on-call rotation. Governance board: cross-functional legal, ethics, and engineering review for new deployments and policy changes. The operational loop is continuous: red-team, deploy, monitor, incident response, feed back.

## 7. When is full-stack governance NOT required, and what is the warning that comes with that? (Senior)
**Answer:**
Three cases: internal-only prototypes with no real data, where minimal filters may suffice; fully deterministic pipelines with no generative component; and latency-critical paths where synchronous safety would breach the SLA, which calls for async moderation. The README's explicit warning: "not required" means full-stack governance is overkill, never that safety can be ignored - even prototypes keep basic guardrails. And the tuning principle behind it: safety is not binary; design a tiered system, strict for high-risk actions and lighter for low-risk ones, with thresholds calibrated from data and false-positive rates monitored.

## 8. What does the safety-versus-everything-else trade-off table actually tell a designer? (Staff)
**Answer:**
Every row is a dial, not a verdict. More safety costs latency through extra classifier calls, money through compute and human reviewers, user experience through false-positive refusals, and development speed through review gates; less safety buys those back at the cost of missing long-tail harms and letting the model act more freely. The design response is the tiered system: identify the actions ranked by risk, apply strict synchronous filtering and human gates to the top tier, lighter async checks to the bottom, and tune each tier's thresholds with production data. "Tune, don't maximise" - over-aggressive filters degrade the experience measurably, and the false-refusal rate is a first-class metric, not an afterthought.

## 9. Design the safety architecture for a healthcare chatbot handling patient data. (Staff)
**Answer:**
Compose the README's layers against the domain's risk profile. PII first, because health data is the highest-stakes input: NER-plus-regex redaction before the model, tokenized vault, re-hydration, consent gating, 30-day log retention, full audit trail - the compliance requirements (SOC 2, HIPAA, GDPR class) are named use cases for exactly this stack. Hallucination second, because medical misinformation is the top content risk: RAG grounding, citation enforcement, confidence gating to "I don't know," and a fact-check pass on answers - accepting the extra 500-1000ms because the risk justifies it. 

Human-in-the-loop for any high-risk action; low-confidence outputs escalate. Filtering layers on both sides as the baseline. Operations wrap it: canary deployment, safety dashboards, kill switch, incident playbook, governance board sign-off. Tiering still applies: informational queries get lighter treatment than anything touching diagnosis or medication.

## 10. What follow-ups should you expect after presenting a safety architecture? (Staff)
**Answer:**
Expect "what breaks first?" - false positives: over-tuned filters refusing valid queries, which is why false-refusal rate is monitored as a first-class metric and thresholds are tiered. 

"Why not just use one strong classifier?" - no single technique catches everything; evasion of keyword lists, adversarial inputs crafted against a known classifier, and long-tail harms each fall through different layers, so the layers compose. "What do you do when it fails anyway?" - the operational answer: kill switch first, incident playbook second, post-mortem feeding the red-team backlog. "How do you prove it works?" - red-teaming before and after launch, demographic parity audits with published bias reports, and canary comparisons of safety metrics per release. The pattern across all four: safety is an operating discipline measured continuously, not a launch gate passed once.
