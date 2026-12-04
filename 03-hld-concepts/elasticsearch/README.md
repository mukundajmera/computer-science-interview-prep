# Elasticsearch

Elasticsearch is a distributed search engine that splits an index into shards and answers full-text queries from an inverted index. This unit pairs the theory with a small in-memory search client in Java and Python that shows text search, tag filters, ranked search and an inverted index.

## 📚 Read in this order

- [THEORY.md](./THEORY.md): documents, shards, the inverted index and relevance.
- [INTERVIEW-QA.md](./INTERVIEW-QA.md): interview questions with short answers.
- [Indexing write path](./diagrams/indexing-write-path.mmd): how a document reaches its shard.
- [Search scatter-gather](./diagrams/search-scatter-gather.mmd): how a query fans out and merges.

## 🧪 Code versions

Each version folder compiles and runs on its own, in `java/` and in `python/`. Tests for v2 and v3 are named `SimpleElasticsearchClientV2Test` and `SimpleElasticsearchClientV3Test` in Java, and `test_simple_elasticsearch_client_v2.py` and `test_simple_elasticsearch_client_v3.py` in Python.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-simple` | A client that indexes documents, finds them by a substring in the title or body, and filters them by tag. |
| v2 | `v2-extended` | Ranked whole-word search: `search_ranked` (`searchRanked` in Java) scores a document 2 for each query word in its title and 1 for each in its body, drops documents that score 0, and keeps index order for ties. |
| v3 | `v3-optimized` | The same ranked search read from an inverted index built when a document is indexed, so a query touches only the documents that contain its words. `document_frequency` (`documentFrequency` in Java) reports how many documents contain a word. |
