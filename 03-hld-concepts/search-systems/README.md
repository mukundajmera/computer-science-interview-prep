# Search Systems

Search systems such as Elasticsearch index text into an inverted index so full-text queries do not scan every row. They rank results by relevance and scale out by splitting an index into shards. See [THEORY.md](THEORY.md) for the concepts and [INTERVIEW-QA.md](INTERVIEW-QA.md) for practice questions.

## Code versions

The inverted-index search engine in `java/` and `python/` has one folder per version, and each compiles and runs on its own. Tests live in `java/tests/` and `python/tests/`: v1 is `InvertedIndexSearchTest` / `test_inverted_index_search.py`, v2 is `InvertedIndexSearchV2Test` / `test_inverted_index_search_v2.py`.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | Tokenizing, posting lists with term counts, TF-IDF ranking, and OR / AND queries. |
| v2 | `v2-extended` | BM25 scoring, chosen with `search(..., scoring)`: term frequency saturates and long documents are penalised against the average length. TF-IDF stays the default. |
