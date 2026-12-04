import sys
import os
import inspect
from typing import List

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-distributed')))

from distributed_live_comments_stream_service import (
    DistributedIdempotencyStore,
    DistributedLiveCommentsStreamService,
)


def _params(fn):
    return list(inspect.signature(fn).parameters)


class FakeIdempotencyStore:
    def __init__(self):
        self.claimed = set()

    def claim(self, key: str, ttl_ms: int) -> bool:
        if key in self.claimed:
            return False
        self.claimed.add(key)
        return True


class FakeServiceV3:
    def __init__(self):
        self.region_views = {}
        self.idempotency = FakeIdempotencyStore()
        self.next_id = 1

    def create(self, owner_id: str, payload: str, region: str) -> str:
        obj_id = "obj%d" % self.next_id
        self.next_id += 1
        self.region_views.setdefault(region, {})[obj_id] = payload
        return obj_id

    def mutate_with_replay_token(self, object_id: str, mutation_payload: str,
                                 idempotency_key: str, replay_token: str) -> None:
        if not self.idempotency.claim(idempotency_key, 60000):
            return
        for view in self.region_views.values():
            if object_id in view:
                view[object_id] = view[object_id] + mutation_payload

    def read_region_view(self, region: str, limit: int) -> List[str]:
        return list(self.region_views.get(region, {}).values())[:limit]


def test_idempotency_store_contract_signature():
    # The v3 file declares Protocols only, so the contract surface is pinned
    # via inspect; behavior pins below apply to the reference fake.
    assert _params(DistributedIdempotencyStore.claim) == ["self", "key", "ttl_ms"]


def test_service_v3_contract_signatures():
    assert _params(DistributedLiveCommentsStreamService.create) == ["self", "owner_id", "payload", "region"]
    assert _params(DistributedLiveCommentsStreamService.mutate_with_replay_token) == [
        "self", "object_id", "mutation_payload", "idempotency_key", "replay_token"]
    assert _params(DistributedLiveCommentsStreamService.read_region_view) == ["self", "region", "limit"]


def test_reference_fake_round_trip():
    # A reference implementation driven through the contract: creates land in
    # their region's view, a fresh idempotency key updates the view, a replayed
    # key is dropped by the claim.
    service = FakeServiceV3()
    obj_id = service.create("user1", "Hello", "US-EAST")
    service.create("user2", "Bonjour", "EU-WEST")

    service.mutate_with_replay_token(obj_id, " - updated", "key-1", "token-1")
    service.mutate_with_replay_token(obj_id, " - updated", "key-1", "token-2")

    us_view = service.read_region_view("US-EAST", 10)
    assert us_view == ["Hello - updated"]
    assert len(service.read_region_view("EU-WEST", 10)) == 1


def test_read_region_view_of_empty_region_is_empty():
    service = FakeServiceV3()
    assert service.read_region_view("AP-SOUTH", 10) == []
