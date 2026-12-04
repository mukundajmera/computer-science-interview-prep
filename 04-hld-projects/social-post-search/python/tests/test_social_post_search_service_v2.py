"""Contract pins for the v2-scaled track. The v2 folder holds only two Protocol
classes (no implementation), so these tests pin the declared surface. The
existing v1-only test_social_post_search.py is left as is."""
import inspect
import os
import sys
import typing

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-scaled'))

from social_post_search_service_v2 import SocialPostSearchServiceV2, ProjectionStore


def public_members(protocol):
    return sorted(
        name for name, value in vars(protocol).items()
        if callable(value) and not name.startswith('_'))


def parameters(func):
    return [name for name in inspect.signature(func).parameters if name != 'self']


def test_service_protocol_declares_exactly_three_operations():
    assert getattr(SocialPostSearchServiceV2, '_is_protocol', False) is True
    assert public_members(SocialPostSearchServiceV2) == ['create', 'publish_mutation', 'read_recent']


def test_service_operation_parameters_and_annotations():
    hints = typing.get_type_hints(SocialPostSearchServiceV2.create)
    assert parameters(SocialPostSearchServiceV2.create) == ['owner_id', 'payload']
    assert hints == {'owner_id': str, 'payload': str, 'return': str}

    hints = typing.get_type_hints(SocialPostSearchServiceV2.publish_mutation)
    assert parameters(SocialPostSearchServiceV2.publish_mutation) == [
        'object_id', 'mutation_payload', 'idempotency_key']
    assert hints == {
        'object_id': str, 'mutation_payload': str, 'idempotency_key': str,
        'return': type(None)}

    hints = typing.get_type_hints(SocialPostSearchServiceV2.read_recent)
    assert parameters(SocialPostSearchServiceV2.read_recent) == ['limit']
    assert hints == {'limit': int, 'return': typing.List[str]}


def test_projection_store_protocol_surface():
    assert getattr(ProjectionStore, '_is_protocol', False) is True
    assert public_members(ProjectionStore) == ['recent', 'upsert_projection']

    hints = typing.get_type_hints(ProjectionStore.upsert_projection)
    assert parameters(ProjectionStore.upsert_projection) == ['object_id', 'snapshot']
    assert hints == {'object_id': str, 'snapshot': str, 'return': type(None)}

    hints = typing.get_type_hints(ProjectionStore.recent)
    assert parameters(ProjectionStore.recent) == ['limit']
    assert hints == {'limit': int, 'return': typing.List[str]}


class FakeProjectionStore:
    """Fake defined in this test, not production code."""

    def __init__(self):
        self.snapshots = []

    def upsert_projection(self, object_id, snapshot):
        self.snapshots.insert(0, f"{object_id}:{snapshot}")

    def recent(self, limit):
        return self.snapshots[:limit]


class FakeService:
    """Fake defined in this test, not production code."""

    def __init__(self, store):
        self.store = store
        self.next_id = 1

    def create(self, owner_id, payload):
        object_id = str(self.next_id)
        self.next_id += 1
        self.store.upsert_projection(object_id, payload)
        return object_id

    def publish_mutation(self, object_id, mutation_payload, idempotency_key):
        self.store.upsert_projection(object_id, mutation_payload)

    def read_recent(self, limit):
        return self.store.recent(limit)


def test_fake_implementation_matches_protocol_signatures_and_round_trips():
    # Exercises fakes defined in this test: their method parameters follow the
    # Protocol's, and publish updates the projection readRecent returns.
    for protocol, fake in ((SocialPostSearchServiceV2, FakeService),
                           (ProjectionStore, FakeProjectionStore)):
        for name in public_members(protocol):
            assert parameters(getattr(fake, name)) == parameters(getattr(protocol, name))

    service = FakeService(FakeProjectionStore())
    object_id = service.create("seller", "lot-1")
    service.publish_mutation(object_id, "lot-1-updated", "key-1")

    assert service.read_recent(10) == ["1:lot-1-updated", "1:lot-1"]
    assert service.read_recent(1) == ["1:lot-1-updated"]
    assert service.read_recent(0) == []


def test_protocol_methods_are_plain_sync_methods_with_no_defaults():
    for protocol in (SocialPostSearchServiceV2, ProjectionStore):
        for name in public_members(protocol):
            func = getattr(protocol, name)
            assert not inspect.iscoroutinefunction(func), name
            for pname, param in inspect.signature(func).parameters.items():
                assert param.kind == inspect.Parameter.POSITIONAL_OR_KEYWORD, (name, pname)
                assert param.default is inspect.Parameter.empty, (name, pname)
