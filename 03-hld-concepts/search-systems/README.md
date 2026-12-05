# Search Systems

Search systems such as Elasticsearch index text into an inverted index so full-text queries do not scan every row. They rank results by relevance and scale out by splitting an index into shards. See [THEORY.md](THEORY.md) for the concepts and [INTERVIEW-QA.md](INTERVIEW-QA.md) for practice questions.

## Code versions

The inverted-index search engine in `java/` and `python/` has one folder per version, and each compiles and runs on its own. Tests live in `java/tests/` and `python/tests/`: v1 is `InvertedIndexSearchTest` / `test_inverted_index_search.py`, v2 is `InvertedIndexSearchV2Test` / `test_inverted_index_search_v2.py`, v3 is `ShardedSearchV3Test` / `test_sharded_search_v3.py`.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | Tokenizing, posting lists with term counts, TF-IDF ranking, and OR / AND queries. |
| v2 | `v2-extended` | BM25 scoring, chosen with `search(..., scoring)`: term frequency saturates and long documents are penalised against the average length. TF-IDF stays the default. |
| v3 | `v3-optimized` | `ShardedSearch`: documents are routed to shards by doc ID, each query is scattered to every shard, and the per-shard top results are merged. A first round collects document frequencies from all shards so scores use global idf and match a single index. |
