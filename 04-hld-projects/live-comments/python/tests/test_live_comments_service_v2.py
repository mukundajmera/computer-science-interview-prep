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
    upsert = inspect.signature(ProjectionStore.upsert_projection)
    assert _params(ProjectionStore.upsert_projection) == ["self", "object_id", "snapshot"]
    assert upsert.parameters["object_id"].annotation == str
    assert upsert.parameters["snapshot"].annotation == str
    assert upsert.return_annotation is None or upsert.return_annotation == type(None)

    recent = inspect.signature(ProjectionStore.recent)
    assert _params(ProjectionStore.recent) == ["self", "limit"]
    assert recent.parameters["limit"].annotation == int
    assert recent.return_annotation == List[str]


def test_service_v2_contract_signatures():
    create = inspect.signature(LiveCommentsStreamServiceV2.create)
    assert _params(LiveCommentsStreamServiceV2.create) == ["self", "owner_id", "payload"]
    assert create.parameters["owner_id"].annotation == str
    assert create.parameters["payload"].annotation == str
    assert create.return_annotation == str

    publish = inspect.signature(LiveCommentsStreamServiceV2.publish_mutation)
    assert _params(LiveCommentsStreamServiceV2.publish_mutation) == [
        "self", "object_id", "mutation_payload", "idempotency_key"]
    assert publish.parameters["object_id"].annotation == str
    assert publish.parameters["mutation_payload"].annotation == str
    assert publish.parameters["idempotency_key"].annotation == str
    assert publish.return_annotation is None or publish.return_annotation == type(None)

    read = inspect.signature(LiveCommentsStreamServiceV2.read_recent)
    assert _params(LiveCommentsStreamServiceV2.read_recent) == ["self", "limit"]
    assert read.parameters["limit"].annotation == int
    assert read.return_annotation == List[str]


def test_reference_fake_round_trip():
    # Exercises the in-file fake only (create projects a snapshot, a fresh
    # idempotency key updates it, a duplicate is dropped); the production-facing
    # pins are the signature assertions above.
    service = FakeServiceV2()
    obj_id = service.create("user1", "Hello")
    service.publish_mutation(obj_id, " (updated)", "key-1")
    service.publish_mutation(obj_id, " (updated)", "key-1")

    recent = service.read_recent(10)
    assert len(recent) == 2
    assert recent[-1] == "Hello (updated)"


def test_fake_read_recent_limit_beyond_size_returns_all():
    # Exercises the in-file fake only; the production-facing pins are the
    # signature assertions above.
    service = FakeServiceV2()
    service.create("user1", "a")
    service.create("user1", "b")

    recent = service.read_recent(10)
    assert recent == ["a", "b"]
