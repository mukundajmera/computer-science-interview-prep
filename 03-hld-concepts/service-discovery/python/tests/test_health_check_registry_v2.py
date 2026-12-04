"""
Tests for the v2 HealthCheckRegistry: heartbeat-based health monitoring
(register, heartbeat, timeout-driven health flips, deregister).

The module reads time.time() for heartbeats and health checks, so tests swap
the module's ``time`` for a fake clock. ServiceInstance's last_heartbeat
default factory is bound at import, so tests set it explicitly through
heartbeat() with the fake clock installed. The health check is driven
synchronously through _check_health(); the background thread never starts.
"""

import importlib.util
import os
import types

import pytest

_HERE = os.path.dirname(os.path.abspath(__file__))
_spec = importlib.util.spec_from_file_location(
    'health_check_registry_v2',
    os.path.join(_HERE, '..', 'v2-realistic', 'health_check_registry.py'))
health_check_registry_v2 = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(health_check_registry_v2)

HealthCheckRegistry = health_check_registry_v2.HealthCheckRegistry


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
    real_time = health_check_registry_v2.time
    health_check_registry_v2.time = types.SimpleNamespace(time=clock.time)
    registry = HealthCheckRegistry(health_check_interval=1, timeout=3)
    yield registry, clock
    health_check_registry_v2.time = real_time


def _ids(instances):
    return {i.id for i in instances}


def test_registered_instances_start_healthy(registry_and_clock):
    registry, _ = registry_and_clock
    registry.register("auth", "a1", "10.0.0.1", 9000)
    registry.register("auth", "a2", "10.0.0.2", 9000)
    registry.register("billing", "b1", "10.0.0.3", 9001)
    assert _ids(registry.discover_healthy("auth")) == {"a1", "a2"}
    assert _ids(registry.discover_healthy("billing")) == {"b1"}
    # Edge: an unknown service has no healthy instances.
    assert registry.discover_healthy("unknown") == []


def test_missed_heartbeats_mark_the_instance_unhealthy(registry_and_clock):
    registry, clock = registry_and_clock
    registry.register("auth", "a1", "10.0.0.1", 9000)
    registry.heartbeat("auth", "a1")  # last heartbeat at fake t=1000
    clock.advance(4)  # past the 3s timeout
    registry._check_health()
    assert registry.discover_healthy("auth") == []
    instance = registry._registry["auth"]["a1"]
    assert instance.healthy is False


def test_exactly_at_the_timeout_the_instance_stays_healthy(registry_and_clock):
    # Pinned as current behavior: the check is strictly greater than the
    # timeout, so an age equal to the timeout is still healthy.
    registry, clock = registry_and_clock
    registry.register("auth", "a1", "10.0.0.1", 9000)
    registry.heartbeat("auth", "a1")
    clock.advance(3)
    registry._check_health()
    assert _ids(registry.discover_healthy("auth")) == {"a1"}


def test_heartbeat_marks_the_instance_healthy_again(registry_and_clock):
    registry, clock = registry_and_clock
    registry.register("auth", "a1", "10.0.0.1", 9000)
    registry.heartbeat("auth", "a1")
    clock.advance(4)
    registry._check_health()
    assert registry.discover_healthy("auth") == []
    registry.heartbeat("auth", "a1")
    assert _ids(registry.discover_healthy("auth")) == {"a1"}


def test_deregister_removes_only_that_instance(registry_and_clock):
    registry, _ = registry_and_clock
    registry.register("auth", "a1", "10.0.0.1", 9000)
    registry.register("auth", "a2", "10.0.0.2", 9000)
    registry.deregister("auth", "a1")
    assert _ids(registry.discover_healthy("auth")) == {"a2"}
    # Edge: deregistering an unknown instance or service is harmless.
    registry.deregister("auth", "a1")
    registry.deregister("unknown", "x")
    assert _ids(registry.discover_healthy("auth")) == {"a2"}
