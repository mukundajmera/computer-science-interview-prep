"""v3-optimized search-autocomplete service.

Built on the merged v2-extended. Each improvement is one the project's own
docs call for, and each has dedicated tests:

1. Bounded memory for the analytics path (the spec's bounded-memory
   concern; PITFALLS.md #1's append-only analytics log must not grow
   without limit). v2's aggregator keeps an exact entry per DISTINCT
   query - in the all-time map and in every window bucket - so a spray of
   unique queries grows memory without bound. QueryAggregatorV3 replaces
   both with Space-Saving heavy-hitter summaries capped at
   max_tracked_queries entries each: counts for tracked queries are
   estimates with a recorded error (true count in [count - error,
   count]), the least-frequent entries are evicted beyond the cap, and
   evictions are counted (total_evictions, bucket_evictions). Within the
   cap every count is exact, so small deployments see v2 behavior
   unchanged.

2. Edge-style bounded prefix cache (FOLLOW-UPS.md #3: "Edge Caching
   (CDN): Cache popular prefixes at the edge", the 48,000 QPS bandwidth
   answer). get_blended_suggestions() results for non-personalized calls
   are cached per prefix in an LRU map bounded by max_cached_prefixes. A
   cached entry is served only while it is known-fresh: it is tagged with
   the trie version, the current window bucket, and the aggregator write
   version, so any trie rebuild, any window roll, or ANY new logged query
   conservatively invalidates it (the CDN purge-on-change analogue).
   Personalized calls (user_id set) bypass the cache entirely - they
   depend on private history. cache_hits/cache_misses are counted.

3. Adaptive two-level sharding for skewed prefixes (FOLLOW-UPS.md #2:
   "Handle uneven distribution by sharding on deeper prefixes or
   hashing"). PrefixShardRouterV3 keeps v2's first-character ranges, and
   on rebuild_all() any shard holding more than shard_split_threshold
   distinct queries is split by SECOND character: its aggregator counts,
   window buckets and user histories are redistributed to child shards,
   and routing resolves the longest matching rule (first char, then
   second char, with a catch-all child for short or non-letter second
   characters). Splits are sticky - a range that was once hot keeps its
   extra capacity, the way real systems keep a split; shard_splits is
   counted. With the threshold unset the router is byte-for-byte v2.

Thread safety matches v2: a single lock guards mutable service state, the
aggregator guards its own maps, and the cache is guarded by the service
lock.
"""

import bisect
import threading
import time
from collections import OrderedDict
from dataclasses import dataclass, field
from typing import Dict, Iterable, List, Optional, Set, Tuple


@dataclass
class TrieNode:
    """Parity copy of v2's trie node (precomputed top-k at every node)."""
    children: Dict[str, 'TrieNode'] = field(default_factory=dict)
    is_terminal: bool = False
    frequency: int = 0
    top_suggestions: List[Dict[str, int]] = field(default_factory=list)


class SpaceSavingSummary:
    """Bounded heavy-hitter counter (Space-Saving).

    Keeps at most `capacity` entries. A tracked query's count is an
    estimate: the true count lies in [count - error, count]. Beyond the
    cap the least-frequent entry (ties broken lexicographically, so the
    behavior is deterministic) is evicted and the new key inherits its
    count as the error bound. Under the cap every count is exact.
    """

    def __init__(self, capacity: int):
        if capacity < 1:
            raise ValueError("capacity must be >= 1")
        self.capacity = capacity
        self.counts: Dict[str, List[int]] = {}  # key -> [count, error]
        self.evictions = 0

    def _evict_min(self) -> int:
        min_key = min(self.counts,
                      key=lambda k: (self.counts[k][0], k))
        min_count = self.counts[min_key][0]
        del self.counts[min_key]
        self.evictions += 1
        return min_count

    def add(self, key: str) -> None:
        self.absorb(key, 1, 0)

    def absorb(self, key: str, count: int, error: int = 0) -> None:
        """Add `count` occurrences of `key` (with an inherited error)."""
        entry = self.counts.get(key)
        if entry is not None:
            entry[0] += count
            entry[1] += error
            return
        if len(self.counts) < self.capacity:
            self.counts[key] = [count, error]
            return
        min_count = self._evict_min()
        self.counts[key] = [min_count + count, min_count + error]

    def estimate(self, key: str) -> int:
        entry = self.counts.get(key)
        return entry[0] if entry is not None else 0

    def estimated_items(self) -> Dict[str, int]:
        return {key: value[0] for key, value in self.counts.items()}

    def entries(self) -> Iterable[Tuple[str, int, int]]:
        for key, (count, error) in self.counts.items():
            yield key, count, error

    def __len__(self) -> int:
        return len(self.counts)


class QueryAggregatorV3:
    """v2's all-time counts plus sliding trending window, but every map
    is a bounded Space-Saving summary (improvement #1): memory is flat in
    the number of distinct queries, heavy hitters survive, and evictions
    are counted. Inside the cap every count is exact (v2 behavior).
    """

    def __init__(self, bucket_seconds: int = 60, window_buckets: int = 5,
                 max_tracked_queries: int = 10000):
        self.bucket_seconds = bucket_seconds
        self.window_buckets = window_buckets
        self.max_tracked_queries = max_tracked_queries
        self.totals = SpaceSavingSummary(max_tracked_queries)
        self.buckets: Dict[int, SpaceSavingSummary] = {}
        self.write_version = 0  # bumped per accepted query (cache tags)
        self.lock = threading.Lock()

    def add_query(self, query: str, timestamp: Optional[float] = None) -> None:
        if not query or not query.strip():
            return
        clean_query = query.lower()
        ts = time.time() if timestamp is None else timestamp
        bucket = int(ts // self.bucket_seconds)
        with self.lock:
            self.totals.add(clean_query)
            summary = self.buckets.get(bucket)
            if summary is None:
                summary = SpaceSavingSummary(self.max_tracked_queries)
                self.buckets[bucket] = summary
            summary.add(clean_query)
            self.write_version += 1
            oldest = bucket - self.window_buckets + 1
            for index in [i for i in self.buckets if i < oldest]:
                del self.buckets[index]

    def get_aggregated_frequencies(self) -> Dict[str, int]:
        with self.lock:
            return self.totals.estimated_items()

    def get_trending_counts(self, timestamp: Optional[float] = None) -> Dict[str, int]:
        """Per-query estimated counts inside the current sliding window."""
        ts = time.time() if timestamp is None else timestamp
        current = int(ts // self.bucket_seconds)
        oldest = current - self.window_buckets + 1
        trending: Dict[str, int] = {}
        with self.lock:
            for index, summary in self.buckets.items():
                if oldest <= index <= current:
                    for query, count in summary.estimated_items().items():
                        trending[query] = trending.get(query, 0) + count
        return trending

    @property
    def total_evictions(self) -> int:
        return self.totals.evictions

    @property
    def bucket_evictions(self) -> int:
        with self.lock:
            return sum(summary.evictions for summary in self.buckets.values())


class SearchAutocompleteServiceV3:
    MAX_PREFIX_LENGTH = 50
    TOP_K = 5

    def __init__(self, profanity_blacklist: Optional[Set[str]] = None,
                 trending_weight: int = 50, personal_weight: int = 10,
                 max_user_queries: int = 1000,
                 bucket_seconds: int = 60, window_buckets: int = 5,
                 max_tracked_queries: int = 10000,
                 max_cached_prefixes: int = 1000):
        if max_cached_prefixes < 1:
            raise ValueError("max_cached_prefixes must be >= 1")
        self.root = TrieNode()
        self.profanity_blacklist = profanity_blacklist or set()
        self.aggregator = QueryAggregatorV3(
            bucket_seconds, window_buckets, max_tracked_queries)
        self.trending_weight = trending_weight
        self.personal_weight = personal_weight
        self.max_user_queries = max_user_queries
        self.max_cached_prefixes = max_cached_prefixes
        self.user_histories: Dict[str, Dict[str, int]] = {}
        # Improvement #2: edge cache state. Entries are tagged
        # (trie_version, bucket_index, aggregator write_version) and are
        # only served while all three still match.
        self.trie_version = 0
        self.prefix_cache: 'OrderedDict[str, Tuple[int, int, int, List[Tuple[str, int]]]]' = OrderedDict()
        self.cache_hits = 0
        self.cache_misses = 0
        self.cache_races_skipped = 0
        self.lock = threading.Lock()

    def add_query_log(self, query: str, timestamp: Optional[float] = None) -> None:
        if not query or not query.strip():
            return
        clean_query = query.lower()
        if self._is_profane(clean_query):
            return
        self.aggregator.add_query(clean_query, timestamp)

    def record_user_query(self, user_id: str, query: str,
                          timestamp: Optional[float] = None) -> None:
        """Log a query globally (batch + trending) and into user history."""
        self.add_query_log(query, timestamp)
        if not user_id or not query or not query.strip():
            return
        clean_query = query.lower()
        if self._is_profane(clean_query):
            return
        with self.lock:
            history = self.user_histories.setdefault(user_id, {})
            if clean_query in history:
                history[clean_query] += 1
            else:
                if len(history) >= self.max_user_queries:
                    oldest = next(iter(history))
                    del history[oldest]
                history[clean_query] = 1

    def _is_profane(self, query: str) -> bool:
        for word in query.split():
            if word in self.profanity_blacklist:
                return True
        return False

    def rebuild_trie(self) -> None:
        """Offline-style batch rebuild with an atomic root swap, as in v1."""
        new_root = TrieNode()
        current_counts = self.aggregator.get_aggregated_frequencies()

        for query, freq in current_counts.items():
            if self._is_profane(query):
                continue
            self._insert_query(new_root, query, freq)

        self._precompute_top_suggestions(new_root, "")

        with self.lock:
            self.root = new_root
            # Improvement #2: a new trie invalidates every cached blend.
            self.trie_version += 1
            self.prefix_cache.clear()

    def _insert_query(self, root: TrieNode, query: str, freq: int) -> None:
        curr = root
        for char in query:
            if char not in curr.children:
                curr.children[char] = TrieNode()
            curr = curr.children[char]
        curr.is_terminal = True
        curr.frequency = freq

    def _precompute_top_suggestions(self, node: TrieNode, prefix: str) -> List[Dict[str, int]]:
        all_suggestions = []

        if node.is_terminal:
            all_suggestions.append({"query": prefix, "frequency": node.frequency})

        for char, child_node in node.children.items():
            all_suggestions.extend(self._precompute_top_suggestions(child_node, prefix + char))

        # Sort by frequency descending, then lexicographically for tie-breaking
        all_suggestions.sort(key=lambda x: (-x["frequency"], x["query"]))

        node.top_suggestions = all_suggestions[:self.TOP_K]
        return node.top_suggestions

    def suggestions_scored(self, clean_prefix: str) -> List[Tuple[str, int]]:
        """Batch-only (query, frequency) pairs; the router merges these
        across split children for 1-character prefixes."""
        with self.lock:
            curr = self.root
            for char in clean_prefix:
                if char not in curr.children:
                    return []
                curr = curr.children[char]

            return [(s["query"], s["frequency"]) for s in curr.top_suggestions]

    def get_suggestions(self, prefix: str) -> List[str]:
        """Batch-only suggestions, identical in behavior to v1/v2."""
        if not prefix:
            return []

        clean_prefix = prefix.lower()
        if len(clean_prefix) > self.MAX_PREFIX_LENGTH:
            clean_prefix = clean_prefix[:self.MAX_PREFIX_LENGTH]

        return [query for query, _ in self.suggestions_scored(clean_prefix)]

    def get_blended_scored(self, prefix: str,
                           timestamp: Optional[float] = None,
                           user_id: Optional[str] = None) -> List[Tuple[str, int]]:
        """Scored variant of the blend: (query, blended score) pairs.
        The router merges these across split children for 1-character
        prefixes; caching is identical to get_blended_suggestions."""
        if not prefix:
            return []

        clean_prefix = prefix.lower()
        if len(clean_prefix) > self.MAX_PREFIX_LENGTH:
            clean_prefix = clean_prefix[:self.MAX_PREFIX_LENGTH]

        if user_id is None:
            ts = time.time() if timestamp is None else timestamp
            bucket = int(ts // self.aggregator.bucket_seconds)
            # Capture the freshness tag BEFORE computing: a write or
            # rebuild landing mid-compute must not be stored as fresh
            # (round-2 review fix - cache-aside store race).
            tag = (self.trie_version, bucket, self.aggregator.write_version)
            with self.lock:
                entry = self.prefix_cache.get(clean_prefix)
                if entry is not None and entry[:3] == tag:
                    self.prefix_cache.move_to_end(clean_prefix)
                    self.cache_hits += 1
                    return list(entry[3])
                self.cache_misses += 1
            scored = self._compute_blended(clean_prefix, timestamp, None)
            with self.lock:
                if (self.trie_version, bucket, self.aggregator.write_version) != tag:
                    # The state moved under the compute: cache nothing,
                    # the next read recomputes. Counted for observability.
                    self.cache_races_skipped += 1
                    return scored
                self.prefix_cache[clean_prefix] = (tag[0], tag[1], tag[2], list(scored))
                self.prefix_cache.move_to_end(clean_prefix)
                while len(self.prefix_cache) > self.max_cached_prefixes:
                    self.prefix_cache.popitem(last=False)
            return scored

        return self._compute_blended(clean_prefix, timestamp, user_id)

    def _compute_blended(self, clean_prefix: str,
                         timestamp: Optional[float],
                         user_id: Optional[str]) -> List[Tuple[str, int]]:
        """v2's blend, unchanged: trie candidates + trending + personal.
        Returns (query, blended score) pairs, top TOP_K."""
        candidates = {}
        with self.lock:
            curr = self.root
            for char in clean_prefix:
                if char not in curr.children:
                    curr = None
                    break
                curr = curr.children[char]
            if curr is not None:
                for suggestion in curr.top_suggestions:
                    candidates[suggestion["query"]] = suggestion["frequency"]

        totals = self.aggregator.get_aggregated_frequencies()
        trending = self.aggregator.get_trending_counts(timestamp)
        for query in trending:
            if query.startswith(clean_prefix) and query not in candidates \
                    and not self._is_profane(query):
                candidates[query] = totals.get(query, 0)

        personal = {}
        if user_id:
            with self.lock:
                personal = dict(self.user_histories.get(user_id, {}))
            for query in personal:
                if query.startswith(clean_prefix) and query not in candidates \
                        and not self._is_profane(query):
                    candidates[query] = totals.get(query, 0)

        scored = []
        for query, batch_freq in candidates.items():
            score = batch_freq \
                + self.trending_weight * trending.get(query, 0) \
                + self.personal_weight * personal.get(query, 0)
            scored.append((query, score))
        scored.sort(key=lambda x: (-x[1], x[0]))
        return scored[:self.TOP_K]

    def get_blended_suggestions(self, prefix: str,
                                timestamp: Optional[float] = None,
                                user_id: Optional[str] = None) -> List[str]:
        """Global Trie merged with the trending fast-path and user history,
        with improvement #2's edge cache on the non-personalized path.

        A cached result is served only while its (trie version, window
        bucket, aggregator write version) tag still matches, so a rebuild,
        a window roll, or any newly logged query forces a recompute - the
        cache absorbs read sprays of a popular prefix between writes, the
        exact 48k-QPS shape FOLLOW-UPS.md #3 describes.
        """
        return [query for query, _ in
                self.get_blended_scored(prefix, timestamp, user_id)]

    # -- test hooks ------------------------------------------------------------

    def cached_prefix_count(self) -> int:
        with self.lock:
            return len(self.prefix_cache)


class PrefixShardRouterV3:
    """v2's first-character prefix sharding plus improvement #3: adaptive
    second-character splits for hot ranges (FOLLOW-UPS.md #2's "uneven
    distribution" answer).

    On rebuild_all(), any range shard holding more than
    shard_split_threshold distinct queries is split by second character:
    its aggregator counts, window buckets and user histories are
    redistributed to freshly created child shards (same service config),
    the parent anchor is reset empty, and routing resolves first char then
    second char (a catch-all child takes single-character queries and
    non-letter second characters). Splits are sticky: a once-hot range
    keeps its capacity rather than flapping between rebuilds. With
    shard_split_threshold=None the router behaves exactly like v2.
    """

    DEFAULT_BOUNDARIES = ['a', 'd', 'g', 'j', 'm', 'p', 's', 'v', 'y']
    CATCH_ALL = ''

    def __init__(self, shard_boundaries: Optional[List[str]] = None,
                 profanity_blacklist: Optional[Set[str]] = None,
                 shard_split_threshold: Optional[int] = None,
                 **service_kwargs):
        if shard_split_threshold is not None and shard_split_threshold < 1:
            raise ValueError("shard_split_threshold must be >= 1")
        boundaries = shard_boundaries or self.DEFAULT_BOUNDARIES
        self.boundaries = sorted(boundaries)
        self.service_kwargs = dict(service_kwargs)
        self.profanity_blacklist = profanity_blacklist
        self.shards = [self._new_service() for _ in self.boundaries]
        self._split_children: Dict[int, Dict[str, SearchAutocompleteServiceV3]] = {}
        self.shard_splits = 0
        self.shard_split_threshold = shard_split_threshold

    def _new_service(self) -> SearchAutocompleteServiceV3:
        return SearchAutocompleteServiceV3(self.profanity_blacklist,
                                           **self.service_kwargs)

    def shard_index(self, prefix: str) -> Optional[int]:
        """Owning first-character range, exactly as v2 (None if empty)."""
        if not prefix:
            return None
        first = prefix.lower()[0]
        if not ('a' <= first <= 'z'):
            return len(self.boundaries) - 1  # catch-all shard
        return max(0, bisect.bisect_right(self.boundaries, first) - 1)

    @staticmethod
    def _second_char(query: str) -> str:
        if len(query) < 2:
            return PrefixShardRouterV3.CATCH_ALL
        second = query[1].lower()
        if not ('a' <= second <= 'z'):
            return PrefixShardRouterV3.CATCH_ALL
        return second

    def _leaf(self, prefix: str) -> Optional[SearchAutocompleteServiceV3]:
        """The service that actually serves this prefix (post-split)."""
        index = self.shard_index(prefix)
        if index is None:
            return None
        children = self._split_children.get(index)
        if children is None:
            return self.shards[index]
        child = children.get(self._second_char(prefix))
        if child is None:
            child = children[self.CATCH_ALL]
        return child

    def is_split(self, index: int) -> bool:
        return index in self._split_children

    def split_child_count(self, index: int) -> int:
        return len(self._split_children.get(index, {}))

    # -- write path --------------------------------------------------------------

    def add_query_log(self, query: str, timestamp: Optional[float] = None) -> None:
        leaf = self._leaf(query)
        if leaf is None:
            return
        leaf.add_query_log(query, timestamp)

    def record_user_query(self, user_id: str, query: str,
                          timestamp: Optional[float] = None) -> None:
        leaf = self._leaf(query)
        if leaf is None:
            return
        leaf.record_user_query(user_id, query, timestamp)

    # -- improvement #3: skew-driven splits --------------------------------------

    def _split_shard(self, index: int) -> None:
        """Redistribute a hot shard's state to second-character children."""
        parent = self.shards[index]
        children: Dict[str, SearchAutocompleteServiceV3] = {}

        def child_for(query: str) -> SearchAutocompleteServiceV3:
            key = self._second_char(query)
            if key not in children:
                children[key] = self._new_service()
            return children[key]

        # Aggregator: all-time totals, then every window bucket.
        for query, count, error in parent.aggregator.totals.entries():
            child_for(query).aggregator.totals.absorb(query, count, error)
        for bucket_index, summary in parent.aggregator.buckets.items():
            for query, count, error in summary.entries():
                child = child_for(query)
                child_bucket = child.aggregator.buckets.get(bucket_index)
                if child_bucket is None:
                    child_bucket = SpaceSavingSummary(
                        child.aggregator.max_tracked_queries)
                    child.aggregator.buckets[bucket_index] = child_bucket
                child_bucket.absorb(query, count, error)
        # User histories follow their queries.
        for user_id, history in parent.user_histories.items():
            for query, count in history.items():
                child_for(query).user_histories.setdefault(user_id, {})[query] = count

        if self.CATCH_ALL not in children:
            children[self.CATCH_ALL] = self._new_service()
        # The parent anchor is reset empty; children serve from now on.
        self.shards[index] = self._new_service()
        self._split_children[index] = children
        self.shard_splits += 1

    def rebuild_all(self) -> None:
        if self.shard_split_threshold is not None:
            for index in range(len(self.shards)):
                if self.is_split(index):
                    continue  # splits are sticky
                distinct = len(self.shards[index].aggregator.totals)
                if distinct > self.shard_split_threshold:
                    self._split_shard(index)
        for index, shard in enumerate(self.shards):
            if self.is_split(index):
                for child in self._split_children[index].values():
                    child.rebuild_trie()
            else:
                shard.rebuild_trie()

    # -- read path ---------------------------------------------------------------

    @staticmethod
    def _merge_scored(scored_lists: Iterable[List[Tuple[str, int]]],
                      k: int = SearchAutocompleteServiceV3.TOP_K) -> List[str]:
        """Scatter-gather merge for split ranges: union of every child's
        scored candidates, re-sorted by (-score, query), truncated to k.
        A query lives in exactly one child (its second character decides),
        so there are no duplicates to reconcile - the max guard is only
        defensive."""
        merged: Dict[str, int] = {}
        for pairs in scored_lists:
            for query, score in pairs:
                if query not in merged or merged[query] < score:
                    merged[query] = score
        ordered = sorted(merged.items(), key=lambda kv: (-kv[1], kv[0]))
        return [query for query, _ in ordered[:k]]

    def _split_children_for(self, prefix: str) -> Optional[Dict[str, SearchAutocompleteServiceV3]]:
        index = self.shard_index(prefix)
        if index is None:
            return None
        return self._split_children.get(index)

    def get_suggestions(self, prefix: str) -> List[str]:
        children = self._split_children_for(prefix)
        if children is not None and len(prefix) == 1:
            # Round-2 review fix: a 1-character prefix names the whole
            # range, not one second-character child - routing it to the
            # catch-all child alone would hide every sibling. Scatter to
            # all children and merge their scored candidates.
            clean = prefix.lower()
            return self._merge_scored(
                [child.suggestions_scored(clean) for child in children.values()])
        leaf = self._leaf(prefix)
        if leaf is None:
            return []
        return leaf.get_suggestions(prefix)

    def get_blended_suggestions(self, prefix: str,
                                timestamp: Optional[float] = None,
                                user_id: Optional[str] = None) -> List[str]:
        children = self._split_children_for(prefix)
        if children is not None and len(prefix) == 1:
            clean = prefix.lower()
            if len(clean) > SearchAutocompleteServiceV3.MAX_PREFIX_LENGTH:
                clean = clean[:SearchAutocompleteServiceV3.MAX_PREFIX_LENGTH]
            return self._merge_scored(
                [child.get_blended_scored(clean, timestamp, user_id)
                 for child in children.values()])
        leaf = self._leaf(prefix)
        if leaf is None:
            return []
        return leaf.get_blended_suggestions(prefix, timestamp, user_id)
