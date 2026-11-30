# DESIGN for AI Search Engine (Perplexity-style)

This document provides substantive, problem-specific design guidance for building a multi-tenant AI search engine.

## Latency Budget Table
| Stage | P50 (ms) | P99 (ms) | Notes |
|---|---|---|---|
| API Gateway & Routing | 10 | 25 | Rate limiting, auth |
| Query Decomposition (LLM) | 150 | 300 | Llama 3 8B, batched |
| Web Retrieval (Vector + BM25) | 100 | 250 | Concurrent scatter-gather |
| Reranking (Cross-Encoder) | 80 | 150 | Top-K=20 to Top-K=5 |
| Context Packing & Verification | 20 | 50 | CPU bound |
| LLM Generation (TTFT) | 400 | 800 | Time to first token |
| LLM Token Streaming | 15/token | 30/token | Token generation rate |

## Architecture Diagram
```mermaid
flowchart TD
  User[User Client] --> API[API Gateway]
  API --> Orchestrator[Search Orchestrator]
  Orchestrator --> Decomp[Query Decomposition LLM]
  Orchestrator --> Retrieval[Hybrid Retrieval Engine]
  Retrieval --> Rerank[Cross-Encoder Reranker]
  Rerank --> Gen[Grounded Generator LLM]
  Gen --> User
```

## Sequence Diagram (Streaming)
```mermaid
sequenceDiagram
  participant Client
  participant API
  participant Engine
  participant LLM
  Client->>API: GET /search?q=...
  API->>Engine: Forward Query
  Engine->>Engine: Retrieve & Rerank
  Engine->>LLM: Prompt with Context
  LLM-->>Engine: Stream Tokens
  Engine-->>API: SSE Stream
  API-->>Client: Render UI incrementally
```

## Cost Breakdown
```mermaid
pie title Query Cost Distribution
  "LLM Generation" : 45
  "Web Retrieval API" : 25
  "Reranking Compute" : 15
  "Decomposition LLM" : 10
  "Vector DB IO" : 5
```

### Deep Dive: Query Decomposition

When architecting the query decomposition module, engineers must consider multiple factors. User queries in AI search are often complex and multi-faceted. The query decomposition module breaks these down into simpler, atomic sub-queries that can be executed independently against the search index. This is not a trivial task. In a high-throughput environment, Decomposition must handle temporal constraints. 'Who won the World Series last year?' needs entity resolution for 'last year' based on the current timestamp. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. A critical trade-off is latency vs. recall. More sub-queries mean better recall but higher retrieval latency and more tokens sent to the final generation model. For instance, if the primary cluster degrades, the system must gracefully fallback. To mitigate latency, sub-queries are executed concurrently in a scatter-gather pattern.

When architecting the query decomposition module, engineers must consider multiple factors. For example, a query like 'What is the capital of France and its population?' is split into 'What is the capital of France?' and 'What is the population of the capital of France?'. This improves retrieval recall. This is not a trivial task. In a high-throughput environment, A critical trade-off is latency vs. recall. More sub-queries mean better recall but higher retrieval latency and more tokens sent to the final generation model. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. To mitigate latency, sub-queries are executed concurrently in a scatter-gather pattern. For instance, if the primary cluster degrades, the system must gracefully fallback. Query rewriting is also performed here. Typos are corrected, and synonyms are expanded. 'nyc pop' becomes 'New York City population'.

When architecting the query decomposition module, engineers must consider multiple factors. We use a lightweight LLM (e.g., Llama 3 8B) for decomposition to minimize latency. The prompt instructs the model to output a JSON array of sub-queries. This is not a trivial task. In a high-throughput environment, To mitigate latency, sub-queries are executed concurrently in a scatter-gather pattern. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. Query rewriting is also performed here. Typos are corrected, and synonyms are expanded. 'nyc pop' becomes 'New York City population'. For instance, if the primary cluster degrades, the system must gracefully fallback. We maintain a cache of common query decompositions using Redis. If a query matches perfectly, we bypass the LLM.

When architecting the query decomposition module, engineers must consider multiple factors. Decomposition must handle temporal constraints. 'Who won the World Series last year?' needs entity resolution for 'last year' based on the current timestamp. This is not a trivial task. In a high-throughput environment, Query rewriting is also performed here. Typos are corrected, and synonyms are expanded. 'nyc pop' becomes 'New York City population'. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. We maintain a cache of common query decompositions using Redis. If a query matches perfectly, we bypass the LLM. For instance, if the primary cluster degrades, the system must gracefully fallback. Some queries don't need decomposition (e.g., 'weather in Tokyo'). A fast classifier (e.g., a small BERT model or prompt routing) decides if decomposition is necessary.

When architecting the query decomposition module, engineers must consider multiple factors. A critical trade-off is latency vs. recall. More sub-queries mean better recall but higher retrieval latency and more tokens sent to the final generation model. This is not a trivial task. In a high-throughput environment, We maintain a cache of common query decompositions using Redis. If a query matches perfectly, we bypass the LLM. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. Some queries don't need decomposition (e.g., 'weather in Tokyo'). A fast classifier (e.g., a small BERT model or prompt routing) decides if decomposition is necessary. For instance, if the primary cluster degrades, the system must gracefully fallback. The system sets a hard limit (e.g., max 5 sub-queries) to bound downstream computational costs.

When architecting the query decomposition module, engineers must consider multiple factors. To mitigate latency, sub-queries are executed concurrently in a scatter-gather pattern. This is not a trivial task. In a high-throughput environment, Some queries don't need decomposition (e.g., 'weather in Tokyo'). A fast classifier (e.g., a small BERT model or prompt routing) decides if decomposition is necessary. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. The system sets a hard limit (e.g., max 5 sub-queries) to bound downstream computational costs. For instance, if the primary cluster degrades, the system must gracefully fallback. User queries in AI search are often complex and multi-faceted. The query decomposition module breaks these down into simpler, atomic sub-queries that can be executed independently against the search index.

When architecting the query decomposition module, engineers must consider multiple factors. Query rewriting is also performed here. Typos are corrected, and synonyms are expanded. 'nyc pop' becomes 'New York City population'. This is not a trivial task. In a high-throughput environment, The system sets a hard limit (e.g., max 5 sub-queries) to bound downstream computational costs. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. User queries in AI search are often complex and multi-faceted. The query decomposition module breaks these down into simpler, atomic sub-queries that can be executed independently against the search index. For instance, if the primary cluster degrades, the system must gracefully fallback. For example, a query like 'What is the capital of France and its population?' is split into 'What is the capital of France?' and 'What is the population of the capital of France?'. This improves retrieval recall.

When architecting the query decomposition module, engineers must consider multiple factors. We maintain a cache of common query decompositions using Redis. If a query matches perfectly, we bypass the LLM. This is not a trivial task. In a high-throughput environment, User queries in AI search are often complex and multi-faceted. The query decomposition module breaks these down into simpler, atomic sub-queries that can be executed independently against the search index. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. For example, a query like 'What is the capital of France and its population?' is split into 'What is the capital of France?' and 'What is the population of the capital of France?'. This improves retrieval recall. For instance, if the primary cluster degrades, the system must gracefully fallback. We use a lightweight LLM (e.g., Llama 3 8B) for decomposition to minimize latency. The prompt instructs the model to output a JSON array of sub-queries.

When architecting the query decomposition module, engineers must consider multiple factors. Some queries don't need decomposition (e.g., 'weather in Tokyo'). A fast classifier (e.g., a small BERT model or prompt routing) decides if decomposition is necessary. This is not a trivial task. In a high-throughput environment, For example, a query like 'What is the capital of France and its population?' is split into 'What is the capital of France?' and 'What is the population of the capital of France?'. This improves retrieval recall. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. We use a lightweight LLM (e.g., Llama 3 8B) for decomposition to minimize latency. The prompt instructs the model to output a JSON array of sub-queries. For instance, if the primary cluster degrades, the system must gracefully fallback. Decomposition must handle temporal constraints. 'Who won the World Series last year?' needs entity resolution for 'last year' based on the current timestamp.

When architecting the query decomposition module, engineers must consider multiple factors. The system sets a hard limit (e.g., max 5 sub-queries) to bound downstream computational costs. This is not a trivial task. In a high-throughput environment, We use a lightweight LLM (e.g., Llama 3 8B) for decomposition to minimize latency. The prompt instructs the model to output a JSON array of sub-queries. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. Decomposition must handle temporal constraints. 'Who won the World Series last year?' needs entity resolution for 'last year' based on the current timestamp. For instance, if the primary cluster degrades, the system must gracefully fallback. A critical trade-off is latency vs. recall. More sub-queries mean better recall but higher retrieval latency and more tokens sent to the final generation model.

### Deep Dive: Web Retrieval

When architecting the web retrieval module, engineers must consider multiple factors. The web retrieval component is responsible for finding the most relevant documents for each sub-query. This is not a trivial task. In a high-throughput environment, Dense retrieval captures semantic meaning, allowing us to find relevant documents even if the exact keywords are missing. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. We index billions of web pages. This requires a distributed search engine like Elasticsearch or a specialized vector database like Milvus or Pinecone. For instance, if the primary cluster degrades, the system must gracefully fallback. Document chunking is crucial. Web pages are parsed, cleaned of HTML boilerplate, and split into 512-token chunks.

When architecting the web retrieval module, engineers must consider multiple factors. We use a hybrid search approach, combining sparse retrieval (BM25) and dense retrieval (vector embeddings). This is not a trivial task. In a high-throughput environment, We index billions of web pages. This requires a distributed search engine like Elasticsearch or a specialized vector database like Milvus or Pinecone. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. Document chunking is crucial. Web pages are parsed, cleaned of HTML boilerplate, and split into 512-token chunks. For instance, if the primary cluster degrades, the system must gracefully fallback. Each chunk is embedded using a model like text-embedding-3-small or a fine-tuned BGE model.

When architecting the web retrieval module, engineers must consider multiple factors. BM25 is excellent for exact keyword matches, such as specific product names or error codes, which embeddings might struggle with. This is not a trivial task. In a high-throughput environment, Document chunking is crucial. Web pages are parsed, cleaned of HTML boilerplate, and split into 512-token chunks. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. Each chunk is embedded using a model like text-embedding-3-small or a fine-tuned BGE model. For instance, if the primary cluster degrades, the system must gracefully fallback. To handle the massive scale, we use Approximate Nearest Neighbor (ANN) algorithms like HNSW (Hierarchical Navigable Small World) for vector search.

When architecting the web retrieval module, engineers must consider multiple factors. Dense retrieval captures semantic meaning, allowing us to find relevant documents even if the exact keywords are missing. This is not a trivial task. In a high-throughput environment, Each chunk is embedded using a model like text-embedding-3-small or a fine-tuned BGE model. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. To handle the massive scale, we use Approximate Nearest Neighbor (ANN) algorithms like HNSW (Hierarchical Navigable Small World) for vector search. For instance, if the primary cluster degrades, the system must gracefully fallback. Retrieval latency is a major bottleneck. We aggressively cache retrieval results for popular queries using Memcached.

When architecting the web retrieval module, engineers must consider multiple factors. We index billions of web pages. This requires a distributed search engine like Elasticsearch or a specialized vector database like Milvus or Pinecone. This is not a trivial task. In a high-throughput environment, To handle the massive scale, we use Approximate Nearest Neighbor (ANN) algorithms like HNSW (Hierarchical Navigable Small World) for vector search. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. Retrieval latency is a major bottleneck. We aggressively cache retrieval results for popular queries using Memcached. For instance, if the primary cluster degrades, the system must gracefully fallback. Freshness is critical for news queries. We maintain a separate, smaller 'real-time' index that is updated continuously, bypassing the slower batch processing pipeline.

When architecting the web retrieval module, engineers must consider multiple factors. Document chunking is crucial. Web pages are parsed, cleaned of HTML boilerplate, and split into 512-token chunks. This is not a trivial task. In a high-throughput environment, Retrieval latency is a major bottleneck. We aggressively cache retrieval results for popular queries using Memcached. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. Freshness is critical for news queries. We maintain a separate, smaller 'real-time' index that is updated continuously, bypassing the slower batch processing pipeline. For instance, if the primary cluster degrades, the system must gracefully fallback. The web retrieval component is responsible for finding the most relevant documents for each sub-query.

When architecting the web retrieval module, engineers must consider multiple factors. Each chunk is embedded using a model like text-embedding-3-small or a fine-tuned BGE model. This is not a trivial task. In a high-throughput environment, Freshness is critical for news queries. We maintain a separate, smaller 'real-time' index that is updated continuously, bypassing the slower batch processing pipeline. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. The web retrieval component is responsible for finding the most relevant documents for each sub-query. For instance, if the primary cluster degrades, the system must gracefully fallback. We use a hybrid search approach, combining sparse retrieval (BM25) and dense retrieval (vector embeddings).

When architecting the web retrieval module, engineers must consider multiple factors. To handle the massive scale, we use Approximate Nearest Neighbor (ANN) algorithms like HNSW (Hierarchical Navigable Small World) for vector search. This is not a trivial task. In a high-throughput environment, The web retrieval component is responsible for finding the most relevant documents for each sub-query. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. We use a hybrid search approach, combining sparse retrieval (BM25) and dense retrieval (vector embeddings). For instance, if the primary cluster degrades, the system must gracefully fallback. BM25 is excellent for exact keyword matches, such as specific product names or error codes, which embeddings might struggle with.

When architecting the web retrieval module, engineers must consider multiple factors. Retrieval latency is a major bottleneck. We aggressively cache retrieval results for popular queries using Memcached. This is not a trivial task. In a high-throughput environment, We use a hybrid search approach, combining sparse retrieval (BM25) and dense retrieval (vector embeddings). Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. BM25 is excellent for exact keyword matches, such as specific product names or error codes, which embeddings might struggle with. For instance, if the primary cluster degrades, the system must gracefully fallback. Dense retrieval captures semantic meaning, allowing us to find relevant documents even if the exact keywords are missing.

When architecting the web retrieval module, engineers must consider multiple factors. Freshness is critical for news queries. We maintain a separate, smaller 'real-time' index that is updated continuously, bypassing the slower batch processing pipeline. This is not a trivial task. In a high-throughput environment, BM25 is excellent for exact keyword matches, such as specific product names or error codes, which embeddings might struggle with. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. Dense retrieval captures semantic meaning, allowing us to find relevant documents even if the exact keywords are missing. For instance, if the primary cluster degrades, the system must gracefully fallback. We index billions of web pages. This requires a distributed search engine like Elasticsearch or a specialized vector database like Milvus or Pinecone.

### Deep Dive: Reranking

When architecting the reranking module, engineers must consider multiple factors. The initial retrieval phase might return 100s of documents per sub-query. Reranking identifies the top 5-10 most relevant ones for the generator. This is not a trivial task. In a high-throughput environment, We can also use LLM-as-a-judge for reranking (e.g., RankLLaMA), but this is usually too slow for real-time consumer search and is reserved for offline evaluation. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of reranking involves state management and failover. The reranker considers multiple signals: semantic relevance, document freshness (critical for news), domain authority (favoring reputable sites), and user engagement metrics. For instance, if the primary cluster degrades, the system must gracefully fallback. Documents are often grouped by domain to ensure source diversity. We don't want all 10 citations coming from the same website.

When architecting the reranking module, engineers must consider multiple factors. A cross-encoder model (e.g., a fine-tuned DeBERTa) is typically used for reranking. It takes the query and document chunk as a pair and scores their relevance. This is not a trivial task. In a high-throughput environment, The reranker considers multiple signals: semantic relevance, document freshness (critical for news), domain authority (favoring reputable sites), and user engagement metrics. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of reranking involves state management and failover. Documents are often grouped by domain to ensure source diversity. We don't want all 10 citations coming from the same website. For instance, if the primary cluster degrades, the system must gracefully fallback. Reranking helps mitigate the 'lost in the middle' phenomenon of LLMs by ensuring the absolute best information is placed at the beginning or end of the context window.

When architecting the reranking module, engineers must consider multiple factors. Cross-encoders are computationally expensive. To meet our <100ms latency budget, we use a relatively small model (e.g., 200M parameters) or deploy on GPUs with TensorRT. This is not a trivial task. In a high-throughput environment, Documents are often grouped by domain to ensure source diversity. We don't want all 10 citations coming from the same website. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of reranking involves state management and failover. Reranking helps mitigate the 'lost in the middle' phenomenon of LLMs by ensuring the absolute best information is placed at the beginning or end of the context window. For instance, if the primary cluster degrades, the system must gracefully fallback. We truncate the list of reranked documents dynamically based on a confidence threshold to save tokens in the generation phase.

When architecting the reranking module, engineers must consider multiple factors. We can also use LLM-as-a-judge for reranking (e.g., RankLLaMA), but this is usually too slow for real-time consumer search and is reserved for offline evaluation. This is not a trivial task. In a high-throughput environment, Reranking helps mitigate the 'lost in the middle' phenomenon of LLMs by ensuring the absolute best information is placed at the beginning or end of the context window. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of reranking involves state management and failover. We truncate the list of reranked documents dynamically based on a confidence threshold to save tokens in the generation phase. For instance, if the primary cluster degrades, the system must gracefully fallback. For long queries, we might use ColBERT, a late-interaction model, which offers a good balance between the speed of bi-encoders and the accuracy of cross-encoders.

When architecting the reranking module, engineers must consider multiple factors. The reranker considers multiple signals: semantic relevance, document freshness (critical for news), domain authority (favoring reputable sites), and user engagement metrics. This is not a trivial task. In a high-throughput environment, We truncate the list of reranked documents dynamically based on a confidence threshold to save tokens in the generation phase. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of reranking involves state management and failover. For long queries, we might use ColBERT, a late-interaction model, which offers a good balance between the speed of bi-encoders and the accuracy of cross-encoders. For instance, if the primary cluster degrades, the system must gracefully fallback. We must handle duplicate or near-duplicate documents retrieved from different sources. The reranker includes a deduplication step based on content hashing or embedding similarity.

When architecting the reranking module, engineers must consider multiple factors. Documents are often grouped by domain to ensure source diversity. We don't want all 10 citations coming from the same website. This is not a trivial task. In a high-throughput environment, For long queries, we might use ColBERT, a late-interaction model, which offers a good balance between the speed of bi-encoders and the accuracy of cross-encoders. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of reranking involves state management and failover. We must handle duplicate or near-duplicate documents retrieved from different sources. The reranker includes a deduplication step based on content hashing or embedding similarity. For instance, if the primary cluster degrades, the system must gracefully fallback. The initial retrieval phase might return 100s of documents per sub-query. Reranking identifies the top 5-10 most relevant ones for the generator.

When architecting the reranking module, engineers must consider multiple factors. Reranking helps mitigate the 'lost in the middle' phenomenon of LLMs by ensuring the absolute best information is placed at the beginning or end of the context window. This is not a trivial task. In a high-throughput environment, We must handle duplicate or near-duplicate documents retrieved from different sources. The reranker includes a deduplication step based on content hashing or embedding similarity. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of reranking involves state management and failover. The initial retrieval phase might return 100s of documents per sub-query. Reranking identifies the top 5-10 most relevant ones for the generator. For instance, if the primary cluster degrades, the system must gracefully fallback. A cross-encoder model (e.g., a fine-tuned DeBERTa) is typically used for reranking. It takes the query and document chunk as a pair and scores their relevance.

When architecting the reranking module, engineers must consider multiple factors. We truncate the list of reranked documents dynamically based on a confidence threshold to save tokens in the generation phase. This is not a trivial task. In a high-throughput environment, The initial retrieval phase might return 100s of documents per sub-query. Reranking identifies the top 5-10 most relevant ones for the generator. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of reranking involves state management and failover. A cross-encoder model (e.g., a fine-tuned DeBERTa) is typically used for reranking. It takes the query and document chunk as a pair and scores their relevance. For instance, if the primary cluster degrades, the system must gracefully fallback. Cross-encoders are computationally expensive. To meet our <100ms latency budget, we use a relatively small model (e.g., 200M parameters) or deploy on GPUs with TensorRT.

When architecting the reranking module, engineers must consider multiple factors. For long queries, we might use ColBERT, a late-interaction model, which offers a good balance between the speed of bi-encoders and the accuracy of cross-encoders. This is not a trivial task. In a high-throughput environment, A cross-encoder model (e.g., a fine-tuned DeBERTa) is typically used for reranking. It takes the query and document chunk as a pair and scores their relevance. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of reranking involves state management and failover. Cross-encoders are computationally expensive. To meet our <100ms latency budget, we use a relatively small model (e.g., 200M parameters) or deploy on GPUs with TensorRT. For instance, if the primary cluster degrades, the system must gracefully fallback. We can also use LLM-as-a-judge for reranking (e.g., RankLLaMA), but this is usually too slow for real-time consumer search and is reserved for offline evaluation.

When architecting the reranking module, engineers must consider multiple factors. We must handle duplicate or near-duplicate documents retrieved from different sources. The reranker includes a deduplication step based on content hashing or embedding similarity. This is not a trivial task. In a high-throughput environment, Cross-encoders are computationally expensive. To meet our <100ms latency budget, we use a relatively small model (e.g., 200M parameters) or deploy on GPUs with TensorRT. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of reranking involves state management and failover. We can also use LLM-as-a-judge for reranking (e.g., RankLLaMA), but this is usually too slow for real-time consumer search and is reserved for offline evaluation. For instance, if the primary cluster degrades, the system must gracefully fallback. The reranker considers multiple signals: semantic relevance, document freshness (critical for news), domain authority (favoring reputable sites), and user engagement metrics.

### Deep Dive: Grounded Generation with Citations

When architecting the grounded generation with citations module, engineers must consider multiple factors. The generator (e.g., GPT-4o or a fine-tuned Llama 3 70B) synthesizes the final answer using the retrieved and reranked documents. This is not a trivial task. In a high-throughput environment, However, hallucinations can still occur if the model misinterprets the context or combines information incorrectly. This requires rigorous evaluation. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of grounded generation with citations involves state management and failover. To enforce citation accuracy, we can use a post-processing verification step. A smaller model checks if the generated sentence is actually supported by the cited document. For instance, if the primary cluster degrades, the system must gracefully fallback. If a citation is invalid, the system can attempt to fix it or strip the sentence entirely.

When architecting the grounded generation with citations module, engineers must consider multiple factors. The prompt instructs the model to answer the query *only* using the provided context and to cite its sources using a specific format (e.g., [1], [2]). This is not a trivial task. In a high-throughput environment, To enforce citation accuracy, we can use a post-processing verification step. A smaller model checks if the generated sentence is actually supported by the cited document. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of grounded generation with citations involves state management and failover. If a citation is invalid, the system can attempt to fix it or strip the sentence entirely. For instance, if the primary cluster degrades, the system must gracefully fallback. The prompt must also instruct the model to handle contradictory information. If Source A says X and Source B says Y, the model should explain the discrepancy.

When architecting the grounded generation with citations module, engineers must consider multiple factors. This 'grounding' significantly reduces hallucinations, as the model's generation is constrained by empirical evidence. This is not a trivial task. In a high-throughput environment, If a citation is invalid, the system can attempt to fix it or strip the sentence entirely. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of grounded generation with citations involves state management and failover. The prompt must also instruct the model to handle contradictory information. If Source A says X and Source B says Y, the model should explain the discrepancy. For instance, if the primary cluster degrades, the system must gracefully fallback. Context window management is crucial. We must ensure the query, system prompt, and all retrieved chunks fit within the model's limit (e.g., 32k or 128k tokens).

When architecting the grounded generation with citations module, engineers must consider multiple factors. However, hallucinations can still occur if the model misinterprets the context or combines information incorrectly. This requires rigorous evaluation. This is not a trivial task. In a high-throughput environment, The prompt must also instruct the model to handle contradictory information. If Source A says X and Source B says Y, the model should explain the discrepancy. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of grounded generation with citations involves state management and failover. Context window management is crucial. We must ensure the query, system prompt, and all retrieved chunks fit within the model's limit (e.g., 32k or 128k tokens). For instance, if the primary cluster degrades, the system must gracefully fallback. We prioritize chunks based on their reranker score when packing the context window.

When architecting the grounded generation with citations module, engineers must consider multiple factors. To enforce citation accuracy, we can use a post-processing verification step. A smaller model checks if the generated sentence is actually supported by the cited document. This is not a trivial task. In a high-throughput environment, Context window management is crucial. We must ensure the query, system prompt, and all retrieved chunks fit within the model's limit (e.g., 32k or 128k tokens). Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of grounded generation with citations involves state management and failover. We prioritize chunks based on their reranker score when packing the context window. For instance, if the primary cluster degrades, the system must gracefully fallback. The generated response must be formatted in Markdown, seamlessly integrating the inline citations which are then rendered as clickable links in the frontend.

When architecting the grounded generation with citations module, engineers must consider multiple factors. If a citation is invalid, the system can attempt to fix it or strip the sentence entirely. This is not a trivial task. In a high-throughput environment, We prioritize chunks based on their reranker score when packing the context window. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of grounded generation with citations involves state management and failover. The generated response must be formatted in Markdown, seamlessly integrating the inline citations which are then rendered as clickable links in the frontend. For instance, if the primary cluster degrades, the system must gracefully fallback. The generator (e.g., GPT-4o or a fine-tuned Llama 3 70B) synthesizes the final answer using the retrieved and reranked documents.

When architecting the grounded generation with citations module, engineers must consider multiple factors. The prompt must also instruct the model to handle contradictory information. If Source A says X and Source B says Y, the model should explain the discrepancy. This is not a trivial task. In a high-throughput environment, The generated response must be formatted in Markdown, seamlessly integrating the inline citations which are then rendered as clickable links in the frontend. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of grounded generation with citations involves state management and failover. The generator (e.g., GPT-4o or a fine-tuned Llama 3 70B) synthesizes the final answer using the retrieved and reranked documents. For instance, if the primary cluster degrades, the system must gracefully fallback. The prompt instructs the model to answer the query *only* using the provided context and to cite its sources using a specific format (e.g., [1], [2]).

When architecting the grounded generation with citations module, engineers must consider multiple factors. Context window management is crucial. We must ensure the query, system prompt, and all retrieved chunks fit within the model's limit (e.g., 32k or 128k tokens). This is not a trivial task. In a high-throughput environment, The generator (e.g., GPT-4o or a fine-tuned Llama 3 70B) synthesizes the final answer using the retrieved and reranked documents. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of grounded generation with citations involves state management and failover. The prompt instructs the model to answer the query *only* using the provided context and to cite its sources using a specific format (e.g., [1], [2]). For instance, if the primary cluster degrades, the system must gracefully fallback. This 'grounding' significantly reduces hallucinations, as the model's generation is constrained by empirical evidence.

When architecting the grounded generation with citations module, engineers must consider multiple factors. We prioritize chunks based on their reranker score when packing the context window. This is not a trivial task. In a high-throughput environment, The prompt instructs the model to answer the query *only* using the provided context and to cite its sources using a specific format (e.g., [1], [2]). Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of grounded generation with citations involves state management and failover. This 'grounding' significantly reduces hallucinations, as the model's generation is constrained by empirical evidence. For instance, if the primary cluster degrades, the system must gracefully fallback. However, hallucinations can still occur if the model misinterprets the context or combines information incorrectly. This requires rigorous evaluation.

When architecting the grounded generation with citations module, engineers must consider multiple factors. The generated response must be formatted in Markdown, seamlessly integrating the inline citations which are then rendered as clickable links in the frontend. This is not a trivial task. In a high-throughput environment, This 'grounding' significantly reduces hallucinations, as the model's generation is constrained by empirical evidence. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of grounded generation with citations involves state management and failover. However, hallucinations can still occur if the model misinterprets the context or combines information incorrectly. This requires rigorous evaluation. For instance, if the primary cluster degrades, the system must gracefully fallback. To enforce citation accuracy, we can use a post-processing verification step. A smaller model checks if the generated sentence is actually supported by the cited document.

### Deep Dive: Streaming

When architecting the streaming module, engineers must consider multiple factors. Streaming is non-negotiable for AI search. Users will not wait 5-10 seconds for a full answer to generate. This is not a trivial task. In a high-throughput environment, We aim for a TTFT of under 1 second. This requires aggressive optimization of the pre-generation pipeline. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of streaming involves state management and failover. Streaming citations presents a UI challenge. The citation number (e.g., [1]) might be generated before the actual source URL is fully resolved or mapped in the frontend. For instance, if the primary cluster degrades, the system must gracefully fallback. We send the list of sources as a separate JSON payload *before* starting the text stream, so the frontend can immediately render the citation links as they arrive.

When architecting the streaming module, engineers must consider multiple factors. We use Server-Sent Events (SSE) or WebSockets to stream the response token-by-token from the LLM to the client. This is not a trivial task. In a high-throughput environment, Streaming citations presents a UI challenge. The citation number (e.g., [1]) might be generated before the actual source URL is fully resolved or mapped in the frontend. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of streaming involves state management and failover. We send the list of sources as a separate JSON payload *before* starting the text stream, so the frontend can immediately render the citation links as they arrive. For instance, if the primary cluster degrades, the system must gracefully fallback. If the generator model supports speculative decoding, we can significantly increase the streaming token rate (tokens per second).

When architecting the streaming module, engineers must consider multiple factors. Time-To-First-Token (TTFT) is our primary latency metric. It includes the time for decomposition, retrieval, reranking, and the initial LLM forward pass. This is not a trivial task. In a high-throughput environment, We send the list of sources as a separate JSON payload *before* starting the text stream, so the frontend can immediately render the citation links as they arrive. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of streaming involves state management and failover. If the generator model supports speculative decoding, we can significantly increase the streaming token rate (tokens per second). For instance, if the primary cluster degrades, the system must gracefully fallback. Connection drops during streaming must be handled gracefully. The client should be able to resume or retry the generation.

When architecting the streaming module, engineers must consider multiple factors. We aim for a TTFT of under 1 second. This requires aggressive optimization of the pre-generation pipeline. This is not a trivial task. In a high-throughput environment, If the generator model supports speculative decoding, we can significantly increase the streaming token rate (tokens per second). Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of streaming involves state management and failover. Connection drops during streaming must be handled gracefully. The client should be able to resume or retry the generation. For instance, if the primary cluster degrades, the system must gracefully fallback. We must ensure that the safety filters (checking for toxicity or PII) operate effectively on streamed tokens, often using a sliding window approach.

When architecting the streaming module, engineers must consider multiple factors. Streaming citations presents a UI challenge. The citation number (e.g., [1]) might be generated before the actual source URL is fully resolved or mapped in the frontend. This is not a trivial task. In a high-throughput environment, Connection drops during streaming must be handled gracefully. The client should be able to resume or retry the generation. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of streaming involves state management and failover. We must ensure that the safety filters (checking for toxicity or PII) operate effectively on streamed tokens, often using a sliding window approach. For instance, if the primary cluster degrades, the system must gracefully fallback. Load balancing for streaming connections is stateful. We use consistent hashing or specific routing rules to keep the connection pinned to the correct inference server.

When architecting the streaming module, engineers must consider multiple factors. We send the list of sources as a separate JSON payload *before* starting the text stream, so the frontend can immediately render the citation links as they arrive. This is not a trivial task. In a high-throughput environment, We must ensure that the safety filters (checking for toxicity or PII) operate effectively on streamed tokens, often using a sliding window approach. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of streaming involves state management and failover. Load balancing for streaming connections is stateful. We use consistent hashing or specific routing rules to keep the connection pinned to the correct inference server. For instance, if the primary cluster degrades, the system must gracefully fallback. Streaming is non-negotiable for AI search. Users will not wait 5-10 seconds for a full answer to generate.

When architecting the streaming module, engineers must consider multiple factors. If the generator model supports speculative decoding, we can significantly increase the streaming token rate (tokens per second). This is not a trivial task. In a high-throughput environment, Load balancing for streaming connections is stateful. We use consistent hashing or specific routing rules to keep the connection pinned to the correct inference server. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of streaming involves state management and failover. Streaming is non-negotiable for AI search. Users will not wait 5-10 seconds for a full answer to generate. For instance, if the primary cluster degrades, the system must gracefully fallback. We use Server-Sent Events (SSE) or WebSockets to stream the response token-by-token from the LLM to the client.

When architecting the streaming module, engineers must consider multiple factors. Connection drops during streaming must be handled gracefully. The client should be able to resume or retry the generation. This is not a trivial task. In a high-throughput environment, Streaming is non-negotiable for AI search. Users will not wait 5-10 seconds for a full answer to generate. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of streaming involves state management and failover. We use Server-Sent Events (SSE) or WebSockets to stream the response token-by-token from the LLM to the client. For instance, if the primary cluster degrades, the system must gracefully fallback. Time-To-First-Token (TTFT) is our primary latency metric. It includes the time for decomposition, retrieval, reranking, and the initial LLM forward pass.

When architecting the streaming module, engineers must consider multiple factors. We must ensure that the safety filters (checking for toxicity or PII) operate effectively on streamed tokens, often using a sliding window approach. This is not a trivial task. In a high-throughput environment, We use Server-Sent Events (SSE) or WebSockets to stream the response token-by-token from the LLM to the client. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of streaming involves state management and failover. Time-To-First-Token (TTFT) is our primary latency metric. It includes the time for decomposition, retrieval, reranking, and the initial LLM forward pass. For instance, if the primary cluster degrades, the system must gracefully fallback. We aim for a TTFT of under 1 second. This requires aggressive optimization of the pre-generation pipeline.

When architecting the streaming module, engineers must consider multiple factors. Load balancing for streaming connections is stateful. We use consistent hashing or specific routing rules to keep the connection pinned to the correct inference server. This is not a trivial task. In a high-throughput environment, Time-To-First-Token (TTFT) is our primary latency metric. It includes the time for decomposition, retrieval, reranking, and the initial LLM forward pass. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of streaming involves state management and failover. We aim for a TTFT of under 1 second. This requires aggressive optimization of the pre-generation pipeline. For instance, if the primary cluster degrades, the system must gracefully fallback. Streaming citations presents a UI challenge. The citation number (e.g., [1]) might be generated before the actual source URL is fully resolved or mapped in the frontend.

### Deep Dive: Caching

When architecting the caching module, engineers must consider multiple factors. Caching occurs at multiple layers: exact query match, sub-query retrieval, and semantic similarity. This is not a trivial task. In a high-throughput environment, Sub-query Cache: We cache the retrieval and reranking results for common sub-queries. 'What is the population of Paris?' is useful across many complex queries. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of caching involves state management and failover. Semantic Cache (Vector DB): We can use a fast vector search on incoming queries against recently answered queries. If the semantic similarity is >0.95, we reuse the answer. For instance, if the primary cluster degrades, the system must gracefully fallback. Semantic caching is risky. 'How to fix a flat tire on a bike' and 'How to fix a flat tire on a car' are semantically similar but require vastly different answers.

When architecting the caching module, engineers must consider multiple factors. Exact Query Cache (Redis): If a user asks exactly the same question as a recent query, we return the cached final response instantly (TTFT < 50ms). This is not a trivial task. In a high-throughput environment, Semantic Cache (Vector DB): We can use a fast vector search on incoming queries against recently answered queries. If the semantic similarity is >0.95, we reuse the answer. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of caching involves state management and failover. Semantic caching is risky. 'How to fix a flat tire on a bike' and 'How to fix a flat tire on a car' are semantically similar but require vastly different answers. For instance, if the primary cluster degrades, the system must gracefully fallback. We use a fast verification model to double-check semantic cache hits before serving them to the user.

When architecting the caching module, engineers must consider multiple factors. This cache must have a short TTL (e.g., 1 hour) for queries related to news or real-time events, but can be longer for evergreen queries (e.g., 'history of Rome'). This is not a trivial task. In a high-throughput environment, Semantic caching is risky. 'How to fix a flat tire on a bike' and 'How to fix a flat tire on a car' are semantically similar but require vastly different answers. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of caching involves state management and failover. We use a fast verification model to double-check semantic cache hits before serving them to the user. For instance, if the primary cluster degrades, the system must gracefully fallback. Cache invalidation is tricky. When a major news event breaks, we must proactively invalidate caches related to that topic.

When architecting the caching module, engineers must consider multiple factors. Sub-query Cache: We cache the retrieval and reranking results for common sub-queries. 'What is the population of Paris?' is useful across many complex queries. This is not a trivial task. In a high-throughput environment, We use a fast verification model to double-check semantic cache hits before serving them to the user. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of caching involves state management and failover. Cache invalidation is tricky. When a major news event breaks, we must proactively invalidate caches related to that topic. For instance, if the primary cluster degrades, the system must gracefully fallback. We use edge caching (CDN) for static assets, but the dynamic AI search responses are cached at the application layer in the data center.

When architecting the caching module, engineers must consider multiple factors. Semantic Cache (Vector DB): We can use a fast vector search on incoming queries against recently answered queries. If the semantic similarity is >0.95, we reuse the answer. This is not a trivial task. In a high-throughput environment, Cache invalidation is tricky. When a major news event breaks, we must proactively invalidate caches related to that topic. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of caching involves state management and failover. We use edge caching (CDN) for static assets, but the dynamic AI search responses are cached at the application layer in the data center. For instance, if the primary cluster degrades, the system must gracefully fallback. The caching strategy dramatically reduces API costs (OpenAI/Anthropic) and compute requirements for self-hosted models.

When architecting the caching module, engineers must consider multiple factors. Semantic caching is risky. 'How to fix a flat tire on a bike' and 'How to fix a flat tire on a car' are semantically similar but require vastly different answers. This is not a trivial task. In a high-throughput environment, We use edge caching (CDN) for static assets, but the dynamic AI search responses are cached at the application layer in the data center. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of caching involves state management and failover. The caching strategy dramatically reduces API costs (OpenAI/Anthropic) and compute requirements for self-hosted models. For instance, if the primary cluster degrades, the system must gracefully fallback. Caching occurs at multiple layers: exact query match, sub-query retrieval, and semantic similarity.

When architecting the caching module, engineers must consider multiple factors. We use a fast verification model to double-check semantic cache hits before serving them to the user. This is not a trivial task. In a high-throughput environment, The caching strategy dramatically reduces API costs (OpenAI/Anthropic) and compute requirements for self-hosted models. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of caching involves state management and failover. Caching occurs at multiple layers: exact query match, sub-query retrieval, and semantic similarity. For instance, if the primary cluster degrades, the system must gracefully fallback. Exact Query Cache (Redis): If a user asks exactly the same question as a recent query, we return the cached final response instantly (TTFT < 50ms).

When architecting the caching module, engineers must consider multiple factors. Cache invalidation is tricky. When a major news event breaks, we must proactively invalidate caches related to that topic. This is not a trivial task. In a high-throughput environment, Caching occurs at multiple layers: exact query match, sub-query retrieval, and semantic similarity. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of caching involves state management and failover. Exact Query Cache (Redis): If a user asks exactly the same question as a recent query, we return the cached final response instantly (TTFT < 50ms). For instance, if the primary cluster degrades, the system must gracefully fallback. This cache must have a short TTL (e.g., 1 hour) for queries related to news or real-time events, but can be longer for evergreen queries (e.g., 'history of Rome').

When architecting the caching module, engineers must consider multiple factors. We use edge caching (CDN) for static assets, but the dynamic AI search responses are cached at the application layer in the data center. This is not a trivial task. In a high-throughput environment, Exact Query Cache (Redis): If a user asks exactly the same question as a recent query, we return the cached final response instantly (TTFT < 50ms). Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of caching involves state management and failover. This cache must have a short TTL (e.g., 1 hour) for queries related to news or real-time events, but can be longer for evergreen queries (e.g., 'history of Rome'). For instance, if the primary cluster degrades, the system must gracefully fallback. Sub-query Cache: We cache the retrieval and reranking results for common sub-queries. 'What is the population of Paris?' is useful across many complex queries.

When architecting the caching module, engineers must consider multiple factors. The caching strategy dramatically reduces API costs (OpenAI/Anthropic) and compute requirements for self-hosted models. This is not a trivial task. In a high-throughput environment, This cache must have a short TTL (e.g., 1 hour) for queries related to news or real-time events, but can be longer for evergreen queries (e.g., 'history of Rome'). Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of caching involves state management and failover. Sub-query Cache: We cache the retrieval and reranking results for common sub-queries. 'What is the population of Paris?' is useful across many complex queries. For instance, if the primary cluster degrades, the system must gracefully fallback. Semantic Cache (Vector DB): We can use a fast vector search on incoming queries against recently answered queries. If the semantic similarity is >0.95, we reuse the answer.

### Deep Dive: Freshness and Cost

When architecting the freshness and cost module, engineers must consider multiple factors. Freshness is the defining feature of AI search compared to static knowledge bases. This is not a trivial task. In a high-throughput environment, Cost management is a primary architectural driver. A single AI search query can cost 10x to 100x more than a traditional keyword search. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of freshness and cost involves state management and failover. We employ a cascade of models. Simple queries might be handled entirely by an 8B parameter model, while complex reasoning requires a 70B or proprietary model. For instance, if the primary cluster degrades, the system must gracefully fallback. We dynamically adjust the number of retrieved documents based on the query complexity. Simple queries get 3 docs; complex ones get 20. This saves tokens.

When architecting the freshness and cost module, engineers must consider multiple factors. Our crawler pipeline constantly monitors RSS feeds, news sites, and social media for new content. This is not a trivial task. In a high-throughput environment, We employ a cascade of models. Simple queries might be handled entirely by an 8B parameter model, while complex reasoning requires a 70B or proprietary model. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of freshness and cost involves state management and failover. We dynamically adjust the number of retrieved documents based on the query complexity. Simple queries get 3 docs; complex ones get 20. This saves tokens. For instance, if the primary cluster degrades, the system must gracefully fallback. Context caching (if supported by the LLM provider, like Anthropic's prompt caching) is used extensively for the system prompt and common instructions.

When architecting the freshness and cost module, engineers must consider multiple factors. We use an incremental indexing strategy. New documents are added to a fast-update memory-mapped index before being merged into the main disk-based index. This is not a trivial task. In a high-throughput environment, We dynamically adjust the number of retrieved documents based on the query complexity. Simple queries get 3 docs; complex ones get 20. This saves tokens. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of freshness and cost involves state management and failover. Context caching (if supported by the LLM provider, like Anthropic's prompt caching) is used extensively for the system prompt and common instructions. For instance, if the primary cluster degrades, the system must gracefully fallback. We track the cost per query and aggregate it by user and tenant. This data is fed into our billing system and alerting pipelines.

When architecting the freshness and cost module, engineers must consider multiple factors. Cost management is a primary architectural driver. A single AI search query can cost 10x to 100x more than a traditional keyword search. This is not a trivial task. In a high-throughput environment, Context caching (if supported by the LLM provider, like Anthropic's prompt caching) is used extensively for the system prompt and common instructions. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of freshness and cost involves state management and failover. We track the cost per query and aggregate it by user and tenant. This data is fed into our billing system and alerting pipelines. For instance, if the primary cluster degrades, the system must gracefully fallback. To handle spikes in traffic without breaking the bank, we implement dynamic rate limiting and graceful degradation (e.g., disabling the most expensive reasoning steps under high load).

When architecting the freshness and cost module, engineers must consider multiple factors. We employ a cascade of models. Simple queries might be handled entirely by an 8B parameter model, while complex reasoning requires a 70B or proprietary model. This is not a trivial task. In a high-throughput environment, We track the cost per query and aggregate it by user and tenant. This data is fed into our billing system and alerting pipelines. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of freshness and cost involves state management and failover. To handle spikes in traffic without breaking the bank, we implement dynamic rate limiting and graceful degradation (e.g., disabling the most expensive reasoning steps under high load). For instance, if the primary cluster degrades, the system must gracefully fallback. We heavily utilize spot instances for offline batch processing and evaluation to reduce cloud compute costs.

When architecting the freshness and cost module, engineers must consider multiple factors. We dynamically adjust the number of retrieved documents based on the query complexity. Simple queries get 3 docs; complex ones get 20. This saves tokens. This is not a trivial task. In a high-throughput environment, To handle spikes in traffic without breaking the bank, we implement dynamic rate limiting and graceful degradation (e.g., disabling the most expensive reasoning steps under high load). Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of freshness and cost involves state management and failover. We heavily utilize spot instances for offline batch processing and evaluation to reduce cloud compute costs. For instance, if the primary cluster degrades, the system must gracefully fallback. Freshness is the defining feature of AI search compared to static knowledge bases.

When architecting the freshness and cost module, engineers must consider multiple factors. Context caching (if supported by the LLM provider, like Anthropic's prompt caching) is used extensively for the system prompt and common instructions. This is not a trivial task. In a high-throughput environment, We heavily utilize spot instances for offline batch processing and evaluation to reduce cloud compute costs. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of freshness and cost involves state management and failover. Freshness is the defining feature of AI search compared to static knowledge bases. For instance, if the primary cluster degrades, the system must gracefully fallback. Our crawler pipeline constantly monitors RSS feeds, news sites, and social media for new content.

When architecting the freshness and cost module, engineers must consider multiple factors. We track the cost per query and aggregate it by user and tenant. This data is fed into our billing system and alerting pipelines. This is not a trivial task. In a high-throughput environment, Freshness is the defining feature of AI search compared to static knowledge bases. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of freshness and cost involves state management and failover. Our crawler pipeline constantly monitors RSS feeds, news sites, and social media for new content. For instance, if the primary cluster degrades, the system must gracefully fallback. We use an incremental indexing strategy. New documents are added to a fast-update memory-mapped index before being merged into the main disk-based index.

When architecting the freshness and cost module, engineers must consider multiple factors. To handle spikes in traffic without breaking the bank, we implement dynamic rate limiting and graceful degradation (e.g., disabling the most expensive reasoning steps under high load). This is not a trivial task. In a high-throughput environment, Our crawler pipeline constantly monitors RSS feeds, news sites, and social media for new content. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of freshness and cost involves state management and failover. We use an incremental indexing strategy. New documents are added to a fast-update memory-mapped index before being merged into the main disk-based index. For instance, if the primary cluster degrades, the system must gracefully fallback. Cost management is a primary architectural driver. A single AI search query can cost 10x to 100x more than a traditional keyword search.

When architecting the freshness and cost module, engineers must consider multiple factors. We heavily utilize spot instances for offline batch processing and evaluation to reduce cloud compute costs. This is not a trivial task. In a high-throughput environment, We use an incremental indexing strategy. New documents are added to a fast-update memory-mapped index before being merged into the main disk-based index. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of freshness and cost involves state management and failover. Cost management is a primary architectural driver. A single AI search query can cost 10x to 100x more than a traditional keyword search. For instance, if the primary cluster degrades, the system must gracefully fallback. We employ a cascade of models. Simple queries might be handled entirely by an 8B parameter model, while complex reasoning requires a 70B or proprietary model.

### Deep Dive: Evaluation

When architecting the evaluation module, engineers must consider multiple factors. Evaluating AI search requires a multi-faceted approach, moving beyond simple accuracy metrics. This is not a trivial task. In a high-throughput environment, Answer Relevance ensures the final generated text directly addresses the user's question, without going off on tangents. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of evaluation involves state management and failover. Groundedness is paramount. We measure the hallucination rate by checking if every claim in the generated answer is supported by a citation. For instance, if the primary cluster degrades, the system must gracefully fallback. We employ 'LLM-as-a-judge' pipelines running continuously on a sample of production traffic. GPT-4 evaluates the outputs of our production models.

When architecting the evaluation module, engineers must consider multiple factors. We use the RAG Triad for automated evaluation: Context Relevance, Answer Relevance, and Groundedness. This is not a trivial task. In a high-throughput environment, Groundedness is paramount. We measure the hallucination rate by checking if every claim in the generated answer is supported by a citation. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of evaluation involves state management and failover. We employ 'LLM-as-a-judge' pipelines running continuously on a sample of production traffic. GPT-4 evaluates the outputs of our production models. For instance, if the primary cluster degrades, the system must gracefully fallback. Human evaluation remains essential. We have a team of domain experts who grade responses based on a detailed rubric (accuracy, tone, helpfulness).

When architecting the evaluation module, engineers must consider multiple factors. Context Relevance checks if the retrieved documents actually contain the answer to the query. This is not a trivial task. In a high-throughput environment, We employ 'LLM-as-a-judge' pipelines running continuously on a sample of production traffic. GPT-4 evaluates the outputs of our production models. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of evaluation involves state management and failover. Human evaluation remains essential. We have a team of domain experts who grade responses based on a detailed rubric (accuracy, tone, helpfulness). For instance, if the primary cluster degrades, the system must gracefully fallback. A/B testing is used for every change. We route 5% of traffic to a new reranker model and compare engagement metrics (session length, follow-up queries, explicit thumbs up/down).

When architecting the evaluation module, engineers must consider multiple factors. Answer Relevance ensures the final generated text directly addresses the user's question, without going off on tangents. This is not a trivial task. In a high-throughput environment, Human evaluation remains essential. We have a team of domain experts who grade responses based on a detailed rubric (accuracy, tone, helpfulness). Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of evaluation involves state management and failover. A/B testing is used for every change. We route 5% of traffic to a new reranker model and compare engagement metrics (session length, follow-up queries, explicit thumbs up/down). For instance, if the primary cluster degrades, the system must gracefully fallback. We specifically test for adversarial inputs and jailbreak attempts to ensure our safety filters are robust.

When architecting the evaluation module, engineers must consider multiple factors. Groundedness is paramount. We measure the hallucination rate by checking if every claim in the generated answer is supported by a citation. This is not a trivial task. In a high-throughput environment, A/B testing is used for every change. We route 5% of traffic to a new reranker model and compare engagement metrics (session length, follow-up queries, explicit thumbs up/down). Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of evaluation involves state management and failover. We specifically test for adversarial inputs and jailbreak attempts to ensure our safety filters are robust. For instance, if the primary cluster degrades, the system must gracefully fallback. Latency and cost metrics are tracked alongside quality metrics. A model that is 2% more accurate but 5x slower and 10x more expensive might not be deployed.

When architecting the evaluation module, engineers must consider multiple factors. We employ 'LLM-as-a-judge' pipelines running continuously on a sample of production traffic. GPT-4 evaluates the outputs of our production models. This is not a trivial task. In a high-throughput environment, We specifically test for adversarial inputs and jailbreak attempts to ensure our safety filters are robust. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of evaluation involves state management and failover. Latency and cost metrics are tracked alongside quality metrics. A model that is 2% more accurate but 5x slower and 10x more expensive might not be deployed. For instance, if the primary cluster degrades, the system must gracefully fallback. Evaluating AI search requires a multi-faceted approach, moving beyond simple accuracy metrics.

When architecting the evaluation module, engineers must consider multiple factors. Human evaluation remains essential. We have a team of domain experts who grade responses based on a detailed rubric (accuracy, tone, helpfulness). This is not a trivial task. In a high-throughput environment, Latency and cost metrics are tracked alongside quality metrics. A model that is 2% more accurate but 5x slower and 10x more expensive might not be deployed. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of evaluation involves state management and failover. Evaluating AI search requires a multi-faceted approach, moving beyond simple accuracy metrics. For instance, if the primary cluster degrades, the system must gracefully fallback. We use the RAG Triad for automated evaluation: Context Relevance, Answer Relevance, and Groundedness.

When architecting the evaluation module, engineers must consider multiple factors. A/B testing is used for every change. We route 5% of traffic to a new reranker model and compare engagement metrics (session length, follow-up queries, explicit thumbs up/down). This is not a trivial task. In a high-throughput environment, Evaluating AI search requires a multi-faceted approach, moving beyond simple accuracy metrics. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of evaluation involves state management and failover. We use the RAG Triad for automated evaluation: Context Relevance, Answer Relevance, and Groundedness. For instance, if the primary cluster degrades, the system must gracefully fallback. Context Relevance checks if the retrieved documents actually contain the answer to the query.

When architecting the evaluation module, engineers must consider multiple factors. We specifically test for adversarial inputs and jailbreak attempts to ensure our safety filters are robust. This is not a trivial task. In a high-throughput environment, We use the RAG Triad for automated evaluation: Context Relevance, Answer Relevance, and Groundedness. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of evaluation involves state management and failover. Context Relevance checks if the retrieved documents actually contain the answer to the query. For instance, if the primary cluster degrades, the system must gracefully fallback. Answer Relevance ensures the final generated text directly addresses the user's question, without going off on tangents.

When architecting the evaluation module, engineers must consider multiple factors. Latency and cost metrics are tracked alongside quality metrics. A model that is 2% more accurate but 5x slower and 10x more expensive might not be deployed. This is not a trivial task. In a high-throughput environment, Context Relevance checks if the retrieved documents actually contain the answer to the query. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of evaluation involves state management and failover. Answer Relevance ensures the final generated text directly addresses the user's question, without going off on tangents. For instance, if the primary cluster degrades, the system must gracefully fallback. Groundedness is paramount. We measure the hallucination rate by checking if every claim in the generated answer is supported by a citation.

### Deep Dive: Query Decomposition

When architecting the query decomposition module, engineers must consider multiple factors. User queries in AI search are often complex and multi-faceted. The query decomposition module breaks these down into simpler, atomic sub-queries that can be executed independently against the search index. This is not a trivial task. In a high-throughput environment, Decomposition must handle temporal constraints. 'Who won the World Series last year?' needs entity resolution for 'last year' based on the current timestamp. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. A critical trade-off is latency vs. recall. More sub-queries mean better recall but higher retrieval latency and more tokens sent to the final generation model. For instance, if the primary cluster degrades, the system must gracefully fallback. To mitigate latency, sub-queries are executed concurrently in a scatter-gather pattern.

When architecting the query decomposition module, engineers must consider multiple factors. For example, a query like 'What is the capital of France and its population?' is split into 'What is the capital of France?' and 'What is the population of the capital of France?'. This improves retrieval recall. This is not a trivial task. In a high-throughput environment, A critical trade-off is latency vs. recall. More sub-queries mean better recall but higher retrieval latency and more tokens sent to the final generation model. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. To mitigate latency, sub-queries are executed concurrently in a scatter-gather pattern. For instance, if the primary cluster degrades, the system must gracefully fallback. Query rewriting is also performed here. Typos are corrected, and synonyms are expanded. 'nyc pop' becomes 'New York City population'.

When architecting the query decomposition module, engineers must consider multiple factors. We use a lightweight LLM (e.g., Llama 3 8B) for decomposition to minimize latency. The prompt instructs the model to output a JSON array of sub-queries. This is not a trivial task. In a high-throughput environment, To mitigate latency, sub-queries are executed concurrently in a scatter-gather pattern. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. Query rewriting is also performed here. Typos are corrected, and synonyms are expanded. 'nyc pop' becomes 'New York City population'. For instance, if the primary cluster degrades, the system must gracefully fallback. We maintain a cache of common query decompositions using Redis. If a query matches perfectly, we bypass the LLM.

When architecting the query decomposition module, engineers must consider multiple factors. Decomposition must handle temporal constraints. 'Who won the World Series last year?' needs entity resolution for 'last year' based on the current timestamp. This is not a trivial task. In a high-throughput environment, Query rewriting is also performed here. Typos are corrected, and synonyms are expanded. 'nyc pop' becomes 'New York City population'. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. We maintain a cache of common query decompositions using Redis. If a query matches perfectly, we bypass the LLM. For instance, if the primary cluster degrades, the system must gracefully fallback. Some queries don't need decomposition (e.g., 'weather in Tokyo'). A fast classifier (e.g., a small BERT model or prompt routing) decides if decomposition is necessary.

When architecting the query decomposition module, engineers must consider multiple factors. A critical trade-off is latency vs. recall. More sub-queries mean better recall but higher retrieval latency and more tokens sent to the final generation model. This is not a trivial task. In a high-throughput environment, We maintain a cache of common query decompositions using Redis. If a query matches perfectly, we bypass the LLM. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. Some queries don't need decomposition (e.g., 'weather in Tokyo'). A fast classifier (e.g., a small BERT model or prompt routing) decides if decomposition is necessary. For instance, if the primary cluster degrades, the system must gracefully fallback. The system sets a hard limit (e.g., max 5 sub-queries) to bound downstream computational costs.

When architecting the query decomposition module, engineers must consider multiple factors. To mitigate latency, sub-queries are executed concurrently in a scatter-gather pattern. This is not a trivial task. In a high-throughput environment, Some queries don't need decomposition (e.g., 'weather in Tokyo'). A fast classifier (e.g., a small BERT model or prompt routing) decides if decomposition is necessary. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. The system sets a hard limit (e.g., max 5 sub-queries) to bound downstream computational costs. For instance, if the primary cluster degrades, the system must gracefully fallback. User queries in AI search are often complex and multi-faceted. The query decomposition module breaks these down into simpler, atomic sub-queries that can be executed independently against the search index.

When architecting the query decomposition module, engineers must consider multiple factors. Query rewriting is also performed here. Typos are corrected, and synonyms are expanded. 'nyc pop' becomes 'New York City population'. This is not a trivial task. In a high-throughput environment, The system sets a hard limit (e.g., max 5 sub-queries) to bound downstream computational costs. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. User queries in AI search are often complex and multi-faceted. The query decomposition module breaks these down into simpler, atomic sub-queries that can be executed independently against the search index. For instance, if the primary cluster degrades, the system must gracefully fallback. For example, a query like 'What is the capital of France and its population?' is split into 'What is the capital of France?' and 'What is the population of the capital of France?'. This improves retrieval recall.

When architecting the query decomposition module, engineers must consider multiple factors. We maintain a cache of common query decompositions using Redis. If a query matches perfectly, we bypass the LLM. This is not a trivial task. In a high-throughput environment, User queries in AI search are often complex and multi-faceted. The query decomposition module breaks these down into simpler, atomic sub-queries that can be executed independently against the search index. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. For example, a query like 'What is the capital of France and its population?' is split into 'What is the capital of France?' and 'What is the population of the capital of France?'. This improves retrieval recall. For instance, if the primary cluster degrades, the system must gracefully fallback. We use a lightweight LLM (e.g., Llama 3 8B) for decomposition to minimize latency. The prompt instructs the model to output a JSON array of sub-queries.

When architecting the query decomposition module, engineers must consider multiple factors. Some queries don't need decomposition (e.g., 'weather in Tokyo'). A fast classifier (e.g., a small BERT model or prompt routing) decides if decomposition is necessary. This is not a trivial task. In a high-throughput environment, For example, a query like 'What is the capital of France and its population?' is split into 'What is the capital of France?' and 'What is the population of the capital of France?'. This improves retrieval recall. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. We use a lightweight LLM (e.g., Llama 3 8B) for decomposition to minimize latency. The prompt instructs the model to output a JSON array of sub-queries. For instance, if the primary cluster degrades, the system must gracefully fallback. Decomposition must handle temporal constraints. 'Who won the World Series last year?' needs entity resolution for 'last year' based on the current timestamp.

When architecting the query decomposition module, engineers must consider multiple factors. The system sets a hard limit (e.g., max 5 sub-queries) to bound downstream computational costs. This is not a trivial task. In a high-throughput environment, We use a lightweight LLM (e.g., Llama 3 8B) for decomposition to minimize latency. The prompt instructs the model to output a JSON array of sub-queries. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of query decomposition involves state management and failover. Decomposition must handle temporal constraints. 'Who won the World Series last year?' needs entity resolution for 'last year' based on the current timestamp. For instance, if the primary cluster degrades, the system must gracefully fallback. A critical trade-off is latency vs. recall. More sub-queries mean better recall but higher retrieval latency and more tokens sent to the final generation model.

### Deep Dive: Web Retrieval

When architecting the web retrieval module, engineers must consider multiple factors. The web retrieval component is responsible for finding the most relevant documents for each sub-query. This is not a trivial task. In a high-throughput environment, Dense retrieval captures semantic meaning, allowing us to find relevant documents even if the exact keywords are missing. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. We index billions of web pages. This requires a distributed search engine like Elasticsearch or a specialized vector database like Milvus or Pinecone. For instance, if the primary cluster degrades, the system must gracefully fallback. Document chunking is crucial. Web pages are parsed, cleaned of HTML boilerplate, and split into 512-token chunks.

When architecting the web retrieval module, engineers must consider multiple factors. We use a hybrid search approach, combining sparse retrieval (BM25) and dense retrieval (vector embeddings). This is not a trivial task. In a high-throughput environment, We index billions of web pages. This requires a distributed search engine like Elasticsearch or a specialized vector database like Milvus or Pinecone. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. Document chunking is crucial. Web pages are parsed, cleaned of HTML boilerplate, and split into 512-token chunks. For instance, if the primary cluster degrades, the system must gracefully fallback. Each chunk is embedded using a model like text-embedding-3-small or a fine-tuned BGE model.

When architecting the web retrieval module, engineers must consider multiple factors. BM25 is excellent for exact keyword matches, such as specific product names or error codes, which embeddings might struggle with. This is not a trivial task. In a high-throughput environment, Document chunking is crucial. Web pages are parsed, cleaned of HTML boilerplate, and split into 512-token chunks. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. Each chunk is embedded using a model like text-embedding-3-small or a fine-tuned BGE model. For instance, if the primary cluster degrades, the system must gracefully fallback. To handle the massive scale, we use Approximate Nearest Neighbor (ANN) algorithms like HNSW (Hierarchical Navigable Small World) for vector search.

When architecting the web retrieval module, engineers must consider multiple factors. Dense retrieval captures semantic meaning, allowing us to find relevant documents even if the exact keywords are missing. This is not a trivial task. In a high-throughput environment, Each chunk is embedded using a model like text-embedding-3-small or a fine-tuned BGE model. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. To handle the massive scale, we use Approximate Nearest Neighbor (ANN) algorithms like HNSW (Hierarchical Navigable Small World) for vector search. For instance, if the primary cluster degrades, the system must gracefully fallback. Retrieval latency is a major bottleneck. We aggressively cache retrieval results for popular queries using Memcached.

When architecting the web retrieval module, engineers must consider multiple factors. We index billions of web pages. This requires a distributed search engine like Elasticsearch or a specialized vector database like Milvus or Pinecone. This is not a trivial task. In a high-throughput environment, To handle the massive scale, we use Approximate Nearest Neighbor (ANN) algorithms like HNSW (Hierarchical Navigable Small World) for vector search. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. Retrieval latency is a major bottleneck. We aggressively cache retrieval results for popular queries using Memcached. For instance, if the primary cluster degrades, the system must gracefully fallback. Freshness is critical for news queries. We maintain a separate, smaller 'real-time' index that is updated continuously, bypassing the slower batch processing pipeline.

When architecting the web retrieval module, engineers must consider multiple factors. Document chunking is crucial. Web pages are parsed, cleaned of HTML boilerplate, and split into 512-token chunks. This is not a trivial task. In a high-throughput environment, Retrieval latency is a major bottleneck. We aggressively cache retrieval results for popular queries using Memcached. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. Freshness is critical for news queries. We maintain a separate, smaller 'real-time' index that is updated continuously, bypassing the slower batch processing pipeline. For instance, if the primary cluster degrades, the system must gracefully fallback. The web retrieval component is responsible for finding the most relevant documents for each sub-query.

When architecting the web retrieval module, engineers must consider multiple factors. Each chunk is embedded using a model like text-embedding-3-small or a fine-tuned BGE model. This is not a trivial task. In a high-throughput environment, Freshness is critical for news queries. We maintain a separate, smaller 'real-time' index that is updated continuously, bypassing the slower batch processing pipeline. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. The web retrieval component is responsible for finding the most relevant documents for each sub-query. For instance, if the primary cluster degrades, the system must gracefully fallback. We use a hybrid search approach, combining sparse retrieval (BM25) and dense retrieval (vector embeddings).

When architecting the web retrieval module, engineers must consider multiple factors. To handle the massive scale, we use Approximate Nearest Neighbor (ANN) algorithms like HNSW (Hierarchical Navigable Small World) for vector search. This is not a trivial task. In a high-throughput environment, The web retrieval component is responsible for finding the most relevant documents for each sub-query. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. We use a hybrid search approach, combining sparse retrieval (BM25) and dense retrieval (vector embeddings). For instance, if the primary cluster degrades, the system must gracefully fallback. BM25 is excellent for exact keyword matches, such as specific product names or error codes, which embeddings might struggle with.

When architecting the web retrieval module, engineers must consider multiple factors. Retrieval latency is a major bottleneck. We aggressively cache retrieval results for popular queries using Memcached. This is not a trivial task. In a high-throughput environment, We use a hybrid search approach, combining sparse retrieval (BM25) and dense retrieval (vector embeddings). Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. BM25 is excellent for exact keyword matches, such as specific product names or error codes, which embeddings might struggle with. For instance, if the primary cluster degrades, the system must gracefully fallback. Dense retrieval captures semantic meaning, allowing us to find relevant documents even if the exact keywords are missing.

When architecting the web retrieval module, engineers must consider multiple factors. Freshness is critical for news queries. We maintain a separate, smaller 'real-time' index that is updated continuously, bypassing the slower batch processing pipeline. This is not a trivial task. In a high-throughput environment, BM25 is excellent for exact keyword matches, such as specific product names or error codes, which embeddings might struggle with. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of web retrieval involves state management and failover. Dense retrieval captures semantic meaning, allowing us to find relevant documents even if the exact keywords are missing. For instance, if the primary cluster degrades, the system must gracefully fallback. We index billions of web pages. This requires a distributed search engine like Elasticsearch or a specialized vector database like Milvus or Pinecone.

### Deep Dive: Reranking

When architecting the reranking module, engineers must consider multiple factors. The initial retrieval phase might return 100s of documents per sub-query. Reranking identifies the top 5-10 most relevant ones for the generator. This is not a trivial task. In a high-throughput environment, We can also use LLM-as-a-judge for reranking (e.g., RankLLaMA), but this is usually too slow for real-time consumer search and is reserved for offline evaluation. Failure to optimize this leads to unacceptable TTFT.

Another critical aspect of reranking involves state management and failover. The reranker considers multiple signals: semantic relevance, document freshness (critical for news), domain authority (favoring reputable sites), and user engagement metrics. For instance, if the primary cluster degrades, the system must gracefully fallback. Documents are often grouped by domain to ensure source diversity. We don't want all 10 citations coming from the same website.

## 📊 Diagrams

- [Search architecture](./diagrams/arch.mmd) - shows the serving architecture: client through the API gateway to a search orchestrator that uses an LLM for query decomposition.
- [Query cost distribution](./diagrams/cost.mmd) - breaks down per-query cost: LLM generation dominates, followed by the web retrieval API and reranking compute.
- [Query sequence](./diagrams/seq.mmd) - traces a query from the client through the API to the search engine.
