"""Social post search v1: public boundary plus the in-memory core.

A write path maintaining an inverted index, whitespace query parsing with
AND semantics, TF-IDF ranking, and index refresh on edit/delete. Behaves
exactly like the Java v1.

Boundary mapping (public interface names kept): create(owner_id, payload)
publishes a post with text payload; get_by_id(id) returns the post
summary; mutate(id, payload, key) replaces the post's text and refreshes
the index, idempotent per key.
"""
import math
import re
import threading
import time
import uuid
from dataclasses import dataclass
from datetime import datetime
from typing import Callable, Dict, List, Optional, Protocol, Set


class SocialPostSearchService(Protocol):
    """Social Post Search System - v1 service boundary."""

    def create(self, owner_id: str, payload: str) -> str: ...
    def get_by_id(self, object_id: str) -> Optional[str]: ...
    def mutate(self, object_id: str, mutation_payload: str, idempotency_key: str) -> None: ...


@dataclass
class Post:
    """An indexed social post."""
    post_id: str
    author_id: str
    text: str
    created_at: datetime

    def summary(self) -> str:
        return f"Post{{{self.post_id}, by {self.author_id}, {len(self.text)} chars}}"


@dataclass
class PostHit:
    """One search result: the post plus its relevance score."""
    post: Post
    score: float


_TOKEN_RE = re.compile(r"[^a-z0-9]+")


def _tokenize(text: str) -> List[str]:
    return [t for t in _TOKEN_RE.split(text.lower()) if t]


class InMemorySocialPostSearchService:
    """In-memory v1 core for social post search.

    Semantics (same as the Java v1):
    - Tokenization: lowercase, split on non-alphanumeric runs.
    - A query's terms are ANDed: a hit must contain every term.
    - Score: sum over terms of tf(term, post) * idf(term), where
      idf = ln((1 + total_posts) / (1 + posting_count)) + 1; ties break by
      recency (newer first), then post id.
    - Refresh: editing a post removes its old postings and re-indexes the
      new text; deleting removes all of its postings.
    """

    def __init__(self, clock_ms: Optional[Callable[[], float]] = None) -> None:
        self._clock_ms = clock_ms or (lambda: time.time() * 1000.0)
        self._posts: Dict[str, Post] = {}
        self._inverted_index: Dict[str, Set[str]] = {}
        self._applied_mutations: Set[str] = set()
        self._lock = threading.RLock()  # reentrant: mutate -> edit_post

    # --- write path -------------------------------------------------------------
    def publish_post(self, author_id: str, text: str) -> Post:
        with self._lock:
            post = Post(post_id=str(uuid.uuid4()), author_id=author_id, text=text,
                        created_at=datetime.fromtimestamp(self._clock_ms() / 1000.0))
            self._posts[post.post_id] = post
            self._index(post)
            return post

    def _index(self, post: Post) -> None:
        for term in set(_tokenize(post.text)):
            self._inverted_index.setdefault(term, set()).add(post.post_id)

    def _remove_postings(self, post: Post, text: str) -> None:
        for term in set(_tokenize(text)):
            ids = self._inverted_index.get(term)
            if ids is not None:
                ids.discard(post.post_id)
                if not ids:
                    del self._inverted_index[term]

    def edit_post(self, post_id: str, new_text: str) -> Optional[Post]:
        """Index refresh: drop the post's old postings, re-index the new text."""
        with self._lock:
            post = self._posts.get(post_id)
            if post is None:
                return None
            old_text = post.text
            post.text = new_text
            self._remove_postings(post, old_text)
            self._index(post)
            return post

    def delete_post(self, post_id: str) -> bool:
        with self._lock:
            post = self._posts.pop(post_id, None)
            if post is None:
                return False
            self._remove_postings(post, post.text)
            return True

    # --- query path -------------------------------------------------------------
    def search(self, query: str, limit: int) -> List[PostHit]:
        """Parse the query into lowercase terms (AND semantics) and rank matches."""
        terms = _tokenize(query)
        if not terms or limit <= 0:
            return []
        with self._lock:
            candidate_ids: Optional[Set[str]] = None
            for term in terms:
                ids = self._inverted_index.get(term, set())
                candidate_ids = set(ids) if candidate_ids is None else candidate_ids & ids
            if not candidate_ids:
                return []
            total_posts = len(self._posts)
            hits: List[PostHit] = []
            for post_id in candidate_ids:
                post = self._posts.get(post_id)
                if post is None:
                    continue
                doc_tokens = _tokenize(post.text)
                score = 0.0
                for term in terms:
                    tf = doc_tokens.count(term)
                    df = len(self._inverted_index.get(term, set()))
                    score += tf * (math.log((1.0 + total_posts) / (1.0 + df)) + 1.0)
                hits.append(PostHit(post, score))
            hits.sort(key=lambda h: (-h.score, -h.post.created_at.timestamp(), h.post.post_id))
            return hits[:limit]

    # --- SocialPostSearchService boundary ----------------------------------------
    def create(self, owner_id: str, payload: str) -> str:
        return self.publish_post(owner_id, payload).post_id

    def get_by_id(self, object_id: str) -> Optional[str]:
        with self._lock:
            post = self._posts.get(object_id)
            return None if post is None else post.summary()

    def mutate(self, object_id: str, mutation_payload: str, idempotency_key: str) -> None:
        """Replace a post's text (refreshing the index) once per idempotency key."""
        with self._lock:
            if idempotency_key in self._applied_mutations:
                return
            self.edit_post(object_id, mutation_payload)
            self._applied_mutations.add(idempotency_key)
