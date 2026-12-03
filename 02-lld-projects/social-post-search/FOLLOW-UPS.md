# Social Post Search - Follow-Up Questions

## Follow-up questions
1. How would `PostIngestionService` make repeated post-ingestion requests idempotent?
2. What token normalization belongs before writing to `InvertedIndex`?
3. How should `QueryPlanner` combine candidates for multi-keyword searches?
4. What deterministic tie-breaker should `SearchRankingService` use?
5. How do you remove stale index entries when a post is deleted or edited?

### Strong-answer outlines

**1. Idempotent repeated ingestion.** Outline: v3 stores idempotency key to timestamp and rejects a repeat inside a 60-second window (both languages); a later retry with the same key reprocesses. Note the check is get-then-put in both languages, so even Java's `ConcurrentHashMap` lets two threads both pass it. Trade-off: a longer window blocks legitimate re-ingests that reuse a key, a shorter one lets delayed duplicates through, and the in-memory map forgets every key on restart.

**2. Token normalization before the index write.** Outline: lowercase, the `\b\w+\b` word pattern, and the 15-word stop list, applied by one shared `Tokenizer` on the write and query paths in both languages, so a query for "The" can never match. Trade-off: stemming would merge "run" and "running" but adds a linguistic dependency; the current rule is exact-token only.

**3. Combining candidates for multi-keyword searches.** Outline: `QueryPlanner` splits the raw query on OR into groups, treats AND as a separator, intersects postings within a group, and unions across groups. Trade-off: this fixed precedence (AND tighter than OR) cannot express custom nesting like a OR (b AND c) versus (a OR b) AND c - that needs a real parser with parentheses.

**4. Deterministic tie-breaking.** Outline: v2/v3 sort by BM25 score descending, then post id ascending, in both languages, so repeated queries return identical orders. Trade-off: id order is stable but arbitrary; a recency tie-break needs a timestamp stored per posting.

**5. Removing stale entries on delete or edit.** Outline: Java v2's `indexPost` deletes any existing entry for the post id before re-indexing, and `deletePost` removes the document, its term frequencies, and every posting-list reference (Java v2 and v3 both pair `ConcurrentHashMap` maps with synchronized mutation methods). Trade-off: delete-then-reindex is simple and obviously correct; incremental token deltas save work but risk index drift.

## Variants and extensions
1. Hashtag and author filters.
2. Time-decay ranking.
3. Prefix or autocomplete search.
4. External search-store gateway behind the same interfaces.

## Interviewer probes to prepare
- "Why is an inverted index better than scanning posts?"
- "Which service owns ranking versus candidate retrieval?"
- "What changes when index writes become asynchronous?"

## Cross-links
- [Problem statement](./PROBLEM.md)
- [Approach](./APPROACH.md)
- [Common pitfalls](./PITFALLS.md)
