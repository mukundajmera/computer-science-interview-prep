import sys
import os

import pytest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-optimized')))

from leaderboard_service_v3 import LeaderboardService

# ---------------------------------------------------------------------------
# v1/v2 parity tests: same scenarios as tests/test_leaderboard_service_v2.py,
# run against v3.
# ---------------------------------------------------------------------------

def test_zincrby_score_update():
    service = LeaderboardService(partition_size=100)
    service.increment_score("user1", 50, 1000)
    service.increment_score("user2", 30, 1001)

    assert service.get_score("user1") == 50
    service.increment_score("user1", 20, 1002)
    assert service.get_score("user1") == 70
    assert service.get_score("user2") == 30

def test_top_10_players_order():
    service = LeaderboardService(partition_size=100)
    for i in range(15):
        service.increment_score("user%d" % i, (i + 1) * 10, 1000 + i)

    top_10 = service.get_top_k(10)
    assert len(top_10) == 10
    assert top_10[0].user_id == "user14"
    assert top_10[0].score == 150
    assert top_10[9].user_id == "user5"
    assert top_10[9].score == 60

def test_user_rank_and_surrounding_players():
    service = LeaderboardService(partition_size=100)
    for i in range(10):
        service.increment_score("user%d" % i, (i + 1) * 100, 1000 + i)

    assert service.get_rank("user9") == 1
    assert service.get_rank("user5") == 5
    assert service.get_rank("user0") == 10
    assert service.get_rank("ghost") == -1

    window = service.get_relative_window("user5", 2)
    assert [e.user_id for e in window] == ["user7", "user6", "user5", "user4", "user3"]

def test_score_range_sharding():
    service = LeaderboardService(partition_size=100)
    service.increment_score("low", 50, 1000)      # bucket 0
    service.increment_score("mid", 150, 1001)     # bucket 100
    service.increment_score("high", 2500, 1002)   # bucket 2000

    assert service.get_rank("high") == 1
    assert service.get_rank("mid") == 2
    assert service.get_rank("low") == 3

    top_2 = service.get_top_k(2)
    assert [e.user_id for e in top_2] == ["high", "mid"]

def test_tie_breaking_by_timestamp():
    service = LeaderboardService(partition_size=100)
    service.increment_score("alice", 100, 1000)  # scored first
    service.increment_score("bob", 100, 2000)    # same score, later

    top_2 = service.get_top_k(2)
    assert top_2[0].user_id == "alice", "earlier timestamp wins the tie"
    assert top_2[1].user_id == "bob"
    assert service.get_rank("alice") == 1
    assert service.get_rank("bob") == 2

def test_max_increment_rejects_cheat():
    service = LeaderboardService(partition_size=100, max_increment=500)
    assert service.increment_score("user1", 100, 1000) is True
    assert service.increment_score("user1", 999999, 1001) is False

    assert service.get_score("user1") == 100, "rejected increment never lands"
    assert service.suspicious_rejected == 1

def test_rejected_update_never_logged():
    service = LeaderboardService(partition_size=100, max_increment=500)
    service.increment_score("user1", 100, 1000)
    service.increment_score("user1", 999999, 1001)

    assert len(service.event_log) == 1, "only the accepted update is durable"

def test_validation_disabled_by_default_parity():
    service = LeaderboardService(partition_size=100)
    assert service.increment_score("user1", 999999, 1000) is True
    assert service.get_score("user1") == 999999
    assert service.suspicious_rejected == 0

def test_event_log_records_all_accepted_updates():
    service = LeaderboardService(partition_size=100, max_increment=500)
    service.increment_score("user1", 100, 1000)
    service.increment_score("user2", 200, 1001)
    service.increment_score("user1", 50, 1002)

    assert service.event_log == [
        ("user1", 100, 1000),
        ("user2", 200, 1001),
        ("user1", 50, 1002),
    ]

def test_replay_rebuilds_identical_state():
    service = LeaderboardService(partition_size=100, max_increment=500)
    service.increment_score("user1", 150, 1000)
    service.increment_score("user2", 250, 1001)
    service.increment_score("user1", 100, 1002)
    service.increment_score("user3", 50, 1003)

    fresh = LeaderboardService(partition_size=100, max_increment=500)
    fresh.replay_log(service.event_log)

    assert fresh.get_top_k(3)[0].user_id == service.get_top_k(3)[0].user_id
    assert fresh.get_rank("user1") == service.get_rank("user1")
    assert fresh.get_score("user2") == 250
    assert fresh.event_log == service.event_log

def test_replay_into_corrupted_service_recovers():
    service = LeaderboardService(partition_size=100)
    service.increment_score("user1", 100, 1000)
    service.increment_score("user2", 200, 1001)
    log = list(service.event_log)

    # Simulated crash: state lost/garbled, log survives.
    service.partitions = {}
    service.user_scores = {}
    service.user_timestamps = {}
    service.cold_tier = {}
    service.increment_score("rogue", 999, 2000)

    service.replay_log(log)
    assert service.get_score("rogue") is None
    assert service.get_rank("user2") == 1
    assert service.get_rank("user1") == 2

def test_subdivision_preserves_global_order():
    service = LeaderboardService(partition_size=100, dense_subdivisions=4)
    for i in range(50):
        service.increment_score("user%d" % i, (i % 10) * 10, 1000 + i)

    top_10 = service.get_top_k(10)
    scores = [e.score for e in top_10]
    assert scores == sorted(scores, reverse=True), "scatter-gather keeps global order"

    for i in range(50):
        assert service.get_rank("user%d" % i) != -1

def test_subdivision_relative_window_matches_plain():
    subdivided = LeaderboardService(partition_size=100, dense_subdivisions=4)
    plain = LeaderboardService(partition_size=100, dense_subdivisions=1)
    for i in range(30):
        subdivided.increment_score("user%d" % i, (i % 7) * 20, 1000 + i)
        plain.increment_score("user%d" % i, (i % 7) * 20, 1000 + i)

    window_s = [e.user_id for e in subdivided.get_relative_window("user15", 3)]
    window_p = [e.user_id for e in plain.get_relative_window("user15", 3)]
    assert window_s == window_p
    assert subdivided.get_rank("user15") == plain.get_rank("user15")

# ---------------------------------------------------------------------------
# v3-only tests: one or more per improvement.
# ---------------------------------------------------------------------------

def _seed(service, n, base_score=10, base_ts=1000):
    for i in range(n):
        service.increment_score("user%d" % i, base_score * (i + 1), base_ts + i)

# Improvement #1: hot/cold tiering (FOLLOW-UPS.md #2).

def test_hot_capacity_spills_coldest_to_cold():
    service = LeaderboardService(partition_size=100, hot_capacity=3)
    _seed(service, 5)

    assert service.hot_size() == 3
    assert service.cold_size() == 2
    # user3/user4 updated most recently; user0/user1 spilled.
    assert set(service.cold_tier) == {"user0", "user1"}
    assert service.hot_demotions == 2

def test_cold_users_keep_exact_global_rank():
    service = LeaderboardService(partition_size=100, hot_capacity=3)
    _seed(service, 5)  # scores 10,20,30,40,50; ts 1000..1004

    # Global order: user4(50) > user3(40) > user2(30) > user1(20) > user0(10).
    assert service.get_rank("user4") == 1
    assert service.get_rank("user2") == 3
    assert service.get_rank("user0") == 5, "cold user keeps exact rank"
    assert service.get_rank("user1") == 4

    top_5 = service.get_top_k(5)
    assert [e.user_id for e in top_5] == ["user4", "user3", "user2", "user1", "user0"], \
        "top-k unions both tiers"

    window = service.get_relative_window("user1", 1)  # cold user, rank 4
    assert [e.user_id for e in window] == ["user2", "user1", "user0"]
    assert service.get_score("user0") == 10

def test_updating_cold_user_promotes_and_evicts():
    service = LeaderboardService(partition_size=100, hot_capacity=3)
    _seed(service, 4)  # user0 in cold

    assert service.get_score("user0") == 10
    service.increment_score("user0", 100, 2000)  # promote + new high score

    assert "user0" not in service.cold_tier
    assert service.cold_promotions == 1
    assert service.get_score("user0") == 110, "promotion keeps the stored cold score as the base"
    assert service.get_rank("user0") == 1
    assert service.hot_size() == 3, "someone else spilled to keep the cap"
    assert service.cold_size() == 1
    # The least recently updated hot user (user1, ts 1001) spilled.
    assert set(service.cold_tier) == {"user1"}

def test_replay_reproduces_exact_tier_split():
    service = LeaderboardService(partition_size=100, hot_capacity=3, max_increment=500)
    _seed(service, 6)
    service.increment_score("user0", 300, 3000)  # promote user0, evict user1

    fresh = LeaderboardService(partition_size=100, hot_capacity=3, max_increment=500)
    fresh.replay_log(service.event_log)

    assert set(fresh.cold_tier) == set(service.cold_tier)
    assert fresh.hot_size() == service.hot_size() == 3
    for i in range(6):
        uid = "user%d" % i
        assert fresh.get_rank(uid) == service.get_rank(uid), uid
        assert fresh.get_score(uid) == service.get_score(uid), uid
    assert [e.user_id for e in fresh.get_top_k(6)] == \
           [e.user_id for e in service.get_top_k(6)]

def test_demotion_follows_update_order_not_timestamp():
    # Round-2 review fix: the demotion victim is the least-recently-
    # UPDATED user (insertion order), never the smallest caller
    # timestamp - the header's "pure function of update order" claim.
    service = LeaderboardService(partition_size=100, hot_capacity=2)
    service.increment_score("a", 10, 100)
    service.increment_score("b", 10, 101)
    service.increment_score("c", 10, 5)  # old timestamp, newest update

    assert set(service.cold_tier) == {"a"}, "a updated least recently"
    assert service.get_score("a") == 10
    # All scores tie at 10; the earlier timestamp wins: c(5) > a(100) > b(101).
    assert service.get_rank("c") == 1
    assert service.get_rank("a") == 2, "cold user still ranked exactly"
    assert service.get_rank("b") == 3

def test_top_k_non_positive_with_cold_tier():
    # Round-2 review fix: k <= 0 is empty even with a cold tier present
    # (the negative slice only misbehaved on the merged path).
    service = LeaderboardService(partition_size=100, hot_capacity=1)
    _seed(service, 4)  # 3 users cold

    assert service.get_top_k(0) == []
    assert service.get_top_k(-1) == []

# Improvement #2: friends-only leaderboard (FOLLOW-UPS.md Variants).

def test_friends_leaderboard_ranks_social_graph_only():
    service = LeaderboardService(partition_size=100)
    _seed(service, 6)  # scores 10..60
    service.set_friends("user1", ["user3", "user4", "ghost"])

    board = service.get_friends_leaderboard("user1")
    assert [e.user_id for e in board] == ["user4", "user3", "user1"], \
        "ranked within the graph; strangers and unknown users excluded"

def test_friends_leaderboard_spans_tiers():
    service = LeaderboardService(partition_size=100, hot_capacity=2)
    _seed(service, 4)  # user0, user1 cold
    service.set_friends("user0", ["user3"])

    board = service.get_friends_leaderboard("user0")
    assert [e.user_id for e in board] == ["user3", "user0"], \
        "cold friends still appear, ranked by score"

def test_friends_leaderboard_unknown_user():
    service = LeaderboardService(partition_size=100)
    _seed(service, 3)
    service.set_friends("stranger", ["user2"])
    board = service.get_friends_leaderboard("stranger")
    assert [e.user_id for e in board] == ["user2"]
    assert service.get_friends_leaderboard("nobody") == []

# Improvement #3: batch ingest with bounded batches.

def test_batch_applies_with_per_item_validation():
    service = LeaderboardService(partition_size=100, max_increment=500)
    accepted = service.submit_batch([
        ("user1", 100, 1000),
        ("user2", 999999, 1001),  # over the cap
        ("user1", 50, 1002),
    ])
    assert accepted == [True, False, True]
    assert service.get_score("user1") == 150
    assert service.get_score("user2") is None
    assert service.suspicious_rejected == 1
    assert service.event_log == [("user1", 100, 1000), ("user1", 50, 1002)]

def test_batch_over_cap_rejected_whole():
    service = LeaderboardService(partition_size=100, max_batch_size=3)
    accepted = service.submit_batch([("u%d" % i, 10, 1000 + i) for i in range(4)])
    assert accepted == [False] * 4
    assert service.batches_rejected == 1
    assert service.hot_size() == 0, "nothing in an oversized batch applies"
    assert service.event_log == []

    accepted = service.submit_batch([("u0", 10, 1000)])
    assert accepted == [True]
    assert service.get_score("u0") == 10

def test_batch_matches_sequential_updates():
    batched = LeaderboardService(partition_size=100, max_increment=500, hot_capacity=4)
    sequential = LeaderboardService(partition_size=100, max_increment=500, hot_capacity=4)
    updates = [("user%d" % (i % 7), 10 * (i % 3 + 1), 1000 + i) for i in range(20)]

    assert batched.submit_batch(updates) == [True] * 20
    for user_id, inc, ts in updates:
        assert sequential.increment_score(user_id, inc, ts) is True

    assert set(batched.cold_tier) == set(sequential.cold_tier)
    for i in range(7):
        uid = "user%d" % i
        assert batched.get_rank(uid) == sequential.get_rank(uid), uid
    assert [e.user_id for e in batched.get_top_k(7)] == \
           [e.user_id for e in sequential.get_top_k(7)]
