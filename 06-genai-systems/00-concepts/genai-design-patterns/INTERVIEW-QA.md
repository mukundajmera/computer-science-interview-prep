# Interview Q&A: GenAI Design Patterns

Questions run junior through staff level. All answers are drawn from this folder's README; wording is original.

## 1. What is a GenAI design pattern, and why do we have a catalog of them? (Junior)
**Answer:**
A GenAI design pattern is a recurring architectural solution to a common problem in LLM-powered systems, the same way distributed systems have patterns like circuit breaker and CQRS. The catalog exists because teams otherwise reinvent solved problems: "how do I make the LLM use our company data" is the RAG pattern, "how do I prevent harmful outputs" is the guardrail sandwich, "how do I cut costs without losing quality" is the router. A shared catalog gives engineers proven starting points and gives interviews a shared vocabulary - saying "I'd put a guardrail sandwich around RAG" communicates an architecture in one sentence.

## 2. Explain the RAG pattern and when you would use it. (Junior)
**Answer:**
RAG (retrieval-augmented generation) solves the problem that an LLM only knows its training data. At query time you retrieve relevant documents and inject them into the prompt context, so the model answers from your private or recent knowledge. The pipeline is query → retriever (vector search) → context assembly → LLM → response with sources. Its key components are the embedding model, vector database, chunking pipeline, reranker, and prompt template. Use it for enterprise search, customer support, and documentation Q&A - any task that needs factual grounding. The cost is retrieval latency and index maintenance.

## 3. What is the guardrail sandwich, and why is it considered non-negotiable? (Junior)
**Answer:**
The guardrail sandwich wraps the LLM in safety checks on both sides: a pre-filter screens user input (toxicity, PII, jailbreak patterns, topic gating, rate limiting) before it reaches the model, and a post-filter screens the output (toxicity, factual grounding against retrieved context, PII redaction, format and policy compliance) before it reaches the user. Blocked input gets a rejection message; blocked output gets a fallback response. It is non-negotiable because every customer-facing LLM system faces hostile or careless input and can produce harmful output; the README's guidance is that every production system needs at least basic guardrails.

## 4. How does the agent loop pattern work, and what does it cost you? (Senior)
**Answer:**
The agent loop handles tasks too complex for one LLM call: the model plans the next action, executes it through a tool call, observes the result, and decides whether to continue or terminate, repeating until it returns an answer. That makes multi-step, adaptive, tool-using tasks possible, but the costs are real: latency and cost become unpredictable because the number of iterations varies per request, and debugging is harder because behavior emerges from a loop rather than a fixed pipeline. This is the pattern to reach for only when the task is genuinely multi-step or open-ended.

## 5. Compare the chain-of-thought variants and their token costs. (Senior)
**Answer:**
Chain-of-thought improves complex reasoning by making the model show its work before answering. The variants trade quality against output-token cost: zero-shot CoT just adds "let's think step by step" (low cost); few-shot CoT supplies worked examples (medium); self-consistency runs the reasoning N times and majority-votes (N times the cost); tree-of-thought explores branching reasoning paths (high cost). The discipline is selectivity: CoT inflates output tokens, and output tokens are what you pay for, so apply it only where reasoning quality actually matters - math, logic, code debugging - not to every request.

## 6. When do you use the router pattern, and what is its main risk? (Senior)
**Answer:**
The router classifies an incoming query and sends it to a specialist: a cheap small model for simple queries, a strong model or an agent loop for hard ones, a RAG pipeline for knowledge questions. It is the cost-optimization pattern for high-traffic systems with diverse query types, because most queries do not deserve the most expensive path. Its risks are the classifier itself: router complexity becomes a system of its own, and misrouting sends a hard query to a weak handler, which reads to the user as poor quality. In a composed system the router typically sits after the pre-filter and fans out to RAG or the agent loop.

## 7. How do human-in-the-loop and the feedback loop differ, and how do they combine? (Senior)
**Answer:**
Human-in-the-loop is a quality gate in the request path: the AI drafts, a human reviews before anything consequential happens. It buys high-stakes assurance at the cost of human throughput, so it cannot be real-time and is usually gated by confidence - only low-confidence outputs escalate. The feedback loop is outside the request path: collect production signals, fine-tune or improve, redeploy. It is what turns a demo into a continuously improving production system, at the cost of a data pipeline and labeling effort. Combined, the human reviewer's corrections become the feedback loop's highest-quality training signal.

## 8. Sketch how you would compose the catalog into an enterprise assistant. (Staff)
**Answer:**
A request flows through the patterns in layers. First the guardrail sandwich's pre-filter screens the input. Then the router classifies and routes: knowledge questions to RAG, multi-step tasks to the agent loop. On the way out, the post-filter checks grounding and policy. Behind a confidence gate, human-in-the-loop catches the uncertain cases. Logging and feedback collection wrap everything so the system improves. The staff-level point is not the diagram but the composition logic: 3-5 patterns compose in production, each adds specific infrastructure, and the combination RAG + guardrails covers most enterprise use cases. You also know what you are paying: retrieval latency for RAG, unpredictable cost for the agent loop, filter latency and false-positive risk for guardrails, misrouting risk for the router.

## 9. A teammate proposes adding every pattern to every endpoint "for robustness". How do you push back? (Staff)
**Answer:**
Each pattern is a cost center, not free robustness. Guardrail filters add latency per filter and false positives that block valid queries; chain-of-thought multiplies output-token spend; the agent loop makes latency and cost unbounded; human-in-the-loop caps throughput at human speed. The right method is the selection guide from the README: start from the requirement. Factual answers from private data → RAG. Multi-step tasks → agent loop. Safety-critical → guardrail sandwich. Diverse high-traffic mix → router. Then estimate the infrastructure each chosen pattern adds. Pattern selection is an engineering trade-off decision, and "everything everywhere" fails the cost side of it.

## 10. What follow-ups should you expect after naming these patterns, and how do you handle them? (Staff)
**Answer:**
Expect "what breaks first at scale?" - retrieval quality and index maintenance for RAG, unpredictable tail latency for agent loops, filter false positives for guardrails. "How do you know the guardrails work?" - you measure them like any other component, with adversarial testing, rather than assuming. "Which pattern would you cut first?" - the one whose requirement is absent; patterns exist to serve requirements, not to decorate diagrams. And "how do these interact with cost?" - each pattern moves a different cost lever (retrieval latency, token spend, human time), so the trade-off table is the answer: every pattern's benefit has a named cost, and naming both is what separates fluency from memorization.
