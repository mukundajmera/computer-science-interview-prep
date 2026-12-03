# Chunker–Metadata–Indexer - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies document types, chunking preservation (overlap vs boundaries), embedding dimensionality, and index query semantics. |
| Domain model quality | 20% | Clean separation of `Document`, `Chunk`, `ChunkingStrategy`, `MetadataExtractor`, and `IndexBackend`. |
| Pipeline correctness | 25% | Generates chunks with correct positional metadata, maintains robust overlapping logic, and extracts metadata fully before indexing. |
| Search and index | 25% | Implements accurate brute-force cosine similarity, separates index from chunking, and maintains consistent chunk-to-embedding mappings. |
| Extensibility and communication | 15% | Uses the Strategy pattern for chunking, allows pluggable index backends, and explains transitions from v1 in-memory to v3 production vector DBs. |

## Performance bands
- `1/5`: tightly coupled script that splits text and stores it directly into a list without abstractions or proper overlap logic.
- `3/5`: defines abstractions but leaks state between chunks, uses hard-coded metadata extraction, or struggles with cosine similarity correctness.
- `5/5`: stateless pipeline components, clean Strategy pattern for chunking, precise overlap character math, and O(k*d) deterministic index search.

### Worked example: overlap math

With a chunk size of 500 and an overlap of 50, the step between chunk starts is 450 characters, so a 10,000-character document yields ceil((10,000 - 500) / 450) + 1 = 23 chunks. A 1/5 answer cannot produce this number; a 3/5 answer produces it but cannot say what happens when overlap >= chunk size (the step goes to zero or negative and chunking loops forever); a 5/5 answer validates the configuration up front and states the invariant that consecutive chunks share exactly 50 characters.

Positions must be recorded as offsets into the original document, not into normalized text, or downstream highlighting and citation break.

### What separates the bands

- **1/5 to 3/5:** the jump is abstractions - a `ChunkingStrategy` interface, a separate `MetadataExtractor`, and an `IndexBackend` the chunker does not call directly.
- **3/5 to 5/5:** the jump is correctness under edge cases - stateless strategies safe for concurrent documents, metadata extracted before indexing, and deterministic results for identical queries.
- **Search and index:** a 5/5 answer keeps the chunk-to-embedding mapping consistent under re-indexing and explains why brute-force cosine similarity is acceptable at v1 scale and what changes at v3.
- **Communication:** strong candidates narrate the version path from the in-memory v1 index to a production vector database without claiming the v1 design already scales.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
