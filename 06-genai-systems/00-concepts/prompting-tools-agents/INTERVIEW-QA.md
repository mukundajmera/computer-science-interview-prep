# Interview Q&A: Prompting, Tools & Agents

Questions run junior through staff level. All answers are drawn from this folder's README; wording is original.

## 1. What are the four message roles in a chat prompt? (Junior)
**Answer:**
A prompt is the full input to the model, structured as a sequence of typed messages. System: sets the persona, rules, and output format - "you are a concise SQL expert, respond only with valid SQL." User: the end user's request. Assistant: the model's prior responses, which carry multi-turn context. Tool: the result returned from a tool call, fed back to the model as data. Getting the roles right is the first lever of prompt engineering, before any tools or agents enter the picture.

## 2. What is few-shot prompting and what does it cost? (Junior)
**Answer:**
Few-shot prompting puts example input/output pairs into the prompt so the model learns the expected format without fine-tuning - show two classified examples, and the model classifies the third in the same style. The trade-off is direct: more examples improve accuracy and format compliance, but every example consumes window tokens and adds a maintenance burden as formats evolve. So few-shot is the tool when examples are available and the token budget permits; it is not free steering.

## 3. What is chain-of-thought prompting and when does it help? (Junior)
**Answer:**
Chain-of-thought instructs the model to show its intermediate reasoning before the final answer, and it dramatically improves accuracy on math, logic, and multi-hop questions. The variants: zero-shot CoT just appends an instruction to think step by step; self-consistency samples multiple reasoning paths and takes a majority vote. The cost is higher latency and token usage, because the model writes out its work. Use it where reasoning quality matters, not on every request.

## 4. How does function calling actually work? Who executes the tool? (Senior)
**Answer:**
The model never executes anything. You register tools as JSON schemas alongside the prompt - name, description, typed parameters. The model emits a structured tool_call, your application intercepts it, executes the real call, and sends the result back as a tool message; the model then produces its final answer using that result. The interview insight: the client is the orchestrator. The LLM decides what to call; your code decides whether and how to execute it. That separation is what makes sandboxing, validation, and authorization possible.

## 5. Explain the ReAct pattern and why it is the default agent architecture. (Senior)
**Answer:**
ReAct interleaves reasoning and acting in a loop: the model produces a Thought about what to do, takes an Action via a tool call, receives an Observation with the result, and repeats until it decides it is done and returns a final answer. Production loops add max-iteration guards and timeouts, and tool results accumulate in the conversation as working memory. ReAct is the default because it buys two things alternatives lack: observability - the thought trace shows why the agent did each step - and controllability - you can inspect or halt at any step. Agents equal LLM plus tools plus this loop.

## 6. Plan-then-execute versus interleaved execution: how do you choose? (Senior)
**Answer:**
Plan-then-execute generates the full plan first, then runs each step - predictable and reviewable, but brittle: a failed step breaks the plan and it cannot adapt. Interleaved (ReAct) plans one step, executes, observes, re-plans - adaptive and error-tolerant, but total cost and time are hard to predict. A hybrid writes a high-level plan with interleaved sub-steps, balancing both. The selection rule: deterministic workflows like data pipelines get plan-then-execute; open-ended tasks like research questions get interleaved; production systems usually land on hybrid.

## 7. Why must agent tools be idempotent, and what patterns achieve it? (Senior)
**Answer:**
Agent loops retry failed steps and can re-execute on replays, so a non-idempotent write tool turns a retry into a duplicate - the second call creates order #124 instead of returning order #123. Four patterns from the README: idempotency keys, where the client sends a unique key and the server deduplicates; upsert semantics, insert-or-update instead of create; check-then-act, reading state before mutating; and naturally idempotent operations like reads, deletes by ID, or setting a value. The design rule: every tool exposed to an agent is either idempotent or guarded by confirmation - read-only tools are naturally safe, write tools need explicit keys.

## 8. How do you route tool selection when an agent has many tools? (Staff)
**Answer:**
Tool routing is the same dispatch problem as an API gateway, with four strategies. LLM-native: the model picks from the schema list - simplest, accuracy bounded by the model. Semantic router: embed the query and nearest-neighbor match to tools - fast, less flexible for novel queries. Classifier: a trained model maps intent to tool - accurate, but needs training data. Hybrid: the classifier narrows candidates and the LLM picks among them - best accuracy, most complexity. The staff-level frame: this is a quality-versus-latency-versus-infrastructure decision, and the hybrid exists because pure LLM routing degrades as the tool count grows.

## 9. When should you NOT use agents, and how do you keep a running agent safe? (Staff)
**Answer:**
The avoid list: single-step tasks need only a direct LLM call; interactions that must cost under a few cents cannot afford a loop that multiplies API calls; a strict sub-two-second latency SLA cannot absorb an LLM call per iteration; and if you cannot tolerate unpredictable execution paths, an agent is the wrong tool. For the agents you do run, the guardrails are explicit: max-iteration limits, token budgets, timeouts, sandboxed tool execution, idempotent or confirmation-gated write tools, and human-in-the-loop checkpoints where they are acceptable. Runaway prevention is a design requirement, not an operational afterthought.

## 10. A teammate wants to solve everything with better prompting. When is that right, and when must you reach for tools or agents? (Staff)
**Answer:**
Prompting is correctly the first lever - get system messages, few-shot examples, and chain-of-thought right before adding machinery, and skip even complex prompting when a template or regex suffices or the task is fully deterministic. You reach for tool calling when the model needs live or private data, when actions must actually be performed, or when accuracy requires grounding in external sources - and you avoid it when everything needed is already in context or the tool has dangerous side effects with no rollback. You reach for agents only when the task is genuinely multi-step with branching logic and intermediate results that inform the next action. The escalation order is the answer: prompt, then tools, then agents, and only as each layer's limitation is demonstrated.
