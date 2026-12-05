import math
import re
from collections import defaultdict, Counter
from typing import Dict, List, Tuple

TFIDF = 'tfidf'
BM25 = 'bm25'


class InvertedIndexSearch:
    """
    Inverted index document engine, v2: adds BM25 relevance scoring.

    v1 ranks with TF-IDF, where term frequency grows linearly and a long
    document is only mildly penalised. THEORY.md names BM25 as the scoring
    Elasticsearch uses: term frequency saturates (diminishing returns) and a
    length norm penalises documents longer than the average. `search` takes a
    `scoring` argument, 'tfidf' (the v1 behaviour, the default) or 'bm25'.

    BM25 per term: idf * tf * (k1 + 1) / (tf + k1 * (1 - b + b * len / avg_len))
    with idf = ln(1 + (N - df + 0.5) / (df + 0.5)), tf the raw count in the
    document, k1 = 1.2 and b = 0.75 unless set in the constructor.
    """

    def __init__(self, k1: float = 1.2, b: float = 0.75):
        if k1 < 0:
            raise ValueError("k1 must be >= 0")
        if b < 0 or b > 1:
            raise ValueError("b must be between 0 and 1")
        self.k1 = k1
        self.b = b
        self.documents: Dict[int, str] = {}
        self.index: Dict[str, Dict[int, int]] = defaultdict(dict)
        self.doc_lengths: Dict[int, int] = {}

    def add_document(self, doc_id: int, text: str) -> None:
        """Analyzes text and adds it to the inverted index."""
        self.documents[doc_id] = text
        tokens = self._tokenize(text)
        self.doc_lengths[doc_id] = len(tokens)
        for term, count in Counter(tokens).items():
            self.index[term][doc_id] = count

    def _tokenize(self, text: str) -> List[str]:
        text = text.lower()
        text = re.sub(r'[^a-z0-9\s]', '', text)
        return text.split()

    def _tf(self, term: str, doc_id: int) -> float:
        count = self.index.get(term, {}).get(doc_id, 0)
        length = self.doc_lengths.get(doc_id, 0)
        if length == 0:
            return 0.0
        return count / length

    def _idf(self, term: str) -> float:
        n_docs = len(self.documents)
        df = len(self.index.get(term, {}))
        if df == 0 or n_docs == 0:
            return 0.0
        return math.log((1 + n_docs) / (1 + df)) + 1.0

    def _avg_length(self) -> float:
        if not self.doc_lengths:
            return 0.0
        return sum(self.doc_lengths.values()) / len(self.doc_lengths)

    def _bm25_idf(self, term: str) -> float:
        n_docs = len(self.documents)
        df = len(self.index.get(term, {}))
        return math.log(1 + (n_docs - df + 0.5) / (df + 0.5))

    def _bm25(self, term: str, doc_id: int) -> float:
        count = self.index.get(term, {}).get(doc_id, 0)
        if count == 0:
            return 0.0
        avg = self._avg_length()
        length = self.doc_lengths[doc_id]
        norm = 1 - self.b + self.b * (length / avg)
        return self._bm25_idf(term) * count * (self.k1 + 1) / (count + self.k1 * norm)

    def search(self, query: str, operator: str = 'OR',
               scoring: str = TFIDF) -> List[Tuple[int, float]]:
        """Returns (doc_id, score) sorted by score descending, then doc_id."""
        if scoring not in (TFIDF, BM25):
            raise ValueError("scoring must be 'tfidf' or 'bm25'")
        tokens = self._tokenize(query)
        if not tokens:
            return []

        if operator.upper() == 'AND':
            matching = set(self.index.get(tokens[0], {}).keys())
            for token in tokens[1:]:
                matching.intersection_update(self.index.get(token, {}).keys())
        else:
            matching = set()
            for token in tokens:
                matching.update(self.index.get(token, {}).keys())

        scores: Dict[int, float] = {}
        for doc_id in matching:
            score = 0.0
            for token in tokens:
                if scoring == BM25:
                    score += self._bm25(token, doc_id)
                else:
                    score += self._tf(token, doc_id) * self._idf(token)
            if score > 0:
                scores[doc_id] = score
        return sorted(scores.items(), key=lambda x: (-x[1], x[0]))
