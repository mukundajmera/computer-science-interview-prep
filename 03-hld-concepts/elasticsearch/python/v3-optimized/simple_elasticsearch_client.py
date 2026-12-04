"""Interview-scale in-memory search client with ranked search over an inverted index."""

import re
from dataclasses import dataclass, field
from typing import Dict, List, Set

TITLE_WEIGHT = 2


@dataclass(frozen=True)
class Document:
    id: str
    title: str
    body: str
    tags: Set[str] = field(default_factory=set)


def tokenize(text: str) -> List[str]:
    """Lowercase words made of letters and digits."""
    return re.findall(r"[a-z0-9]+", text.lower())


class SimpleElasticsearchClient:
    def __init__(self) -> None:
        self._documents: List[Document] = []
        # term -> {position of the document: score that document earns for the term}
        self._postings: Dict[str, Dict[int, int]] = {}

    def index(self, document: Document) -> None:
        position = len(self._documents)
        self._documents.append(document)
        earned: Dict[str, int] = {}
        for word in tokenize(document.title):
            earned[word] = earned.get(word, 0) + TITLE_WEIGHT
        for word in tokenize(document.body):
            earned[word] = earned.get(word, 0) + 1
        for word, score in earned.items():
            self._postings.setdefault(word, {})[position] = score

    def search_text(self, query: str) -> List[Document]:
        needle = query.lower()
        return [
            document
            for document in self._documents
            if needle in document.title.lower() or needle in document.body.lower()
        ]

    def filter_by_tag(self, tag: str) -> List[Document]:
        return [document for document in self._documents if tag in document.tags]

    def document_frequency(self, term: str) -> int:
        """How many documents contain the word (0 if none)."""
        return len(self._postings.get(term.lower(), {}))

    def search_ranked(self, query: str) -> List[Document]:
        """Whole-word search, best match first, read from the inverted index.

        A document scores TITLE_WEIGHT for each time a query word appears in its title and 1 for each
        time it appears in its body. Repeated query words count once. Documents that score 0 are left
        out, and equal scores keep the order the documents were indexed in.
        """
        terms = []
        for term in tokenize(query):
            if term not in terms:
                terms.append(term)
        scores: Dict[int, int] = {}
        for term in terms:
            for position, score in self._postings.get(term, {}).items():
                scores[position] = scores.get(position, 0) + score
        ranked = sorted(scores.items(), key=lambda entry: (-entry[1], entry[0]))
        return [self._documents[position] for position, _ in ranked]


if __name__ == "__main__":
    client = SimpleElasticsearchClient()
    client.index(Document("1", "Design Search", "Elasticsearch basics", {"distributed", "search"}))
    client.index(Document("2", "Cache Guide", "Redis cache-aside pattern search", {"cache"}))
    print("search_ranked('search') ->", [document.id for document in client.search_ranked("search")])
    print("document_frequency('search') ->", client.document_frequency("search"))
