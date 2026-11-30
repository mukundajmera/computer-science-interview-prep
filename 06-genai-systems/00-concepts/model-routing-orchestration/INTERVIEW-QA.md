# Interview Q&A: Model Routing & Orchestration

Questions run junior through staff level. All answers are drawn from this folder's README; wording is original.

## 1. What is model routing, and how does it differ from orchestration? (Junior)
**Answer:**
Model routing is dynamically selecting which LLM handles a given request based on query complexity, cost budget, latency requirements, and quality needs. Orchestration is the broader pattern of coordinating multiple models, tools, and processing steps into a coherent pipeline. The distinction to state plainly: routing picks the model; orchestration defines the flow - sequential, parallel, agentic. Both exist because no single model is optimal for every request.

## 2. Why does routing matter economically? (Junior)
**Answer:**
Production systems handle thousands of diverse requests, and the capable-model-everywhere default wastes money. A trivial question can be answered instantly by a small model for a tiny fraction of the cost, while a hard task like summarizing a long legal contract genuinely needs a frontier-class model with a large context. Frontier-class models cost roughly 10-30x more than smaller ones, so sending everything to the top tier burns tens of thousands of dollars a month on queries that did not need it. A well-designed router matches each request to the right tier and can cut costs 40-70% with minimal quality loss, while simple queries also come back faster.

## 3. Name the five routing strategies and one trade-off of each. (Junior)
**Answer:**
Complexity-based: classify the query as simple, medium, or hard and route to the matching tier - intuitive, but classifier accuracy is critical. Intent-based: detect the task type and route to a specialist model - leverages domain-specific models, but needs robust intent detection. Cascading: start with the cheapest model and escalate on low confidence - optimal average cost, but escalated queries pay higher latency. Ensemble: run multiple models in parallel and merge or pick the best - highest quality, highest cost, multiplied by the number of models. Budget-aware: allocate per-user or per-tenant spend budgets and downgrade when depleted - predictable spend, but heavy users may see degraded experience.

## 4. Walk through the cascading router. How does it decide to escalate? (Senior)
**Answer:**
The query goes first to a cheap, fast model. A confidence check then gates the result: at or above the threshold, return the cheap model's answer; below it, escalate to the expensive model and return its answer instead. The confidence signals from the README: log-probability of the generated tokens, where low logprobs signal uncertainty; self-consistency, running the query several times and escalating when the answers diverge; a length heuristic, where a very short answer to a complex question suggests failure; and output validation, checking formatting, factual anchors, or tool-call success. Cascading is the interview-favorite strategy: optimal cost on average, with a quality floor maintained by the escalation path.

## 5. Compare the main orchestration patterns. (Senior)
**Answer:**
Sequential: model A feeds model B feeds model C - pipelines like summarize then translate then format. Parallel fan-out/fan-in: one query goes to several models at once and a merger combines the outputs - ensembles and multi-perspective answers. Chain-of-thought: decompose the problem, solve the sub-problems, merge - complex reasoning and math. Tool-augmented: the LLM calls tools and reflects on the results - agents and function calling. Recursive or iterative: a plan-act-observe loop that repeats - agentic workflows and research tasks. Choosing among them is about the shape of the work: fixed stages favor sequential, independent perspectives favor parallel, open-ended tasks favor the iterative loop.

## 6. What three components does a production router need? (Senior)
**Answer:**
A classifier, which categorizes query complexity or intent - anything from logistic regression on embeddings to a fine-tuned small classifier or an LLM-as-classifier. A policy engine, which maps the classification to a model selection - rule-based config, weighted scoring, or a learned policy. A fallback handler, which deals with model failures, timeouts, and rate limits - retry with backoff, cascade to the next tier, or return a cached response. And the practical evolution: production routers often start rule-based - if the query is short, send it to the small model - and graduate to learned classifiers as real traffic data accumulates.

## 7. When should you NOT build model routing? (Senior)
**Answer:**
Four cases from the README. Traffic is low - under about a thousand requests a day, a single model is simpler. All queries have similar complexity, so tiering buys nothing. You are still validating product-market fit, so cost optimization is premature. And the routing overhead would dominate total latency. The contrapositive is the use case: routing pays when monthly model spend is significant and query complexity varies widely, when latency requirements differ by use case, when tenants have different quality and cost SLAs, when fallback resilience matters, or when regulations require specific models for certain data types.

## 8. What breaks in routing systems, and how do you catch it? (Staff)
**Answer:**
The headline failure is misrouting: a hard query sent to a weak model, which reads to the user as degraded quality. The README's trade-off table names the structural costs: the router itself adds latency and complexity; cascading adds round-trips on escalation; more models mean more points of failure to monitor; and dashboard complexity grows with model count. The catching mechanism is the fifth key takeaway: monitor routing accuracy with per-tier quality metrics to catch misrouting drift over time - the classifier was trained on yesterday's traffic, and query distributions move. Reliability work is the fallback chain: retry with backoff, cascade tiers, cached responses, so a provider outage degrades gracefully instead of taking the product down.

## 9. Design the routing layer for a multi-tenant assistant with strict per-tenant SLAs. (Staff)
**Answer:**
Compose the README's pieces by requirement. Tenant SLAs differ in quality and budget, so start with budget-aware routing: per-tenant spend allocation with downgrade-on-depletion, layered over complexity-based classification so expensive tiers are only spent where the query earns them. The policy engine maps (tenant SLA, complexity class) to a tier from config, keeping the rules auditable - regulated tenants pinned to approved models is a config row, not code.

Use cascading within each tier where latency allows, since it is cost-optimal on average. The fallback handler is non-negotiable: retries with backoff and cross-tier fallback, because a provider outage must not breach the SLA. Finally, observability: per-tenant, per-tier quality and misrouting metrics, because drift shows up in a tenant's quality numbers before anyone complains. The orchestration layer above the router stays sequential for the fixed stages and escalates to iterative agent flows only for the tasks that need them.

## 10. What follow-ups should you expect after proposing routing, and how do you handle them? (Staff)
**Answer:**
Expect "how do you build the classifier without labeled data?" - start rule-based on simple heuristics like query length, collect traffic, then graduate to a learned classifier; classify, don't guess. "Doesn't the router just move the latency problem?" - simple queries get faster on small models; only escalated queries pay extra round-trips, and the cascade is tuned so escalation is the minority path.

"Why not just ensemble everything for max quality?" - the ensemble multiplies spend by the number of models; quality has to be bought per query, and most queries do not need it. "How does this relate to orchestration?" - routing is the dispatch decision; orchestration is the pipeline shape; a real system needs both and they are designed independently. The fluency signal is that each answer names its trade-off unprompted.
