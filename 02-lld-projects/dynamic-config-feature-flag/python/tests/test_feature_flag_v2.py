"""Tests for the v2-extended Python track of dynamic-config-feature-flag."""
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "v1-basic"))
sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "v2-extended"))

import pytest

from config_sync import CentralConfigurationStore, SyncedFeatureFlagManager
from evaluation_context import EvaluationContext
from evaluation_strategy import BooleanStrategy, PercentageRolloutStrategy
from flag_observer import FlagObserver
from sticky_rollout_strategy import StickyPercentageRolloutStrategy
from telemetry import InstrumentedFeatureFlagManager


def ctx(user_id=None, **attrs):
    return EvaluationContext(user_id=user_id, attributes=attrs)


class Recorder(FlagObserver):
    def __init__(self):
        self.events = []

    def on_update(self, flag_key, old_flag, new_flag):
        self.events.append((flag_key, old_flag, new_flag))


# ---------- item 1: sticky percentage rollout ----------

def test_sticky_user_id_wins_over_attributes():
    s = StickyPercentageRolloutStrategy("flag", 50)
    c = ctx(user_id="u1", deviceId="d1", sessionId="s1")
    assert s.resolve_identifier(c) == "u1"


def test_sticky_falls_back_to_device_then_session():
    s = StickyPercentageRolloutStrategy("flag", 50)
    assert s.resolve_identifier(ctx(deviceId="d1", sessionId="s1")) == "d1"
    assert s.resolve_identifier(ctx(sessionId="s1")) == "s1"
    assert s.resolve_identifier(ctx()) is None
    assert s.resolve_identifier(None) is None


def test_sticky_same_identifier_same_decision():
    s = StickyPercentageRolloutStrategy("flag", 50)
    first = s.evaluate(ctx(user_id="u1"))
    for _ in range(20):
        assert s.evaluate(ctx(user_id="u1")) == first


def test_sticky_bucket_matches_v1_percentage_formula():
    for ident in ("u1", "device-9", "session-xyz"):
        assert StickyPercentageRolloutStrategy.compute_bucket("flag", ident) == \
            PercentageRolloutStrategy.compute_bucket("flag", ident)


def test_sticky_zero_and_hundred_percent():
    assert StickyPercentageRolloutStrategy("f", 0).evaluate(ctx(user_id="u1")) is False
    assert StickyPercentageRolloutStrategy("f", 100).evaluate(ctx(user_id="u1")) is True


def test_sticky_anonymous_returns_none_for_default_fallback():
    assert StickyPercentageRolloutStrategy("f", 50).evaluate(ctx()) is None
    # Identifier resolution comes before the 0/100 extremes (Java parity).
    assert StickyPercentageRolloutStrategy("f", 0).evaluate(ctx()) is None
    assert StickyPercentageRolloutStrategy("f", 100).evaluate(ctx()) is None


# ---------- item 2: telemetry + lifecycle metadata ----------

def test_telemetry_counts_outcomes():
    clock = [1000]
    m = InstrumentedFeatureFlagManager(clock=lambda: clock[0])
    m.update_flag("on", BooleanStrategy(True))
    m.update_flag("off", BooleanStrategy(False))
    m.evaluate("on", None, False)
    m.evaluate("off", None, True)
    m.evaluate("missing", None, True)
    on, off, missing = m.stats("on"), m.stats("off"), m.stats("missing")
    assert (on.evaluations, on.enabled_count, on.disabled_count, on.default_count) == (1, 1, 0, 0)
    assert (off.evaluations, off.enabled_count, off.disabled_count, off.default_count) == (1, 0, 1, 0)
    assert (missing.evaluations, missing.default_count) == (1, 1)
    assert on.last_evaluated_millis == 1000


def test_telemetry_stale_flags():
    m = InstrumentedFeatureFlagManager()
    m.update_flag("always-on", BooleanStrategy(True))
    m.update_flag("always-off", BooleanStrategy(False))
    m.update_flag("flip", BooleanStrategy(True))
    for _ in range(5):
        m.evaluate("always-on", None, False)
        m.evaluate("always-off", None, True)
    m.evaluate("flip", None, False)
    assert m.stale_flags(5) == ["always-off", "always-on"]
    assert m.stale_flags(6) == []


def test_telemetry_expired_flags():
    clock = [5000]
    m = InstrumentedFeatureFlagManager(clock=lambda: clock[0])
    m.set_metadata("a", "team-a", expires_at_millis=4000)  # past
    m.set_metadata("b", "team-b", expires_at_millis=6000)  # future
    m.set_metadata("c", "team-c")                          # no expiry
    assert m.expired_flags() == ["a"]
    assert m.metadata("b").owner == "team-b"
    clock[0] = 7000
    assert m.expired_flags() == ["a", "b"]


# ---------- item 3: central store + sync ----------

def test_sync_propagates_publish_and_remove():
    central = CentralConfigurationStore()
    a = SyncedFeatureFlagManager(central)
    b = SyncedFeatureFlagManager(central)
    rec = Recorder()
    b.subscribe("flag", rec)

    central.publish("flag", BooleanStrategy(True))
    assert a.sync() == 1
    assert a.evaluate("flag", None, False) is True
    assert b.sync() == 1  # b pulls the same change on demand
    assert b.evaluate("flag", None, False) is True
    assert b.watermark == 1

    central.remove("flag")
    assert a.sync() == 1
    assert a.evaluate("flag", None, False) is False  # removal propagated
    assert b.sync() == 1  # the removal arrives in order
    assert b.watermark == 2
    assert b.get_flag("flag") is None
    # b's observer saw the add, then the removal (new_flag=None).
    assert [e[0] for e in rec.events] == ["flag", "flag"]
    assert rec.events[0][2] is not None and rec.events[1][2] is None
    assert rec.events[1][1] is not None


def test_sync_watermark_skips_already_applied():
    central = CentralConfigurationStore()
    a = SyncedFeatureFlagManager(central)
    a.publish("one", BooleanStrategy(True))
    a.publish("two", BooleanStrategy(False))
    assert a.sync() == 0  # publish() already synced locally
    assert central.current_sequence() == 2
    other = SyncedFeatureFlagManager(central)
    assert other.sync() == 2
    assert other.evaluate("one", None, False) is True
    assert other.evaluate("two", None, True) is False
    assert central.changes_since(1)[0].sequence == 2


def test_central_remove_absent_is_false_and_not_logged():
    central = CentralConfigurationStore()
    assert central.remove("nope") is False
    assert central.current_sequence() == 0
    assert central.changes_since(0) == []


def test_telemetry_strategy_fallback_counts_as_default():
    """Round-1 review: an existing flag whose strategy returns None
    (anonymous user on a percentage rollout) is a default fallback, not
    an enabled/disabled outcome."""
    m = InstrumentedFeatureFlagManager()
    m.update_flag("pct", PercentageRolloutStrategy("pct", 100))
    assert m.evaluate("pct", None, True) is True  # anonymous -> default True
    s = m.stats("pct")
    assert (s.evaluations, s.enabled_count, s.disabled_count, s.default_count) == (1, 0, 0, 1)
    for _ in range(4):
        m.evaluate("pct", None, False)
    assert m.stale_flags(5) == []  # defaults disqualify it from stale


def test_central_concurrent_writes_converge_for_synced_replicas():
    """Round-1 review: the change log can never disagree with the
    central store's final state, even under concurrent writers."""
    import threading
    central = CentralConfigurationStore()

    def worker(n):
        for i in range(100):
            central.publish("x", BooleanStrategy((i + n) % 2 == 0))
            if i % 7 == 0:
                central.remove("x")

    threads = [threading.Thread(target=worker, args=(n,)) for n in range(4)]
    for t in threads:
        t.start()
    for t in threads:
        t.join()

    replica = SyncedFeatureFlagManager(central)
    replica.sync()
    assert replica.watermark == central.current_sequence()
    central_flag = central.get_flag("x")
    local_flag = replica.get_flag("x")
    if central_flag is None:
        assert local_flag is None
    else:
        assert local_flag is not None
        assert local_flag.key == central_flag.key
        assert local_flag.strategy == central_flag.strategy
