"""
Tests for the v3 DynamicServiceRegistry: TTL-based deregistration, renewal,
expiration events and sticky discovery.

The module reads time.time() for TTL arithmetic, so tests swap the module's
``time`` for a fake clock. Expiry is driven synchronously through _cleanup();
the background thread never starts. Registration prints are ignored.
"""

import importlib.util
import os
import types

import pytest

_HERE = os.path.dirname(os.path.abspath(__file__))
_spec = importlib.util.spec_from_file_location(
    'dynamic_registry_v3',
    os.path.join(_HERE, '..', 'v3-production', 'dynamic_registry.py'))
dynamic_registry_v3 = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(dynamic_registry_v3)

DynamicServiceRegistry = dynamic_registry_v3.DynamicServiceRegistry
EventType = dynamic_registry_v3.EventType


class FakeClock:
    """Controllable replacement for the time module (seconds)."""

    def __init__(self, start=1000.0):
        self.now = start

    def time(self):
        return self.now

    def advance(self, seconds):
        self.now += seconds


@pytest.fixture
def registry_and_clock():
    clock = FakeClock()
    real_time = dynamic_registry_v3.time
    dynamic_registry_v3.time = types.SimpleNamespace(time=clock.time)
    registry = DynamicServiceRegistry(default_ttl_seconds=5)
    yield registry, clock
    dynamic_registry_v3.time = real_time


def _ids(instances):
    return {i.id for i in instances}


def test_register_assigns_an_id_and_discovers_the_instance(registry_and_clock):
    registry, _ = registry_and_clock
    instance_id = registry.register("api", "10.0.0.1", 8080, {"region": "us-east"})
    assert isinstance(instance_id, str) and len(instance_id) == 8
    found = registry.discover("api")
    assert _ids(found) == {instance_id}
    assert found[0].host == "10.0.0.1" and found[0].port == 8080
    assert found[0].metadata == {"region": "us-east"}
    # Edge: an unknown service discovers nothing.
    assert registry.discover("unknown") == []
    # Registering without metadata defaults to an empty map (java throws).
    no_meta_id = registry.register("api", "10.0.0.9", 8080)
    assert registry.discover("api")[1].metadata == {}
    assert _ids(registry.discover("api")) == {instance_id, no_meta_id}


def test_renew_extends_the_instance_beyond_its_ttl(registry_and_clock):
    registry, clock = registry_and_clock
    instance_id = registry.register("api", "10.0.0.1", 8080)
    clock.advance(4)  # inside the 5s ttl
    registry.renew("api", instance_id)
    clock.advance(4)  # 8s since registration, past the original ttl
    registry._cleanup()
    assert _ids(registry.discover("api")) == {instance_id}


def test_cleanup_expires_the_instance_and_notifies_listeners(registry_and_clock):
    registry, clock = registry_and_clock
    events = []
    registry.add_listener(lambda t, i: events.append((t, i.id)))
    instance_id = registry.register("api", "10.0.0.1", 8080)
    clock.advance(6)  # past the 5s ttl
    registry._cleanup()
    assert registry.discover("api") == []
    assert events == [(EventType.REGISTERED, instance_id),
                      (EventType.EXPIRED, instance_id)]


def test_exactly_at_expiration_the_instance_is_unhealthy(registry_and_clock):
    # Pinned as current behavior: is_healthy is strictly less than the
    # expiration time, so at exactly the ttl the instance is unhealthy.
    registry, clock = registry_and_clock
    instance_id = registry.register("api", "10.0.0.1", 8080)
    clock.advance(5)
    assert registry.discover("api") == []
    # _cleanup uses now > expiration_time, so exactly at expiry it also
    # remains registered until one more second passes.
    registry._cleanup()
    assert _ids(registry._registry.get("api", {}).values()) == {instance_id}


def test_deregister_removes_and_notifies_once(registry_and_clock):
    registry, _ = registry_and_clock
    events = []
    registry.add_listener(lambda t, i: events.append((t, i.id)))
    instance_id = registry.register("api", "10.0.0.1", 8080)
    registry.deregister("api", instance_id)
    assert registry.discover("api") == []
    # Edge: deregistering again fires no second event.
    registry.deregister("api", instance_id)
    assert events == [(EventType.REGISTERED, instance_id),
                      (EventType.DEREGISTERED, instance_id)]


def test_discover_one_is_sticky_for_a_session(registry_and_clock):
    registry, _ = registry_and_clock
    ids = {registry.register("api", "10.0.0.1", 8080),
           registry.register("api", "10.0.0.2", 8080),
           registry.register("api", "10.0.0.3", 8080)}
    seen = {registry.discover_one("api", "session-1").id for _ in range(5)}
    assert len(seen) == 1  # sticky: same session always lands on one instance
    assert seen <= ids
    # The session id drives the pick: many sessions spread over instances.
    spread = {registry.discover_one("api", "session-%d" % i).id for i in range(50)}
    assert len(spread) > 1
    assert spread <= ids
    # Edge: no instances means no discovery result.
    assert registry.discover_one("unknown", "session-1") is None
