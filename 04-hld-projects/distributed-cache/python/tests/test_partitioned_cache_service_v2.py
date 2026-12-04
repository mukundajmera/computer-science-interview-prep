"""Tests for the v2-scaled partitioned cache service contracts.

The v2 track defines protocols (PartitionedCacheService, MembershipService)
and the frozen RingSnapshot value type, not a concrete cache. These tests pin
the contract through a recording fake and pin RingSnapshot's immutability.
"""

import sys
import os
from dataclasses import FrozenInstanceError

import pytest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-scaled')))

from partitioned_cache_service import (
    MembershipService,
    PartitionedCacheService,
    RingSnapshot,
)


class RecordingPartitionedCache(PartitionedCacheService):
    def __init__(self):
        self.replicated = []
        self.rebalanced = []

    def resolve_node_for_key(self, key: str) -> str:
        return "node-%d" % len(key)

    def replicate_write(self, key: str, value: str, ttl_seconds: int) -> None:
        self.replicated.append((key, value, ttl_seconds))

    def rebalance_range(self, token_range: str, target_node_id: str) -> None:
        self.rebalanced.append((token_range, target_node_id))


class StaticMembership(MembershipService):
    def __init__(self, snapshot):
        self._snapshot = snapshot

    def current_ring(self):
        return self._snapshot


def test_resolve_node_for_key_is_deterministic():
    cache = RecordingPartitionedCache()
    assert cache.resolve_node_for_key("key1") == "node-4"
    assert cache.resolve_node_for_key("key1") == "node-4"
    assert cache.resolve_node_for_key("longer-key") == "node-10"


def test_replicate_write_records_key_value_and_ttl():
    cache = RecordingPartitionedCache()
    cache.replicate_write("key2", "val2", 120)
    assert cache.replicated == [("key2", "val2", 120)]


def test_rebalance_range_records_range_and_target():
    cache = RecordingPartitionedCache()
    cache.rebalance_range("0-100", "node-2")
    assert cache.rebalanced == [("0-100", "node-2")]


def test_protocol_declares_the_full_surface():
    # Pinned as current behavior: the v2 protocols declare these members
    # (removing one from the protocol is a contract break).
    for name in ("resolve_node_for_key", "replicate_write", "rebalance_range"):
        assert callable(getattr(PartitionedCacheService, name, None)), name
    assert callable(getattr(MembershipService, "current_ring", None))


def test_ring_snapshot_is_frozen():
    # Pinned as current behavior: RingSnapshot is a frozen dataclass, so
    # membership views cannot be mutated in place.
    snapshot = RingSnapshot(version=7, serialized_assignments="n1:0-50")
    assert snapshot.version == 7
    assert snapshot.serialized_assignments == "n1:0-50"
    with pytest.raises(FrozenInstanceError):
        snapshot.version = 8
    membership = StaticMembership(snapshot)
    assert membership.current_ring() is snapshot
