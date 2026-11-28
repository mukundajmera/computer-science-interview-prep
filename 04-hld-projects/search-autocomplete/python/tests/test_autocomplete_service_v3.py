import pytest
import sys
import os

# Dynamic path to load v3-optimized module
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-optimized')))

from autocomplete_service_v3 import (
    PrefixShardRouterV3,
    QueryAggregatorV3,
    SearchAutocompleteServiceV3,
    SpaceSavingSummary,
)

# Fixed timestamps keep the sliding-window math deterministic.
# bucket_seconds=60, window_buckets=5 -> window covers buckets
# (now//60 - 4) .. (now//60). ts=0 is bucket 0; ts=1000 is bucket 16;
# ts=1301 is bucket 21, whose window starts at bucket 17.
T_OLD = 0
T_NOW = 1000
T_EXPIRED = 1301


@pytest.fixture
def profanity_blacklist():
    return {"badword", "profane"}


# ---------------------------------------------------------------------------
# v1/v2 parity tests: same scenarios as tests/test_autocomplete_service_v2.py,
# run against v3.
# ---------------------------------------------------------------------------

def test_suggestions_ordering(profanity_blacklist):
    service = SearchAutocompleteServiceV3(profanity_blacklist)

    for _ in range(3):
        service.add_query_log("apple")
    for _ in range(4):
        service.add_query_log("app")
    for _ in range(2):
        service.add_query_log("application")
    service.add_query_log("append")
    service.add_query_log("appreciate")
    service.add_query_log("apply")
    service.add_query_log("apt")

    service.rebuild_trie()

    suggestions = service.get_suggestions("app")

    assert len(suggestions) == 5
    assert suggestions[0] == "app"
    assert suggestions[1] == "apple"
    assert suggestions[2] == "application"


def test_prefix_limit(profanity_blacklist):
    service = SearchAutocompleteServiceV3(profanity_blacklist)

    very_long_query = "a" * 60
    for _ in range(10):
        service.add_query_log(very_long_query)

    service.rebuild_trie()

    long_prefix = "a" * 50
    suggestions = service.get_suggestions(long_prefix)
    assert len(suggestions) == 1
    assert suggestions[0] == very_long_query

    capped_prefix = "a" * 70
    capped_suggestions = service.get_suggestions(capped_prefix)
    assert len(capped_suggestions) == 1
    assert capped_suggestions[0] == very_long_query


def test_blacklist_filtering(profanity_blacklist):
    service = SearchAutocompleteServiceV3(profanity_blacklist)

    for _ in range(10):
        service.add_query_log("goodword")
    for _ in range(20):
        service.add_query_log("badword")
    for _ in range(15):
        service.add_query_log("proper language")
    for _ in range(5):
        service.add_query_log("profane language")

    service.rebuild_trie()

    pro_suggestions = service.get_suggestions("pro")
    assert len(pro_suggestions) == 1
    assert pro_suggestions[0] == "proper language"

    bad_suggestions = service.get_suggestions("bad")
    assert len(bad_suggestions) == 0


def test_rebuild_from_aggregated_frequencies(profanity_blacklist):
    service = SearchAutocompleteServiceV3(profanity_blacklist)

    service.add_query_log("test")
    service.rebuild_trie()

    assert service.get_suggestions("te") == ["test"]

    for _ in range(2):
        service.add_query_log("tester")

    service.rebuild_trie()

    suggestions = service.get_suggestions("te")
    assert len(suggestions) == 2
    assert suggestions[0] == "tester"
    assert suggestions[1] == "test"


def test_case_insensitivity(profanity_blacklist):
    service = SearchAutocompleteServiceV3(profanity_blacklist)

    service.add_query_log("HELLO")
    service.add_query_log("Hello World")

    service.rebuild_trie()

    assert "hello" in service.get_suggestions("HELL")
    assert "hello world" in service.get_suggestions("hel")
    assert "hello" in service.get_suggestions("He")


def test_trending_query_overtakes_batch_leader(profanity_blacklist):
    service = SearchAutocompleteServiceV3(profanity_blacklist, trending_weight=50)

    for _ in range(20):
        service.add_query_log("apple", timestamp=T_OLD)
    for _ in range(5):
        service.add_query_log("applestore", timestamp=T_OLD)
    for _ in range(3):
        service.add_query_log("applestore", timestamp=T_NOW)

    service.rebuild_trie()

    # Batch view: apple 20 beats applestore 8.
    plain = service.get_suggestions("app")
    assert plain[0] == "apple"

    # Blended at T_NOW: apple = 20 + 50*0 = 20;
    # applestore = 8 + 50*3 = 158 -> trending spike wins.
    blended = service.get_blended_suggestions("app", timestamp=T_NOW)
    assert blended[0] == "applestore"
    assert blended[1] == "apple"


def test_trending_window_expires_old_queries(profanity_blacklist):
    service = SearchAutocompleteServiceV3(profanity_blacklist, trending_weight=50)

    for _ in range(10):
        service.add_query_log("zoo", timestamp=T_OLD)
    for _ in range(3):
        service.add_query_log("zoom call", timestamp=T_NOW)

    service.rebuild_trie()

    # Inside the window: zoom call = 3 + 50*3 = 153 beats zoo = 10.
    spiking = service.get_blended_suggestions("zo", timestamp=T_NOW)
    assert spiking[0] == "zoom call"

    # One bucket past the window: recent count is 0, batch order returns.
    settled = service.get_blended_suggestions("zo", timestamp=T_EXPIRED)
    assert settled[0] == "zoo"


def test_blended_matches_plain_when_nothing_trending(profanity_blacklist):
    service = SearchAutocompleteServiceV3(profanity_blacklist)

    for _ in range(3):
        service.add_query_log("apple", timestamp=T_OLD)
    for _ in range(4):
        service.add_query_log("app", timestamp=T_OLD)
    for _ in range(2):
        service.add_query_log("application", timestamp=T_OLD)

    service.rebuild_trie()

    # All counts are far outside the window, so blending changes nothing.
    assert service.get_blended_suggestions("app", timestamp=T_EXPIRED) == \
        service.get_suggestions("app")


def test_trending_candidates_skip_profanity(profanity_blacklist):
    service = SearchAutocompleteServiceV3(profanity_blacklist)
    # Bypass the add-time filter to prove the read-time defense holds.
    service.aggregator.add_query("badword deals", timestamp=T_NOW)

    service.rebuild_trie()

    assert service.get_blended_suggestions("bad", timestamp=T_NOW) == []


def test_personal_history_boosts_own_queries(profanity_blacklist):
    service = SearchAutocompleteServiceV3(profanity_blacklist, personal_weight=10)

    for _ in range(20):
        service.add_query_log("apple", timestamp=T_OLD)
    for _ in range(3):
        service.record_user_query("u1", "apple pie", timestamp=T_OLD)

    service.rebuild_trie()

    # For u1: apple pie = 3 + 10*3 = 33 beats apple = 20.
    blended = service.get_blended_suggestions("app", timestamp=T_EXPIRED, user_id="u1")
    assert blended[0] == "apple pie"


def test_personal_boost_not_shared_between_users(profanity_blacklist):
    service = SearchAutocompleteServiceV3(profanity_blacklist, personal_weight=10)

    for _ in range(20):
        service.add_query_log("apple", timestamp=T_OLD)
    for _ in range(3):
        service.record_user_query("u1", "apple pie", timestamp=T_OLD)

    service.rebuild_trie()

    # u2 gets no personal boost: apple pie = 3 + 10*0 = 3 loses to apple = 20.
    blended = service.get_blended_suggestions("app", timestamp=T_EXPIRED, user_id="u2")
    assert blended[0] == "apple"


def test_user_history_evicts_oldest_beyond_cap(profanity_blacklist):
    service = SearchAutocompleteServiceV3(profanity_blacklist, max_user_queries=3)

    for query in ["xa", "xb", "xc", "xd"]:
        service.record_user_query("u1", query, timestamp=T_OLD)

    service.rebuild_trie()

    # "xa" was evicted, so it scores batch-only (1) while the capped
    # history still boosts xb/xc/xd to 1 + 10 = 11 each (lexicographic tie).
    blended = service.get_blended_suggestions("x", timestamp=T_EXPIRED, user_id="u1")
    assert blended == ["xb", "xc", "xd", "xa"]


def test_shard_router_routes_and_serves(profanity_blacklist):
    router = PrefixShardRouterV3(profanity_blacklist=profanity_blacklist)

    router.add_query_log("apple", timestamp=T_OLD)
    router.add_query_log("mango", timestamp=T_OLD)
    router.rebuild_all()

    # Boundaries a,d,g,j,m,p,s,v,y: 'a' -> shard 0 (a-c), 'm' -> shard 4 (m-o).
    assert router.shard_index("apple") == 0
    assert router.shard_index("mango") == 4

    assert router.get_suggestions("app") == ["apple"]
    assert router.get_suggestions("man") == ["mango"]
    # Each shard only holds its own range's queries.
    assert router.shards[0].get_suggestions("man") == []


def test_shard_router_catch_all_and_empty_prefix(profanity_blacklist):
    router = PrefixShardRouterV3(profanity_blacklist=profanity_blacklist)

    # Non-letter prefixes land on the catch-all (last) shard.
    assert router.shard_index("123abc") == len(router.boundaries) - 1
    router.add_query_log("123abc", timestamp=T_OLD)
    router.rebuild_all()
    assert router.get_suggestions("123") == ["123abc"]

    # Empty prefix is a no-op everywhere.
    assert router.shard_index("") is None
    router.add_query_log("", timestamp=T_OLD)
    assert router.get_suggestions("") == []
    assert router.get_blended_suggestions("", timestamp=T_NOW) == []


# ---------------------------------------------------------------------------
# v3-only tests: one or more per improvement.
# ---------------------------------------------------------------------------

# Improvement #1: bounded heavy-hitter memory (Space-Saving).

def test_summary_exact_within_capacity():
    summary = SpaceSavingSummary(4)
    for _ in range(5):
        summary.add("hot")
    summary.add("warm")

    assert len(summary) == 2
    assert summary.estimate("hot") == 5
    assert summary.estimate("warm") == 1
    assert summary.evictions == 0


def test_summary_bounded_and_heavy_hitter_survives():
    summary = SpaceSavingSummary(3)
    for query in ["a", "b", "c", "d", "e", "f", "g"]:
        summary.add(query)  # 7 distinct singles at cap 3 -> 4 evictions
    for _ in range(5):
        summary.add("hot")

    assert len(summary) == 3, "summary stays bounded"
    assert summary.evictions > 0
    # "hot" inserted once (at min+1) then incremented 4 more times; its
    # estimate is at least its true count of 5.
    assert summary.estimate("hot") >= 5


def test_aggregator_memory_bounded_under_spray():
    aggregator = QueryAggregatorV3(bucket_seconds=60, window_buckets=5,
                                   max_tracked_queries=4)
    for i in range(50):
        aggregator.add_query("spray%d" % i, timestamp=T_NOW)

    assert len(aggregator.totals) <= 4
    assert len(aggregator.buckets[T_NOW // 60]) <= 4
    assert aggregator.total_evictions > 0
    assert aggregator.bucket_evictions > 0
    assert len(aggregator.get_aggregated_frequencies()) <= 4
    assert len(aggregator.get_trending_counts(T_NOW)) <= 4


def test_spike_still_detectable_with_bounded_trending(profanity_blacklist):
    # The interviewer probe (1000x spike in 5 minutes) with a tiny cap:
    # the spiking query is the heavy hitter, so Space-Saving keeps it.
    service = SearchAutocompleteServiceV3(profanity_blacklist,
                                          trending_weight=50,
                                          max_tracked_queries=3)
    for _ in range(20):
        service.add_query_log("apple", timestamp=T_OLD)
    for i in range(10):
        service.add_query_log("applejunk%d" % i, timestamp=T_NOW)  # spray
    for _ in range(6):
        service.add_query_log("applestore", timestamp=T_NOW)  # the spike

    service.rebuild_trie()

    blended = service.get_blended_suggestions("app", timestamp=T_NOW)
    assert blended[0] == "applestore", "heavy hitter keeps its trending boost"


# Improvement #2: edge-style bounded prefix cache.

def test_cache_hit_replays_identical_results(profanity_blacklist):
    service = SearchAutocompleteServiceV3(profanity_blacklist)
    for _ in range(4):
        service.add_query_log("apple", timestamp=T_NOW)
    service.rebuild_trie()

    first = service.get_blended_suggestions("app", timestamp=T_NOW)
    second = service.get_blended_suggestions("app", timestamp=T_NOW)

    assert first == second == ["apple"]
    assert service.cache_misses == 1
    assert service.cache_hits == 1


def test_cache_invalidated_by_new_write(profanity_blacklist):
    service = SearchAutocompleteServiceV3(profanity_blacklist, trending_weight=50)
    for _ in range(4):
        service.add_query_log("apple", timestamp=T_OLD)
    service.rebuild_trie()

    service.get_blended_suggestions("app", timestamp=T_NOW)  # miss, cached
    assert service.cache_hits == 0

    # Any new logged query conservatively purges cached blends.
    for _ in range(3):
        service.add_query_log("applestore", timestamp=T_NOW)

    blended = service.get_blended_suggestions("app", timestamp=T_NOW)
    assert service.cache_misses == 2
    assert blended[0] == "applestore", "no stale reads after a write"


def test_cache_expires_at_bucket_roll(profanity_blacklist):
    service = SearchAutocompleteServiceV3(profanity_blacklist)
    service.add_query_log("apple", timestamp=T_NOW)
    service.rebuild_trie()

    service.get_blended_suggestions("app", timestamp=T_NOW)      # miss
    service.get_blended_suggestions("app", timestamp=T_NOW + 60)  # new bucket

    assert service.cache_hits == 0
    assert service.cache_misses == 2


def test_cache_bounded_and_personalized_bypass(profanity_blacklist):
    service = SearchAutocompleteServiceV3(profanity_blacklist,
                                          max_cached_prefixes=3)
    for i in range(10):
        service.add_query_log("query%d" % i, timestamp=T_NOW)
    service.rebuild_trie()

    for i in range(10):
        service.get_blended_suggestions("query%d" % i, timestamp=T_NOW)
    assert service.cached_prefix_count() <= 3
    assert service.cache_hits == 0
    assert service.cache_misses == 10

    # Personalized calls never populate or consult the cache.
    service.get_blended_suggestions("query1", timestamp=T_NOW, user_id="u1")
    service.get_blended_suggestions("query1", timestamp=T_NOW, user_id="u1")
    assert service.cached_prefix_count() <= 3
    assert service.cache_hits == 0
    assert service.cache_misses == 10


def test_cache_invalidated_on_rebuild(profanity_blacklist):
    service = SearchAutocompleteServiceV3(profanity_blacklist)
    service.add_query_log("apple", timestamp=T_NOW)
    service.rebuild_trie()
    assert service.get_blended_suggestions("app", timestamp=T_NOW) == ["apple"]

    for _ in range(3):
        service.add_query_log("app", timestamp=T_NOW)
    service.rebuild_trie()

    blended = service.get_blended_suggestions("app", timestamp=T_NOW)
    assert blended[0] == "app", "rebuilt trie is what the cache serves"


# Improvement #3: adaptive two-level sharding for skewed prefixes.

def _skewed_router(profanity_blacklist, threshold=5):
    router = PrefixShardRouterV3(profanity_blacklist=profanity_blacklist,
                                 shard_split_threshold=threshold)
    # Ten distinct 's*' queries with varied second characters -> hot 's' range.
    for i in range(10):
        second = chr(ord('a') + i)
        for _ in range(3):
            router.add_query_log("s%s%d" % (second, i), timestamp=T_OLD)
    # A couple of queries elsewhere stay unsplit.
    for _ in range(2):
        router.add_query_log("mango", timestamp=T_OLD)
    return router


def test_shard_splits_on_skew(profanity_blacklist):
    router = _skewed_router(profanity_blacklist)
    hot_index = router.shard_index("sa0")
    assert not router.is_split(hot_index)

    router.rebuild_all()

    assert router.is_split(hot_index), "hot range split at rebuild"
    assert router.shard_splits == 1
    assert router.split_child_count(hot_index) >= 10
    # The 'm' range stayed whole.
    assert not router.is_split(router.shard_index("mango"))

    # Every query is findable through the router after the split.
    for i in range(10):
        second = chr(ord('a') + i)
        query = "s%s%d" % (second, i)
        assert router.get_suggestions(query) == [query]
    assert router.get_suggestions("man") == ["mango"]


def test_split_preserves_trending_and_history(profanity_blacklist):
    router = PrefixShardRouterV3(profanity_blacklist=profanity_blacklist,
                                 shard_split_threshold=5,
                                 trending_weight=50, personal_weight=10)
    for i in range(6):
        second = chr(ord('a') + i)
        router.add_query_log("s%s%d" % (second, i), timestamp=T_OLD)
    for _ in range(20):
        router.add_query_log("sapple", timestamp=T_OLD)
    for _ in range(3):
        router.add_query_log("sapplestore", timestamp=T_NOW)
    router.record_user_query("u1", "sapple pie", timestamp=T_OLD)

    router.rebuild_all()
    hot_index = router.shard_index("sapple")
    assert router.is_split(hot_index)

    # Trending spike survives redistribution.
    blended = router.get_blended_suggestions("sap", timestamp=T_NOW)
    assert blended[0] == "sapplestore"
    # Personal history survives redistribution.
    personal = router.get_blended_suggestions("sap", timestamp=T_EXPIRED,
                                              user_id="u1")
    assert "sapple pie" in personal


def test_no_split_below_threshold(profanity_blacklist):
    router = PrefixShardRouterV3(profanity_blacklist=profanity_blacklist,
                                 shard_split_threshold=100)
    router.add_query_log("apple", timestamp=T_OLD)
    router.add_query_log("mango", timestamp=T_OLD)
    router.rebuild_all()

    assert router.shard_splits == 0
    assert router.get_suggestions("app") == ["apple"]
    assert router.get_suggestions("man") == ["mango"]


def test_single_character_queries_route_to_catch_all_child(profanity_blacklist):
    router = PrefixShardRouterV3(profanity_blacklist=profanity_blacklist,
                                 shard_split_threshold=5)
    for i in range(10):
        second = chr(ord('a') + i)
        router.add_query_log("s%s%d" % (second, i), timestamp=T_OLD)
    router.add_query_log("s", timestamp=T_OLD)  # no second character

    router.rebuild_all()
    hot_index = router.shard_index("s")
    assert router.is_split(hot_index)
    assert router.get_suggestions("s") != []
    assert "s" in router.get_suggestions("s")


# ---------------------------------------------------------------------------
# Round-2 review regressions.
# ---------------------------------------------------------------------------

def _ab_router(profanity_blacklist, threshold):
    router = PrefixShardRouterV3(profanity_blacklist=profanity_blacklist,
                                 shard_split_threshold=threshold)
    for query, count in [("apple", 5), ("amazon", 4), ("angry", 3),
                         ("a", 1), ("banana", 2)]:
        for _ in range(count):
            router.add_query_log(query, timestamp=T_OLD)
            router.record_user_query("u1", query, timestamp=T_NOW)
    router.rebuild_all()
    # A trending-only spike added AFTER any split.
    for _ in range(10):
        router.add_query_log("avocado", timestamp=T_NOW)
    return router


def test_one_char_prefix_equivalent_across_split(profanity_blacklist):
    """After a shard split, a 1-character prefix must see the union of all
    second-character children, identical to an unsplit router. Probe data
    from the round-1 review: apple x5, amazon x4, angry x3, "a" x1,
    banana x2, threshold 2."""
    split = _ab_router(profanity_blacklist, threshold=2)
    whole = _ab_router(profanity_blacklist, threshold=None)
    assert split.is_split(split.shard_index("a"))
    assert not whole.is_split(whole.shard_index("a"))

    # banana is in the same shard but not under prefix "a"; it must NOT
    # appear (and does not in either router).
    expected_batch = ["apple", "amazon", "angry", "a"]
    assert whole.get_suggestions("a") == expected_batch
    assert split.get_suggestions("a") == expected_batch, \
        "1-char prefix must merge every split child, not only the catch-all"

    for user_id in (None, "u1"):
        assert split.get_blended_suggestions("a", timestamp=T_NOW,
                                             user_id=user_id) == \
            whole.get_blended_suggestions("a", timestamp=T_NOW,
                                          user_id=user_id)
    assert split.get_blended_suggestions("a", timestamp=T_NOW)[0] == "avocado"


def test_cache_store_race_skips_stale_entry(profanity_blacklist, monkeypatch):
    """A write landing between the cache tag capture and the store must not
    be cached as fresh: nothing is stored, the race is counted, and the
    next read recomputes and caches against the new version."""
    service = SearchAutocompleteServiceV3(profanity_blacklist=profanity_blacklist)
    for _ in range(5):
        service.add_query_log("apple", timestamp=T_OLD)
    service.rebuild_trie()

    original = service._compute_blended
    calls = {"n": 0}

    def racing_compute(clean_prefix, timestamp, user_id):
        if calls["n"] == 0:
            service.add_query_log("avocado", timestamp=T_NOW)  # mid-compute write
        calls["n"] += 1
        return original(clean_prefix, timestamp, user_id)

    monkeypatch.setattr(service, "_compute_blended", racing_compute)
    first = service.get_blended_suggestions("app", timestamp=T_NOW)
    assert first == ["apple"]
    assert service.cache_races_skipped == 1
    assert service.cached_prefix_count() == 0, "racing result must not be stored"

    monkeypatch.setattr(service, "_compute_blended", original)
    second = service.get_blended_suggestions("app", timestamp=T_NOW)
    assert second == ["apple"]
    assert service.cached_prefix_count() == 1, "clean recompute caches again"
    service.get_blended_suggestions("app", timestamp=T_NOW)
    assert service.cache_hits == 1
