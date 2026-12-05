"""
Recommendation System with Feature Store - v2-extended: online freshness.

v2 adds ONE capability over v1: a freshness limit on online reads.
DESIGN 2.3 gives streaming features a seconds-to-milliseconds update
cadence, but v1 serves the latest online value however old it is, so a
stalled stream keeps feeding the ranker an old count. In v2 the store
has a time-to-live per category (streaming 300 seconds, batch 86400
seconds by default). get_online_fresh(entity, feature, now) returns
None for a value older than its limit, and the service passes ``now``
so the ranker sees a missing value instead of a stale one. A value
exactly at its limit is still fresh. Known limits: one limit per
category rather than per feature, and the offline log and AS OF joins
are unchanged. Everything else is v1 as it was.

The smallest in-memory version of the system in DESIGN.md:

    events -> stream processing -> online feature store
    events -> batch logs       -> offline feature store
    request -> retrieval (two-tower stub) -> online features
            -> ranker (DLRM stub) -> LLM reranker stub -> top-N

The feature-store semantics the design calls out are all executable:
one shared feature computation for both paths (the training-serving
skew guard, 2.1), point-in-time (AS OF) joins against the offline logs
so training rows never see the future (2.2), and freshness categories
(2.3: batch vs streaming features).

Every model call (two-tower retrieval, DLRM ranker, LLM reranker) sits
behind a small interface and the bundled implementations are
deterministic fakes: no network, no provider SDK, standard library
only, Python 3.8-safe. The fakes make no quality claims; they exist so
ingestion, freshness, point-in-time correctness and the
retrieve-rank-rerank flow are testable offline. Nothing here serves a
real recommendation model.
"""

import zlib
from abc import ABC, abstractmethod
from dataclasses import dataclass, field
from typing import Any, Dict, List, Optional, Tuple


def _stable_hash(text: str) -> int:
    """Process-stable hash (Python's hash() is salted per process)."""
    return zlib.crc32(text.encode("utf-8"))

# Freshness categories (DESIGN 2.3).
BATCH = "batch"        # daily/hourly, offline + online
STREAMING = "streaming"  # seconds/ms, online only

DEFAULT_STREAMING_TTL = 300.0   # seconds a streaming value may be served
DEFAULT_BATCH_TTL = 86400.0     # seconds a batch value may be served


class FeatureStoreError(Exception):
    """A feature-store failure."""


@dataclass(frozen=True)
class Event:
    """One user interaction event."""
    user_id: str
    item_id: str
    kind: str          # click, view, purchase
    ts: float


@dataclass
class FeatureValue:
    """One materialized feature value with its valid-from timestamp."""
    entity_id: str
    feature: str
    value: float
    ts: float
    category: str


class RollingWindowCounter:
    """
    The ONE rolling-window-count computation, shared by the streaming
    and batch paths so training and serving cannot skew (DESIGN 2.1).
    """

    def __init__(self, window_seconds: float):
        if window_seconds <= 0:
            raise ValueError("window_seconds must be positive")
        self.window_seconds = window_seconds

    def compute(self, events: List[Event], as_of: float) -> float:
        """Counts events in (as_of - window, as_of]."""
        start = as_of - self.window_seconds
        return float(sum(1 for event in events if start < event.ts <= as_of))


class FeatureStore:
    """
    Online + offline feature storage.

    Online: latest value per (entity, feature). Offline: append-only
    timestamped logs supporting AS OF (point-in-time) joins: a join at
    time T only sees values with ts <= T, never the future (DESIGN 2.2).
    """

    def __init__(self, streaming_ttl: float = DEFAULT_STREAMING_TTL,
                 batch_ttl: float = DEFAULT_BATCH_TTL) -> None:
        if streaming_ttl <= 0 or batch_ttl <= 0:
            raise ValueError("ttl values must be positive")
        self._ttl = {STREAMING: streaming_ttl, BATCH: batch_ttl}
        self.stale_reads = 0
        self._online: Dict[Tuple[str, str], FeatureValue] = {}
        self._offline_log: List[FeatureValue] = []

    # --- write paths --------------------------------------------------------

    def materialize_online(self, value: FeatureValue) -> None:
        """Streaming/batch update of the online store (latest wins)."""
        key = (value.entity_id, value.feature)
        current = self._online.get(key)
        if current is None or value.ts >= current.ts:
            self._online[key] = value

    def log_offline(self, value: FeatureValue) -> None:
        """Appends to the immutable offline feature log."""
        self._offline_log.append(value)

    # --- read paths ---------------------------------------------------------

    def get_online(self, entity_id: str, feature: str) -> Optional[FeatureValue]:
        return self._online.get((entity_id, feature))

    def get_online_fresh(self, entity_id: str, feature: str,
                         now: float) -> Optional[FeatureValue]:
        """
        Latest online value, or None when it is older than its category
        limit at ``now`` (counted in ``stale_reads``). Age equal to the
        limit is fresh. A value stamped after ``now`` has negative age
        and is fresh.
        """
        value = self._online.get((entity_id, feature))
        if value is None:
            return None
        if now - value.ts > self._ttl[value.category]:
            self.stale_reads += 1
            return None
        return value

    def point_in_time_join(self, entity_id: str, feature: str,
                           as_of: float) -> Optional[FeatureValue]:
        """
        AS OF join: the latest logged value valid at ``as_of``. Returns
        None when nothing was logged yet, never a future value.
        """
        best: Optional[FeatureValue] = None
        for value in self._offline_log:
            if value.entity_id == entity_id and value.feature == feature \
                    and value.ts <= as_of:
                if best is None or value.ts > best.ts:
                    best = value
        return best

    def training_row(self, entity_id: str, features: List[str],
                     as_of: float) -> Dict[str, Optional[float]]:
        """One training row: point-in-time values for the given features."""
        return {
            feature: (self.point_in_time_join(entity_id, feature, as_of).value
                      if self.point_in_time_join(entity_id, feature, as_of) is not None
                      else None)
            for feature in features
        }


class StreamProcessor:
    """
    Fake Flink: consumes events one at a time, computes the shared
    rolling-window feature, updates the online store and appends to the
    offline log (so both paths see identical values).
    """

    def __init__(self, store: FeatureStore, counter: RollingWindowCounter,
                 feature_name: str = "user_events_1h"):
        self._store = store
        self._counter = counter
        self._feature = feature_name
        self._history: Dict[str, List[Event]] = {}

    def process(self, event: Event) -> FeatureValue:
        history = self._history.setdefault(event.user_id, [])
        history.append(event)
        value = FeatureValue(entity_id=event.user_id, feature=self._feature,
                             value=self._counter.compute(history, event.ts),
                             ts=event.ts, category=STREAMING)
        self._store.materialize_online(value)
        self._store.log_offline(value)
        return value


class BatchProcessor:
    """
    Fake Spark: recomputes the same rolling-window feature from the raw
    event log for a set of timestamps (daily/hourly cadence). Uses the
    SAME RollingWindowCounter as the streaming path, so no skew.
    """

    def __init__(self, store: FeatureStore, counter: RollingWindowCounter,
                 feature_name: str = "user_events_1h"):
        self._store = store
        self._counter = counter
        self._feature = feature_name

    def backfill(self, events: List[Event], timestamps: List[float]) -> List[FeatureValue]:
        values = []
        by_user: Dict[str, List[Event]] = {}
        for event in events:
            by_user.setdefault(event.user_id, []).append(event)
        for user_id, user_events in by_user.items():
            for ts in sorted(timestamps):
                value = FeatureValue(entity_id=user_id, feature=self._feature,
                                     value=self._counter.compute(user_events, ts),
                                     ts=ts, category=BATCH)
                self._store.materialize_online(value)
                self._store.log_offline(value)
                values.append(value)
        return values


# --- Model-call interfaces (fakes are deterministic, offline) -----------------


@dataclass
class Item:
    """One recommendable item."""
    id: str
    text: str
    metadata: Dict[str, Any] = field(default_factory=dict)


class CandidateRetriever(ABC):
    """Two-tower retrieval interface."""

    @abstractmethod
    def retrieve(self, user_id: str, top_k: int) -> List[Item]:
        """Returns up to top_k coarse candidates."""


class RankerModel(ABC):
    """DLRM ranker interface."""

    @abstractmethod
    def score(self, user_features: Dict[str, Optional[float]], item: Item) -> float:
        """Scores one candidate with the user's online features."""


class LlmReranker(ABC):
    """LLM reranker interface."""

    @abstractmethod
    def rerank(self, user_id: str, items: List[Item]) -> List[Item]:
        """Reorders the shortlist."""


class FakeCandidateRetriever(CandidateRetriever):
    """Fake two-tower: deterministic catalog rotation per user."""

    def __init__(self, catalog: List[Item]):
        if not catalog:
            raise ValueError("catalog cannot be empty")
        self._catalog = list(catalog)

    def retrieve(self, user_id: str, top_k: int) -> List[Item]:
        if top_k <= 0:
            raise ValueError("top_k must be positive")
        offset = _stable_hash(user_id) % len(self._catalog)
        rotated = self._catalog[offset:] + self._catalog[:offset]
        return rotated[:top_k]


class FakeRankerModel(RankerModel):
    """Fake DLRM: activity-weighted deterministic scoring."""

    def score(self, user_features: Dict[str, Optional[float]], item: Item) -> float:
        activity = 0.0
        for value in user_features.values():
            if value is not None:
                activity += value
        # Stable per-item base so ranking is deterministic.
        base = (_stable_hash(item.id) % 100) / 100.0
        return base + activity


class FakeLlmReranker(LlmReranker):
    """Fake LLM reranker: alphabetical reorder (deterministic)."""

    def rerank(self, user_id: str, items: List[Item]) -> List[Item]:
        return sorted(items, key=lambda item: item.id)


class RecommendationService:
    """
    The inference path (DESIGN section 1): retrieve coarse candidates,
    fetch the user's online features, rank, rerank the shortlist.
    """

    def __init__(self, store: FeatureStore, retriever: CandidateRetriever,
                 ranker: RankerModel, reranker: LlmReranker,
                 candidate_count: int = 20, shortlist_size: int = 10):
        if candidate_count <= 0 or shortlist_size <= 0:
            raise ValueError("candidate_count and shortlist_size must be positive")
        if shortlist_size > candidate_count:
            raise ValueError("shortlist cannot exceed the candidate count")
        self._store = store
        self._retriever = retriever
        self._ranker = ranker
        self._reranker = reranker
        self._candidate_count = candidate_count
        self._shortlist_size = shortlist_size
        self._feature_names: List[str] = []

    def track_feature(self, feature_name: str) -> None:
        self._feature_names.append(feature_name)

    def recommend(self, user_id: str, now: Optional[float] = None) -> List[Item]:
        """With ``now`` set, stale online features are served as missing."""
        if not user_id:
            raise ValueError("user_id is required")
        candidates = self._retriever.retrieve(user_id, self._candidate_count)
        features: Dict[str, Optional[float]] = {}
        for name in self._feature_names:
            if now is None:
                found = self._store.get_online(user_id, name)
            else:
                found = self._store.get_online_fresh(user_id, name, now)
            features[name] = found.value if found is not None else None
        scored = sorted(candidates,
                        key=lambda item: (-self._ranker.score(features, item), item.id))
        shortlist = scored[:self._shortlist_size]
        return self._reranker.rerank(user_id, shortlist)
