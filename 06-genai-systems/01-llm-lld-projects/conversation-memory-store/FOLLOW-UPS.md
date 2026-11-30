# Conversation Memory Store - Follow-Up Questions

## Follow-up questions
1. How would you persist conversation history across distributed worker nodes?
2. How would you handle vector search over conversation memory to retrieve relevant past turns?
3. How do you implement hierarchical summarization for multi-session long-term memory?
4. How would you support multi-modal messages (e.g. image inputs and audio transcripts)?
5. How would you enforce privacy and GDPR compliance (e.g. forget-me / turn deletion)?

## Variants and extensions
- Entity Memory: extracting key facts and entities about the user.
- Vector-augmented Memory: embedding turns and performing hybrid semantic search.
- Ephemeral vs Persistent storage tiers.

## Interviewer probes to prepare
- "Why use the Strategy pattern for memory management?"
- "How do you guarantee that system instructions are never dropped during truncation?"
- "What are the trade-offs between sliding window and summary memory?"

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Design details](./DESIGN.md)

## Expected direction per question

1. **Distributed persistence**: memory state moves from in-process structures to a shared store keyed by conversation ID, with the worker layer stateless; the design point is write ordering, since concurrent turns from the same conversation must not interleave destructively (per-conversation serialization or versioned appends).
2. **Vector search over memory**: embed each turn at write time, retrieve top-k relevant past turns at read time, and combine with recency; the trap is retrieving semantically similar but stale facts, so retrieval needs recency weighting or explicit supersede handling.
3. **Hierarchical summarization**: summarize old turns into rolling summaries, and summarize summaries across sessions; each level must record what it compressed so a deletion request can find and rebuild affected summaries.
4. **Multi-modal messages**: store modality-typed payloads (image references, audio transcripts) with text surrogates for retrieval; token accounting must count surrogates, not raw media.
5. **Privacy / forget-me**: deletion must reach every derived artifact: raw turns, embeddings, and any summary that absorbed the deleted content. The clean answer is summary invalidation and rebuild from remaining turns; the honest answer names that cost.

## Level expectations

- **Mid-level**: sliding window vs summary trade-offs, system-instruction pinning during truncation.
- **Senior**: hybrid recency-plus-semantic retrieval and per-conversation write ordering.
- **Staff**: deletion-correct memory hierarchies and privacy as a data-lineage problem.

## Interviewer probes to prepare

- *Probe*: "A user deletes turn 40 of 100. Your summary of turns 1-50 used it. What happens?"
  - *Response*: That summary is invalidated and rebuilt from turns 1-50 minus 40; storing per-summary source ranges makes this mechanical rather than a full recompute.
- *Probe*: "Retrieval returns a fact the user later corrected. What did your memory do wrong?"
  - *Response*: It treated turns as independent facts; corrections need supersede semantics so the newer statement wins over the semantically similar older one.

## Questions to ask back

- "Is memory per-user, per-conversation, or both?"
- "What is the deletion latency requirement for compliance?"
- "Are summaries model-generated (cost, drift) or extractive?"

## Extension interactions

- Vector retrieval and hierarchical summarization compose: summaries can be embedded too, so retrieval spans raw turns and compressed history in one index.
- Entity memory (the named variant) gives deletion a second path: forgetting a fact can mean removing one entity record instead of rebuilding summaries.
- Ephemeral vs persistent tiers interact with compliance: session-scoped memory avoids the long-term deletion problem entirely for sensitive conversations.
