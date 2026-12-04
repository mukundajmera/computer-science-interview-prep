"""Interview-scale in-memory search client with filtering and ranked search."""

import re
from dataclasses import dataclass, field
from typing import List, Set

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

    def index(self, document: Document) -> None:
        self._documents.append(document)

    def search_text(self, query: str) -> List[Document]:
        needle = query.lower()
        return [
            document
            for document in self._documents
            if needle in document.title.lower() or needle in document.body.lower()
        ]

    def filter_by_tag(self, tag: str) -> List[Document]:
        return [document for document in self._documents if tag in document.tags]

    def search_ranked(self, query: str) -> List[Document]:
        """Whole-word search, best match first.

        A document scores TITLE_WEIGHT for each time a query word appears in its title and 1 for each
        time it appears in its body. Repeated query words count once. Documents that score 0 are left
        out, and equal scores keep the order the documents were indexed in.
        """
        terms = []
        for term in tokenize(query):
            if term not in terms:
                terms.append(term)
        scored = []
        for position, document in enumerate(self._documents):
            title_words = tokenize(document.title)
            body_words = tokenize(document.body)
            score = 0
            for term in terms:
                score += TITLE_WEIGHT * title_words.count(term) + body_words.count(term)
            if score > 0:
                scored.append((-score, position, document))
        scored.sort(key=lambda entry: (entry[0], entry[1]))
        return [entry[2] for entry in scored]


if __name__ == "__main__":
    client = SimpleElasticsearchClient()
    client.index(Document("1", "Design Search", "Elasticsearch basics", {"distributed", "search"}))
    client.index(Document("2", "Cache Guide", "Redis cache-aside pattern search", {"cache"}))
    print("search_ranked('search') ->", [document.id for document in client.search_ranked("search")])
