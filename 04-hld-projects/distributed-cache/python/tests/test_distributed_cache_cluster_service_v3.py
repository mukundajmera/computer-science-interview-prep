"""Tests for the v3-distributed cache cluster service contract.

The v3 track defines the DistributedCacheClusterService protocol, not a
concrete cluster. These tests pin the contract through a recording fake.
"""

import sys
import os

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-distributed')))

from distributed_cache_cluster_service import DistributedCacheClusterService


class RecordingClusterService(DistributedCacheClusterService):
    def __init__(self):
        self.failed_nodes = []
        self.promoted_ranges = []
        self.mitigated_keys = []

    def handle_node_failure(self, node_id: str) -> None:
        self.failed_nodes.append(node_id)

    def promote_replica(self, key_range: str) -> None:
        self.promoted_ranges.append(key_range)

    def mitigate_hot_key(self, key: str) -> None:
        self.mitigated_keys.append(key)


def test_handle_node_failure_records_the_node():
    cluster = RecordingClusterService()
    cluster.handle_node_failure("node-fail")
    assert cluster.failed_nodes == ["node-fail"]


def test_promote_replica_records_the_range():
    cluster = RecordingClusterService()
    cluster.promote_replica("100-200")
    assert cluster.promoted_ranges == ["100-200"]


def test_mitigate_hot_key_records_the_key():
    cluster = RecordingClusterService()
    cluster.mitigate_hot_key("hot_key_1")
    assert cluster.mitigated_keys == ["hot_key_1"]


def test_protocol_declares_the_full_surface():
    # Pinned as current behavior: the v3 protocol declares these members
    # (removing one from the protocol is a contract break).
    for name in ("handle_node_failure", "promote_replica", "mitigate_hot_key"):
        assert callable(getattr(DistributedCacheClusterService, name, None)), name


def test_empty_arguments_are_passed_through_unchecked():
    # Pinned as current behavior: the protocol does no validation, so empty
    # identifiers are recorded as-is.
    cluster = RecordingClusterService()
    cluster.handle_node_failure("")
    cluster.mitigate_hot_key("")
    assert cluster.failed_nodes == [""]
    assert cluster.mitigated_keys == [""]
