"""Contract pins for the v3-distributed track. The v3 folder holds only two
Protocol classes (no implementation), so these tests pin the declared surface.
The existing v1-only test_social_post_search.py is left as is."""
import inspect
import os
import sys
import typing

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v3-distributed'))

from distributed_social_post_search_service import (
    DistributedSocialPostSearchService, DistributedIdempotencyStore,
)


def public_members(protocol):
    return sorted(
        name for name, value in vars(protocol).items()
        if callable(value) and not name.startswith('_'))


def parameters(func):
    return [name for name in inspect.signature(func).parameters if name != 'self']


def test_service_protocol_declares_exactly_three_operations():
    assert getattr(DistributedSocialPostSearchService, '_is_protocol', False) is True
    assert public_members(DistributedSocialPostSearchService) == [
        'create', 'mutate_with_replay_token', 'read_region_view']


def test_service_operation_parameters_carry_region_and_replay_token():
    service = DistributedSocialPostSearchService

    assert parameters(service.create) == ['owner_id', 'payload', 'region']
    assert typing.get_type_hints(service.create) == {
        'owner_id': str, 'payload': str, 'region': str, 'return': str}

    assert parameters(service.mutate_with_replay_token) == [
        'object_id', 'mutation_payload', 'idempotency_key', 'replay_token']
    assert typing.get_type_hints(service.mutate_with_replay_token) == {
        'object_id': str, 'mutation_payload': str, 'idempotency_key': str,
        'replay_token': str, 'return': type(None)}

    assert parameters(service.read_region_view) == ['region', 'limit']
    assert typing.get_type_hints(service.read_region_view) == {
        'region': str, 'limit': int, 'return': typing.List[str]}


def test_idempotency_store_protocol_is_claim_with_ttl():
    store = DistributedIdempotencyStore

    assert getattr(store, '_is_protocol', False) is True
    assert public_members(store) == ['claim']
    assert parameters(store.claim) == ['key', 'ttl_ms']
    assert typing.get_type_hints(store.claim) == {'key': str, 'ttl_ms': int, 'return': bool}


class FakeIdempotencyStore:
    """Fake defined in this test, not production code."""

    def __init__(self):
        self.claimed = set()

    def claim(self, key, ttl_ms):
        if key in self.claimed:
            return False
        self.claimed.add(key)
        return True


class FakeService:
    """Fake defined in this test, not production code."""

    def __init__(self):
        self.regions = {}

    def create(self, owner_id, payload, region):
        self.regions.setdefault(region, []).append(payload)
        return str(len(self.regions[region]))

    def mutate_with_replay_token(self, object_id, mutation_payload, idempotency_key, replay_token):
        return None

    def read_region_view(self, region, limit):
        return self.regions.get(region, [])[:limit]


def test_fakes_match_protocol_parameters_and_keep_regions_separate():
    # Exercises fakes defined in this test: their method parameters follow the
    # Protocol's, the claim result lets an implementation apply a mutation once
    # per key, and region views stay separate.
    for protocol, fake in ((DistributedSocialPostSearchService, FakeService),
                           (DistributedIdempotencyStore, FakeIdempotencyStore)):
        for name in public_members(protocol):
            assert parameters(getattr(fake, name)) == parameters(getattr(protocol, name))

    store = FakeIdempotencyStore()
    assert store.claim("k1", 1000) is True
    assert store.claim("k1", 1000) is False
    assert store.claim("k2", 1000) is True

    service = FakeService()
    service.create("seller", "lot-eu", "eu")
    service.create("seller", "lot-us", "us")
    assert service.read_region_view("eu", 10) == ["lot-eu"]
    assert service.read_region_view("us", 10) == ["lot-us"]
    assert service.read_region_view("ap", 10) == []


def test_protocol_methods_are_plain_sync_methods_with_no_defaults():
    for protocol in (DistributedSocialPostSearchService, DistributedIdempotencyStore):
        for name in public_members(protocol):
            func = getattr(protocol, name)
            assert not inspect.iscoroutinefunction(func), name
            for pname, param in inspect.signature(func).parameters.items():
                assert param.kind == inspect.Parameter.POSITIONAL_OR_KEYWORD, (name, pname)
                assert param.default is inspect.Parameter.empty, (name, pname)
