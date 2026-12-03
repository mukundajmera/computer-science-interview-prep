# Retriever–Ranker - Interview Scoring Rubric

## Scoring rubric
| Dimension | Weight | Strong signal |
|---|---:|---|
| Requirements clarity | 15% | Clarifies retrieval types (dense vector, sparse keyword/BM25), reciprocal rank fusion (RRF), cross-encoder re-ranking. |
| Domain model quality | 25% | Clean abstraction of `Retriever`, `Ranker`, `ScoredDocument`, and hybrid pipeline orchestrator. |
| Algorithmic correctness | 25% | Correct implementation of Reciprocal Rank Fusion ($1/(k + rank)$), deduplication by document ID, score normalization. |
| Performance & Scaling | 20% | Two-stage architecture: fast candidate retrieval ($K_1=50$) followed by compute-intensive re-ranking ($K_2=5$). |
| Extensibility & Tests | 15% | Strategy pattern for retrievers and rerankers, clean deterministic tests verifying ranking order, zero external dependencies. |

## Performance bands
- `1/5`: Single naive keyword or distance search without re-ranking or score combination.
- `3/5`: Implements both dense and sparse retrieval, but simple linear score addition without normalization or RRF.
- `5/5`: Clean two-stage hybrid retrieval with Reciprocal Rank Fusion, pluggable re-rankers, robust deduplication, comprehensive unit tests.

### Worked example: RRF math

With RRF constant k=60, a document ranked 2nd by the dense retriever and 5th by the sparse retriever scores 1/(60+2) + 1/(60+5) = 0.0161 + 0.0154 = 0.0315. A rival ranked 1st by dense but absent from the sparse list scores only 1/61 = 0.0164. Fusion rewards agreement across retrievers over one strong signal, and because only ranks enter the formula, no score calibration is needed. A 3/5 answer adds raw scores and lets the unbounded sparse score dominate the bounded cosine score; a 5/5 answer explains why ranks are robust when the two score scales are incompatible.

### What separates the bands

- **1/5 to 3/5:** the jump is two retrieval strategies behind a common `Retriever` interface, merged by document ID so duplicates collapse.
- **3/5 to 5/5:** the jump is principled fusion (RRF or min-max-normalized blending) plus a distinct re-ranking stage over the fused candidates.
- **Performance:** a 5/5 answer states the two-stage budget (K1=50 candidates, re-rank to K2=5) and uses heap selection instead of sorting the full corpus.
- **Testing:** strong answers construct stub retrievers with known rankings and assert the fused order deterministically, with no external services, and include a case where one retriever returns a document the other never saw at all.

## Common pitfalls
See [PITFALLS.md](./PITFALLS.md).

## Follow-up questions
See [FOLLOW-UPS.md](./FOLLOW-UPS.md).

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Design](./DESIGN.md)
