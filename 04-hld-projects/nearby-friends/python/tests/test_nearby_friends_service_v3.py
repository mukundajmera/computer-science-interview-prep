import math
import time
import os
import sys

import pytest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-optimized')))
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-extended')))
from nearby_friends_service_v3 import (
    LocationHistorySink,
    NearbyFriendsService,
    PubSubBus,
)

NY = (40.7128, -74.0060)
NEAR_NY = (40.7150, -74.0050)
LA = (34.0522, -118.2437)


class FakeClock:
    """Deterministic clock for TTL/eviction tests."""

    def __init__(self, start=1_000_000.0):
        self.now = start

    def __call__(self):
        return self.now

    def advance(self, seconds):
        self.now += seconds


# ---------------------------------------------------------------------------
# v2 parity tests: same scenarios as tests/test_nearby_friends_service_v2.py
# (which includes the v1 scenarios), run against v3 with defaults.
# ---------------------------------------------------------------------------

def test_location_update_dispatched():
    pub_sub_bus = PubSubBus()
    service = NearbyFriendsService(pub_sub_bus)

    now = time.time()
    service.update_location("UserA", *NY, now)

    received_updates = []
    service.subscribe_to_friend("UserA", "FriendB", lambda update: received_updates.append(update))

    service.update_location("FriendB", *NEAR_NY, now)

    assert len(received_updates) == 1
    assert received_updates[0].user_id == "FriendB"

def test_distance_cutoff():
    pub_sub_bus = PubSubBus()
    service = NearbyFriendsService(pub_sub_bus)

    now = time.time()
    service.update_location("UserA", *NY, now)

    received_updates = []
    service.subscribe_to_friend("UserA", "FriendB", lambda update: received_updates.append(update))

    service.update_location("FriendB", *LA, now)

    assert len(received_updates) == 0

def test_user_ttl_expiry():
    pub_sub_bus = PubSubBus()
    service = NearbyFriendsService(pub_sub_bus)

    now = time.time()
    service.update_location("UserA", *NY, now)

    received_updates = []
    service.subscribe_to_friend("UserA", "FriendB", lambda update: received_updates.append(update))

    old_timestamp = now - (11 * 60)
    service.update_location("FriendB", *NEAR_NY, old_timestamp)

    assert len(received_updates) == 0

def test_subscribe_unsubscribe_friend():
    pub_sub_bus = PubSubBus()
    service = NearbyFriendsService(pub_sub_bus)

    now = time.time()
    service.update_location("UserA", *NY, now)

    received_updates = []
    handler = service.subscribe_to_friend("UserA", "FriendB", lambda update: received_updates.append(update))

    service.update_location("FriendB", *NEAR_NY, now)
    assert len(received_updates) == 1

    service.unsubscribe_from_friend("FriendB", handler)
    service.update_location("FriendB", *NEAR_NY, now)
    assert len(received_updates) == 1  # Should not increase

def test_offline_friend_not_notified():
    pub_sub_bus = PubSubBus()
    service = NearbyFriendsService(pub_sub_bus)

    now = time.time()
    received_updates = []
    service.subscribe_to_friend("UserA", "FriendB", lambda update: received_updates.append(update))

    service.update_location("FriendB", *NEAR_NY, now)

    assert len(received_updates) == 0

def test_initial_state_delivered_on_subscribe():
    pub_sub_bus = PubSubBus()
    service = NearbyFriendsService(pub_sub_bus)

    now = time.time()
    service.update_location("UserA", *NY, now)
    service.update_location("FriendB", *NEAR_NY, now)

    received_updates = []
    service.subscribe_to_friend("UserA", "FriendB", lambda update: received_updates.append(update))

    assert len(received_updates) == 1, "subscriber gets the last known location immediately"
    assert received_updates[0].user_id == "FriendB"

    service.update_location("FriendB", 40.7152, -74.0052, time.time())
    assert len(received_updates) == 2, "live updates keep flowing after the snapshot"

def test_initial_state_not_delivered_when_out_of_range():
    pub_sub_bus = PubSubBus()
    service = NearbyFriendsService(pub_sub_bus)

    now = time.time()
    service.update_location("UserA", *NY, now)
    service.update_location("FriendB", *LA, now)

    received_updates = []
    service.subscribe_to_friend("UserA", "FriendB", lambda update: received_updates.append(update))

    assert len(received_updates) == 0

def test_initial_state_not_delivered_when_stale():
    pub_sub_bus = PubSubBus()
    service = NearbyFriendsService(pub_sub_bus)

    now = time.time()
    service.update_location("UserA", *NY, now)
    service.update_location("FriendB", *NEAR_NY, now - (11 * 60))

    received_updates = []
    service.subscribe_to_friend("UserA", "FriendB", lambda update: received_updates.append(update))

    assert len(received_updates) == 0

def test_publish_count_metric():
    pub_sub_bus = PubSubBus()
    service = NearbyFriendsService(pub_sub_bus)

    now = time.time()
    service.update_location("FriendB", *NEAR_NY, now)
    service.update_location("FriendB", 40.7151, -74.0051, now + 1)
    service.update_location("FriendB", 40.7152, -74.0052, now + 2)
    service.update_location("FriendC", *NEAR_NY, now)

    assert pub_sub_bus.get_publish_count("FriendB") == 3
    assert pub_sub_bus.get_publish_count("FriendC") == 1
    assert pub_sub_bus.get_publish_count("Nobody") == 0

def test_throttle_drops_burst_updates():
    pub_sub_bus = PubSubBus()
    service = NearbyFriendsService(pub_sub_bus, throttle_interval_seconds=0.25)

    now = time.time()
    service.update_location("UserA", *NY, now)

    received_updates = []
    service.subscribe_to_friend("UserA", "FriendB", lambda update: received_updates.append(update))

    service.update_location("FriendB", 40.7150, -74.0050, now + 1)   # delivered (first)
    service.update_location("FriendB", 40.7151, -74.0051, now + 2)   # dropped (inside interval)
    time.sleep(0.3)
    service.update_location("FriendB", 40.7152, -74.0052, now + 3)  # delivered (interval passed)

    assert len(received_updates) == 2
    assert received_updates[0].latitude == 40.7150
    assert received_updates[1].latitude == 40.7152

def test_no_throttle_by_default():
    pub_sub_bus = PubSubBus()
    service = NearbyFriendsService(pub_sub_bus)

    now = time.time()
    service.update_location("UserA", *NY, now)

    received_updates = []
    service.subscribe_to_friend("UserA", "FriendB", lambda update: received_updates.append(update))

    service.update_location("FriendB", 40.7150, -74.0050, now + 1)
    service.update_location("FriendB", 40.7151, -74.0051, now + 2)

    assert len(received_updates) == 2, "v1 behavior: every update is delivered"

def test_out_of_order_update_ignored():
    pub_sub_bus = PubSubBus()
    service = NearbyFriendsService(pub_sub_bus)

    now = time.time()
    service.update_location("UserA", *NY, now)

    received_updates = []
    service.subscribe_to_friend("UserA", "FriendB", lambda update: received_updates.append(update))

    service.update_location("FriendB", *NEAR_NY, now)
    service.update_location("FriendB", *LA, now - 30)

    stored = service.get_user_location("FriendB")
    assert stored.latitude == 40.7150, "newer position is kept"
    assert len(received_updates) == 1, "stale update is not fanned out"

def test_invalid_coordinates_rejected():
    pub_sub_bus = PubSubBus()
    service = NearbyFriendsService(pub_sub_bus)

    now = time.time()
    with pytest.raises(ValueError):
        service.update_location("UserA", 91.0, -74.0060, now)
    with pytest.raises(ValueError):
        service.update_location("UserA", 40.7128, -181.0, now)
    with pytest.raises(ValueError):
        service.update_location("UserA", math.nan, -74.0060, now)

    assert service.get_user_location("UserA") is None, "invalid updates never stored"

# ---------------------------------------------------------------------------
# v3-only tests: one or more per improvement.
# ---------------------------------------------------------------------------

# Improvement #1: movement-threshold publish suppression (Battery Saver
# variant; fan-out is the bottleneck).

def test_first_update_always_published():
    pub_sub_bus = PubSubBus()
    service = NearbyFriendsService(pub_sub_bus, min_publish_distance_miles=0.5)

    now = time.time()
    service.update_location("UserA", *NY, now)

    received_updates = []
    service.subscribe_to_friend("UserA", "FriendB", lambda update: received_updates.append(update))

    service.update_location("FriendB", *NEAR_NY, now + 1)

    assert len(received_updates) == 1, "no prior published position -> publish"
    assert service.suppressed_publishes == 0

def test_small_move_suppressed_but_stored_and_persisted():
    pub_sub_bus = PubSubBus()
    sink = LocationHistorySink(10)
    service = NearbyFriendsService(pub_sub_bus, min_publish_distance_miles=0.5,
                                   history_sink=sink)

    now = time.time()
    service.update_location("UserA", *NY, now)

    received_updates = []
    service.subscribe_to_friend("UserA", "FriendB", lambda update: received_updates.append(update))

    service.update_location("FriendB", *NEAR_NY, now + 1)
    assert len(received_updates) == 1

    # A ~35-meter move: accepted and stored, but not fanned out.
    service.update_location("FriendB", 40.71501, -74.00501, now + 2)

    assert len(received_updates) == 1, "sub-threshold move not published"
    assert pub_sub_bus.get_publish_count("FriendB") == 1
    assert service.suppressed_publishes == 1
    stored = service.get_user_location("FriendB")
    assert stored.latitude == 40.71501, "stored location still refreshed (TTL/snapshot accuracy)"
    # UserA's update + FriendB's published + FriendB's suppressed update.
    assert sink.recorded == 3, "suppressed update still persisted to history"

def test_creep_accumulates_until_threshold_then_publishes():
    pub_sub_bus = PubSubBus()
    service = NearbyFriendsService(pub_sub_bus, min_publish_distance_miles=0.05)

    now = time.time()
    service.update_location("UserA", *NY, now)

    received_updates = []
    service.subscribe_to_friend("UserA", "FriendB", lambda update: received_updates.append(update))

    # One latitude degree is ~69 miles; each step is ~0.035 miles
    # (below the 0.05 threshold), two steps cumulate to ~0.069 (above).
    service.update_location("FriendB", 40.7150, -74.0050, now + 1)      # published (first)
    service.update_location("FriendB", 40.7155, -74.0050, now + 2)      # suppressed (+0.035 mi)
    service.update_location("FriendB", 40.7160, -74.0050, now + 3)      # published (cumulative 0.069 mi)

    assert len(received_updates) == 2
    assert received_updates[-1].latitude == 40.7160
    assert service.suppressed_publishes == 1, "staleness bounded vs last PUBLISHED position"

def test_suppression_side_state_trimmed_with_bounded_cache():
    # Round-2 review fix: with suppression AND the bounded cache both
    # enabled, a fresh-user spray must keep EVERY per-user map capped.
    clock = FakeClock()
    service = NearbyFriendsService(PubSubBus(), clock=clock,
                                   min_publish_distance_miles=0.05,
                                   max_active_users=3)
    for i in range(200):
        service.update_location("user%d" % i, *NY, clock.now + i)
    assert len(service.active_user_locations) == 3
    assert len(service._last_published) <= 3, "suppression side-state stays bounded too"

def test_first_update_after_ttl_gap_publishes():
    # Round-2 review fix: a last-published position older than the TTL
    # counts as absent, so a user re-appears after a quiet gap instead
    # of staying invisible to subscribers until they move far enough.
    clock = FakeClock()
    pub_sub_bus = PubSubBus()
    service = NearbyFriendsService(pub_sub_bus, clock=clock,
                                   min_publish_distance_miles=0.5)

    service.update_location("alice", *NY, clock.now)
    assert pub_sub_bus.get_publish_count("alice") == 1

    clock.advance(25 * 60)  # TTL is 10 minutes: subscribers' view expired
    service.update_location("alice", *NY, clock.now)  # same spot
    assert pub_sub_bus.get_publish_count("alice") == 2, "gap past TTL always publishes"
    assert service.suppressed_publishes == 0

    clock.advance(30)  # a quick sub-threshold update right after is still suppressed
    service.update_location("alice", *NY, clock.now)
    assert pub_sub_bus.get_publish_count("alice") == 2
    assert service.suppressed_publishes == 1

# Improvement #2: bounded location cache (TTL + least-recently-updated
# eviction, injectable clock).

def test_ttl_eviction_on_idle_buildup():
    clock = FakeClock()
    service = NearbyFriendsService(PubSubBus(), clock=clock, max_active_users=10)

    service.update_location("UserA", *NY, clock.now)
    service.update_location("UserB", *NEAR_NY, clock.now)
    assert len(service.active_user_locations) == 2

    clock.advance(11 * 60)  # past the 10-minute TTL
    service.update_location("UserC", *LA, clock.now)  # write triggers the sweep

    assert service.get_user_location("UserA") is None
    assert service.get_user_location("UserB") is None
    assert service.get_user_location("UserC") is not None
    assert service.evicted_entries == 2
    assert len(service.active_user_locations) == 1

def test_cap_spray_evicts_least_recently_updated():
    clock = FakeClock()
    service = NearbyFriendsService(PubSubBus(), clock=clock, max_active_users=3)

    for i in range(5):  # fresh-user spray beyond the cap
        service.update_location("user%d" % i, *NY, clock.now + i)

    assert len(service.active_user_locations) == 3
    assert service.get_user_location("user0") is None
    assert service.get_user_location("user1") is None
    assert service.get_user_location("user4") is not None
    assert service.evicted_entries == 2

def test_unbounded_cache_by_default():
    service = NearbyFriendsService(PubSubBus())
    now = time.time()
    for i in range(5):
        service.update_location("user%d" % i, *NY, now + i)
    assert len(service.active_user_locations) == 5, "v2 behavior: no cap, no eviction"
    assert service.evicted_entries == 0

# Improvement #3: bounded history sink with back-pressure (FR4).

def test_out_of_order_and_invalid_updates_not_recorded():
    sink = LocationHistorySink(10)
    service = NearbyFriendsService(PubSubBus(), history_sink=sink)

    now = time.time()
    service.update_location("UserA", *NY, now)
    service.update_location("UserA", *NEAR_NY, now - 30)  # out-of-order: ignored
    with pytest.raises(ValueError):
        service.update_location("UserA", 91.0, -74.0060, now + 1)

    assert sink.recorded == 1, "only accepted updates reach history"

def test_backpressure_drops_oldest_and_counts():
    sink = LocationHistorySink(3)
    service = NearbyFriendsService(PubSubBus(), history_sink=sink)

    now = time.time()
    for i in range(5):
        service.update_location("user%d" % i, *NY, now + i)

    assert sink.recorded == 5
    assert sink.dropped_records == 2
    assert sink.pending_count == 3
    remaining = sink.flush(10)
    assert [u.user_id for u in remaining] == ["user2", "user3", "user4"], "oldest dropped, recent kept"
    assert sink.recorded == sink.flushed + sink.pending_count + sink.dropped_records

def test_flush_drains_in_batches():
    sink = LocationHistorySink(10)
    service = NearbyFriendsService(PubSubBus(), history_sink=sink)

    now = time.time()
    for i in range(5):
        service.update_location("user%d" % i, *NY, now + i)

    first = sink.flush(2)
    assert [u.user_id for u in first] == ["user0", "user1"]
    rest = sink.flush(10)
    assert len(rest) == 3
    assert sink.flushed == 5
    assert sink.pending_count == 0
    assert [len(b) for b in sink.batches] == [2, 3]
    assert sink.flush(10) == [], "empty flush is a no-op"

def test_constructor_guards():
    with pytest.raises(ValueError):
        LocationHistorySink(0)
    with pytest.raises(ValueError):
        NearbyFriendsService(PubSubBus(), max_active_users=0)
    with pytest.raises(ValueError):
        NearbyFriendsService(PubSubBus(), min_publish_distance_miles=0)
