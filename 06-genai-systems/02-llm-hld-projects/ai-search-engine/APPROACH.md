# APPROACH for AI Search Engine (Perplexity-style)

This document provides substantive, problem-specific design guidance for building a multi-tenant AI search engine.

### Deep Dive: Query Decomposition

Stance: decompose only when it pays. A dedicated decomposition model adds latency before anything else runs, so simple lookups bypass it, and compound questions are split with a hard cap (the code enforces five sub-queries) to bound downstream retrieval and generation work. Temporal phrases resolve against the request timestamp, never the model's training data. The accepted trade-off is recall for speed: fewer sub-queries miss angles, more sub-queries inflate TTFT and token spend.

### Deep Dive: Web Retrieval

Stance: treat sparse and dense retrieval as complementary recall paths, not competitors. BM25 carries exact-string intent (error codes, proper nouns); the vector index carries semantic similarity. Both run concurrently in a scatter-gather pattern so the slow path, not the sum, sets latency. The accepted trade-off is operational: two index families to build, tune and keep fresh, in exchange for recall neither achieves alone.

### Deep Dive: Reranking

Stance: spend cross-encoder accuracy only where it matters. Pairwise scoring is too expensive for the whole corpus and too valuable to skip, so it runs on the small candidate pool retrieval already narrowed, cutting Top-20 to Top-5. The accepted trade-off is a fixed 80-150 ms on the critical path: that budget is what buys the generator a clean, deduplicated context instead of raw keyword matches.

### Deep Dive: Grounded Generation with Citations

Stance: the generator is a rewriter of retrieved evidence, not a source of facts. It receives only the packed, verified passages and must attach a citation to each claim; when the passages do not support an answer, the correct output is to say so. The accepted trade-off is coverage: some answerable-sounding questions get an abstention, which is the intended cost of keeping every claim auditable.

### Deep Dive: Streaming

Stance: optimize for time to first token, because that is what the user feels. Tokens flow to the client as they are generated rather than after full completion. The accepted trade-off is irreversibility: a streamed token cannot be recalled, so all grounding checks move earlier, into context packing and verification before the first token is produced.

### Deep Dive: Caching

Stance: cache at several levels (full answers, decompositions, retrieval results) with tenant-scoped keys, since the platform's accounting and quotas are per tenant. The accepted trade-off is staleness: every hit is an answer computed for an earlier index state, so freshness-sensitive query classes need bypass rules rather than longer TTLs.

### Deep Dive: Freshness and Cost

Stance: give news and feeds a separate, continuously updated path instead of accelerating the whole indexing pipeline, and meter every model call per tenant as a first-class event. The accepted trade-off is standing cost: the fresh path runs whether or not time-sensitive queries arrive, and metering adds write work to every request.

### Deep Dive: Evaluation

Stance: evaluate groundedness, not plausibility. Offline, answers are checked claim-by-claim against the passages they cite; online, latency and per-tenant resource use are tracked continuously. The accepted trade-off is that claim-level truth is expensive to label, so offline evaluation samples rather than covers, and online metrics carry the day-to-day signal.
