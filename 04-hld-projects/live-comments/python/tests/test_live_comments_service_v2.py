import sys
import os
import inspect
from typing import List

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-scaled')))

from live_comments_stream_service_v2 import LiveCommentsStreamServiceV2, ProjectionStore


def _params(fn):
    return list(inspect.signature(fn).parameters)


class FakeProjectionStore:
    def __init__(self):
        self.snapshots = []

    def upsert_projection(self, object_id: str, snapshot: str) -> None:
        self.snapshots.append(snapshot)

    def recent(self, limit: int) -> List[str]:
        return self.snapshots[-limit:] if limit > 0 and self.snapshots else []


class FakeServiceV2:
    def __init__(self):
        self.objects = {}
        self.store = FakeProjectionStore()
        self.seen_keys = set()
        self.next_id = 1

    def create(self, owner_id: str, payload: str) -> str:
        obj_id = "obj%d" % self.next_id
        self.next_id += 1
        self.objects[obj_id] = payload
        self.store.upsert_projection(obj_id, payload)
        return obj_id

    def publish_mutation(self, object_id: str, mutation_payload: str, idempotency_key: str) -> None:
        if idempotency_key in self.seen_keys:
            return
        self.seen_keys.add(idempotency_key)
        updated = self.objects[object_id] + mutation_payload
        self.objects[object_id] = updated
        self.store.upsert_projection(object_id, updated)

    def read_recent(self, limit: int) -> List[str]:
        return self.store.recent(limit)


def test_projection_store_contract_signatures():
    # The v2 file declares Protocols only, so the contract surface is pinned
    # via inspect; behavior pins below apply to the reference fake.
    assert _params(ProjectionStore.upsert_projection) == ["self", "object_id", "snapshot"]
    assert _params(ProjectionStore.recent) == ["self", "limit"]


def test_service_v2_contract_signatures():
    assert _params(LiveCommentsStreamServiceV2.create) == ["self", "owner_id", "payload"]
    assert _params(LiveCommentsStreamServiceV2.publish_mutation) == [
        "self", "object_id", "mutation_payload", "idempotency_key"]
    assert _params(LiveCommentsStreamServiceV2.read_recent) == ["self", "limit"]


def test_reference_fake_round_trip():
    # A reference implementation driven through the contract: create projects a
    # snapshot, a fresh idempotency key updates the projection, a duplicate is
    # dropped.
    service = FakeServiceV2()
    obj_id = service.create("user1", "Hello")
    service.publish_mutation(obj_id, " (updated)", "key-1")
    service.publish_mutation(obj_id, " (updated)", "key-1")

    recent = service.read_recent(10)
    assert len(recent) == 2
    assert recent[-1] == "Hello (updated)"


def test_read_recent_limit_beyond_size_returns_all():
    service = FakeServiceV2()
    service.create("user1", "a")
    service.create("user1", "b")

    recent = service.read_recent(10)
    assert recent == ["a", "b"]
