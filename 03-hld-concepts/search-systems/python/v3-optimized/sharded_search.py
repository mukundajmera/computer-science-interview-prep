import heapq
import math
import re
from collections import Counter
from typing import Dict, List, Set, Tuple


def tokenize(text: str) -> List[str]:
    text = text.lower()
    text = re.sub(r'[^a-z0-9\s]', '', text)
    return text.split()


class Shard:
    """One shard: a local inverted index. It never sees documents of other shards."""

    def __init__(self) -> None:
        self.index: Dict[str, Dict[int, int]] = {}
        self.doc_lengths: Dict[int, int] = {}

    def add(self, doc_id: int, tokens: List[str]) -> None:
        if doc_id in self.doc_lengths:
            self._remove(doc_id)
        self.doc_lengths[doc_id] = len(tokens)
        for term, count in Counter(tokens).items():
            self.index.setdefault(term, {})[doc_id] = count

    def _remove(self, doc_id: int) -> None:
        del self.doc_lengths[doc_id]
        for term in list(self.index):
            self.index[term].pop(doc_id, None)
            if not self.index[term]:
                del self.index[term]

    def doc_freq(self, terms: List[str]) -> Dict[str, int]:
        return {t: len(self.index.get(t, {})) for t in terms}

    def top_k(self, terms: List[str], operator: str, idf: Dict[str, float],
              k: int) -> List[Tuple[int, float]]:
        """Score local matches with the GLOBAL idf and return this shard's best k."""
        postings = [set(self.index.get(t, {})) for t in terms]
        if operator.upper() == 'AND':
            matching: Set[int] = set.intersection(*postings)
        else:
            matching = set.union(*postings)
        scored = []
        for doc_id in matching:
            length = self.doc_lengths[doc_id]
            score = sum(self.index.get(t, {}).get(doc_id, 0) / length * idf[t] for t in terms)
            if score > 0:
                scored.append((doc_id, score))
        return heapq.nsmallest(k, scored, key=lambda x: (-x[1], x[0]))


class ShardedSearch:
    """
    Inverted index search, v3: documents are spread over several shards and a
    query is answered by scatter-gather.

    THEORY.md describes the path: hash the doc ID to pick a shard, send the
    query to every shard, let each shard return its top results, merge them.
    Per-shard idf would rank the same document differently depending on which
    shard holds it, so the coordinator first collects each term's document
    frequency from every shard (a "DFS" round) and scores with global numbers.
    The result for any shard count equals the result for one shard.
    """

    def __init__(self, num_shards: int = 3):
        if num_shards < 1:
            raise ValueError("num_shards must be >= 1")
        self.shards = [Shard() for _ in range(num_shards)]

    def shard_for(self, doc_id: int) -> int:
        return doc_id % len(self.shards)

    def add_document(self, doc_id: int, text: str) -> None:
        self.shards[self.shard_for(doc_id)].add(doc_id, tokenize(text))

    def __len__(self) -> int:
        return sum(len(s.doc_lengths) for s in self.shards)

    def search(self, query: str, operator: str = 'OR', top_k: int = 10) -> List[Tuple[int, float]]:
        if top_k < 1:
            raise ValueError("top_k must be >= 1")
        terms = list(dict.fromkeys(tokenize(query)))
        if not terms:
            return []
        n_docs = len(self)
        # Phase 1 (DFS): global document frequency per term.
        df = {t: 0 for t in terms}
        for shard in self.shards:
            for term, count in shard.doc_freq(terms).items():
                df[term] += count
        idf = {t: (math.log((1 + n_docs) / (1 + df[t])) + 1.0) if df[t] else 0.0 for t in terms}
        # Phase 2: every shard returns its local top_k, the coordinator merges.
        partial: List[Tuple[int, float]] = []
        for shard in self.shards:
            partial.extend(shard.top_k(terms, operator, idf, top_k))
        return heapq.nsmallest(top_k, partial, key=lambda x: (-x[1], x[0]))
