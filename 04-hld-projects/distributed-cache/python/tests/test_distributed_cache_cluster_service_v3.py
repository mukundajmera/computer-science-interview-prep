"""Tests for the v3-distributed cache cluster service contract.

The v3 track defines the DistributedCacheClusterService protocol, not a
concrete cluster. These tests pin the contract through a recording fake.
"""

import inspect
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


def test_protocol_declares_exactly_the_expected_surface():
    # Pins the protocol surface itself: adding or removing a member breaks
    # the contract these tests exercise.
    assert {name for name, value in vars(DistributedCacheClusterService).items()
            if callable(value) and not name.startswith("_")} == {
        "handle_node_failure", "promote_replica", "mitigate_hot_key"}


def test_protocol_signatures():
    # Pins the declared parameter lists of the v3 protocol methods.
    assert list(inspect.signature(
        DistributedCacheClusterService.handle_node_failure).parameters) == ["self", "node_id"]
    assert list(inspect.signature(
        DistributedCacheClusterService.promote_replica).parameters) == ["self", "key_range"]
    assert list(inspect.signature(
        DistributedCacheClusterService.mitigate_hot_key).parameters) == ["self", "key"]


def test_recording_fake_passes_arguments_through():
    # Documents call usage of the recording fake: arguments are stored
    # exactly as given (including empty strings).
    cluster = RecordingClusterService()
    cluster.handle_node_failure("")
    cluster.mitigate_hot_key("")
    assert cluster.failed_nodes == [""]
    assert cluster.mitigated_keys == [""]
