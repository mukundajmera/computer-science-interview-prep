"""Runnable demo for feature-store-architecture.md.

An in-memory feature store with the two layers the concept doc describes:
an offline store of time-versioned feature values and an online store
serving the latest materialized value, plus a point-in-time join that
guarantees no data leakage into training examples.
"""

from bisect import bisect_right
from typing import Any, Dict, List, Optional, Tuple


class FeatureStore:
    def __init__(self) -> None:
        # (entity_id, feature) -> sorted list of (timestamp, value)
        self.offline: Dict[Tuple[str, str], List[Tuple[int, Any]]] = {}
        # (entity_id, feature) -> (timestamp, value) latest materialized
        self.online: Dict[Tuple[str, str], Tuple[int, Any]] = {}

    def ingest(self, entity_id: str, feature: str, value: Any, timestamp: int) -> None:
        """Append a time-versioned value to the offline store."""
        key = (entity_id, feature)
        history = self.offline.setdefault(key, [])
        history.append((timestamp, value))
        history.sort(key=lambda pair: pair[0])

    def value_as_of(self, entity_id: str, feature: str, timestamp: int) -> Optional[Any]:
        """Latest value at or before `timestamp`; None if none exists yet."""
        history = self.offline.get((entity_id, feature), [])
        times = [ts for ts, _ in history]
        idx = bisect_right(times, timestamp) - 1
        return history[idx][1] if idx >= 0 else None

    def materialize(self, entity_id: str, feature: str, as_of: int) -> bool:
        """Copy the latest offline value at `as_of` into the online store."""
        value = self.value_as_of(entity_id, feature, as_of)
        if value is None:
            return False
        key = (entity_id, feature)
        current = self.online.get(key)
        if current is None or as_of >= current[0]:
            self.online[key] = (as_of, value)
        return True

    def get_online(self, entity_id: str, feature: str) -> Optional[Any]:
        """Low-latency serving read from the online store."""
        entry = self.online.get((entity_id, feature))
        return entry[1] if entry else None

    def point_in_time_join(self, events: List[Tuple[str, str, int]]) -> List[Optional[Any]]:
        """For (entity_id, feature, event_time) events, return the feature
        value as of each event time, never a future value."""
        return [self.value_as_of(entity, feature, ts) for entity, feature, ts in events]


def main() -> None:
    store = FeatureStore()
    # A user's clicks feature evolves over time.
    store.ingest("user-1", "clicks_7d", 5, timestamp=10)
    store.ingest("user-1", "clicks_7d", 12, timestamp=20)
    # Materialize the state at t=20 for real-time serving.
    store.materialize("user-1", "clicks_7d", as_of=20)
    print("online clicks_7d:", store.get_online("user-1", "clicks_7d"))
    # Training examples at t=15 and t=25 see only what was known then.
    events = [("user-1", "clicks_7d", 15), ("user-1", "clicks_7d", 25)]
    print("point-in-time join:", store.point_in_time_join(events))


if __name__ == "__main__":
    main()
