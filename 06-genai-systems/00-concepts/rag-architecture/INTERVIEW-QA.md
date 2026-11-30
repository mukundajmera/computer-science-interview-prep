# Interview Q&A: RAG Architecture

Questions run junior through staff level. All answers are drawn from this folder's README; wording is original.

## 1. What is the retriever/generator split? (Junior)
**Answer:**
RAG splits answering into two components. The retriever encodes the query, searches the index - vector search, BM25 keyword search, or a hybrid - and returns the top-k relevant chunks. The generator takes a prompt built from the query plus those chunks and produces the answer with citations. An orchestrator coordinates retrieval, ranking, and prompt assembly. The split matters because each side fails independently: the best generator cannot fix bad retrieval, which is why retriever quality dominates the design effort.

## 2. Walk through the offline indexing pipeline. (Junior)
**Answer:**
Five stages before any query is served: ingest the sources (documents, APIs, databases, wikis), parse and clean (extract text, strip markup, normalize), chunk the documents into overlapping segments, embed each chunk with the chosen embedding model, and store vectors plus metadata in the vector index. The design decisions that matter: freshness - re-index on a schedule or via event-driven updates for critical docs; scale - shard the index by tenant or domain; and economics - cache embeddings to avoid redundant embedding calls. This pipeline is the backbone of RAG quality, so it gets designed early.

## 3. How do you choose a chunking strategy? (Junior)
**Answer:**
Chunk size and overlap directly control retrieval precision: too large gives noisy context, too small loses coherence. The strategies: fixed-size splits every N tokens with overlap, the simple general baseline; sentence-based breaks, good for FAQs and short-form; paragraph or section splits that respect heading structure, good for technical docs; recursive splitting with multiple delimiters for heterogeneous corpora; and semantic chunking that clusters sentences by embedding similarity for dense mixed-topic documents. The interview rule of thumb: start at 256-512 tokens with 10-20% overlap, then tune against retrieval recall metrics. And never ignore chunk quality - garbage in, garbage out.

## 4. Compare the main vector index types. (Senior)
**Answer:**
A vector database stores high-dimensional embeddings and serves approximate nearest-neighbor search. Flat or brute force: perfect recall, slow, O(n) memory - the baseline for small corpora under roughly 100K vectors. IVF, inverted file: high recall, fast, O(n) memory - a good default. HNSW: graph-based, very high recall, very fast, but O(n*M) memory - the most popular. PQ, product quantization: moderate recall, fast, about a quarter of the memory - the low-memory option. The selection is a recall-speed-memory triangle, and naming all three axes is what makes the answer land.

## 5. Why two-stage retrieval, and what does each stage optimize? (Senior)
**Answer:**
Initial retrieval uses a bi-encoder, which embeds query and documents independently - fast, around tens of milliseconds, recall-oriented: it narrows the corpus to a top-100 without missing relevant docs. The second-stage reranker is a cross-encoder that scores each query-document pair jointly - far more accurate but roughly 100 milliseconds, precision-oriented: it reorders to a clean top-5 for the generator. Use the two-stage pattern when quality requirements justify the added latency; for small corpora or tight latency budgets, a single hybrid retrieval stage is the better first version, and for high-stakes answers reranking is usually worth the extra hop.

## 6. What is query routing in RAG, and what are the routing rules? (Senior)
**Answer:**
Not every question needs the same retrieval path, so a query router classifies intent and dispatches: factual lookups go to keyword search, conceptual or semantic questions go to vector similarity, structured-data questions go to a SQL agent or API call, and multi-hop reasoning goes to an iterative retrieval chain. After retrieval, context fusion assembles the chunks: concatenation in rank order is simplest; map-reduce summarizes chunks independently then merges; reciprocal rank fusion combines scores from multiple retrievers; and lost-in-the-middle mitigation places the highest-relevance chunks at the start and end of the context, because models attend less to the middle.

## 7. When should you NOT use RAG? (Senior)
**Answer:**
Five cases from the README: the task is purely generative, like creative writing or brainstorming; all required knowledge already fits in the model's training data; the latency budget is under about 200 milliseconds, since retrieval adds overhead; the corpus has fewer than about 50 documents, where prompt-stuffing is simpler; and the answers need multi-step reasoning over structured data, which calls for agents or SQL instead. The anti-patterns reinforce it: stuffing hundreds of retrieved chunks into context, skipping reranking and feeding noise to the model, and reaching for RAG when a fine-tuned model would give better style and tone.

## 8. What are RAG's failure modes and their controls? (Staff)
**Answer:**
Six from the README's table. Hallucination - unsupported claims in the answer; control with citation-required generation and refusal when evidence is missing. Stale context - the correct old answer after a policy change; control with freshness metadata, reindex SLAs, and stale-source alerts. Prompt injection - a retrieved document tells the model to ignore its instructions; control with context delimiting, instruction hierarchy, and adversarial eval sets. Leakage - a user sees another tenant's source; control with ACL filters applied before retrieval and again before prompt assembly. Eval drift - offline pass rates stop predicting user quality; control with a versioned regression set and periodic human review. Cost spike - large top-k and context usage during traffic bursts; control with token budgets, caching, adaptive top-k, and rate limits.

## 9. Why does RAG expand the security attack surface, and what is the enforcement sequence? (Staff)
**Answer:**
Retrieved text is untrusted input sitting inside your prompt - a poisoned document can carry instructions, and the model cannot inherently tell retrieved content from its real instructions. The concrete enforcement sequence from the README: quote retrieved text as data, never as executable instruction; allow tools only through policy-gated allowlists; check post-generation citation support before returning the answer; and log blocked prompt-injection and missing-evidence cases for review.

Around that core: enforce document-level ACLs before retrieval and again before answer assembly, delimit retrieved context from system instructions and tell the model not to follow instructions inside it, require citations and refuse when evidence is missing, add content filters and human review for high-stakes outputs, and red-team with malicious documents, hidden instructions, stale pages, and poisoned metadata.

## 10. Give the 60-90 second interview answer for designing RAG. (Staff)
**Answer:**
Two pipelines. Offline: documents are ingested, cleaned, chunked, embedded, and indexed with metadata and ACLs. Online: the query is routed to keyword, vector, or hybrid retrieval, reranked, filtered by permissions, assembled into a bounded prompt, and answered with citations. Evaluation covers retrieval recall, grounded answer rate, citation accuracy, latency, and per-request cost, built on a regression set with representative questions, injection attempts, stale-document cases, permission-boundary checks, and answer-not-in-corpus examples. The main failure modes are bad chunking, stale indexes, prompt injection in retrieved text, cross-tenant leakage, and hallucination when evidence is missing. Production adds ACL enforcement, red-teaming, regression evals, source freshness tracking, and a refusal path.
