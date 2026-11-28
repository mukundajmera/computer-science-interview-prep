"""v3 test suite: ingest routing, SEI chat sync, join rate limiting, and
the v1/v2 scenarios re-run against the v3 classes."""

import sys
import os
import threading

import pytest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..', 'v3-optimized')))

from live_stream_pipeline_v3 import (
    LiveStreamIngestServer,
    AbrTranscoderLadder,
    LiveManifestManager,
    OriginShieldTree,
    IngestRouter,
    SeiTimestampInjector,
    ChatSynchronizer,
    ViewerJoinRateLimiter,
)


# --- Optimization 1: latency-aware global ingest routing -----------------


def make_router():
    latencies = {
        ("creator-za", "af-south-1"): 15.0,
        ("creator-za", "eu-west-1"): 140.0,
        ("creator-za", "us-east-1"): 250.0,
    }
    router = IngestRouter(
        {"af-south-1": 1, "eu-west-1": 1, "us-east-1": 1},
        lambda creator, region: latencies[(creator, region)],
    )
    return router


class TestIngestRouter:
    def test_routes_to_lowest_latency_region(self):
        router = make_router()
        assert router.route("creator-za", "s1") == "af-south-1"
        assert router.region_load("af-south-1") == 1

    def test_full_region_fails_over_to_next_nearest(self):
        router = make_router()
        router.route("creator-za", "s1")  # fills af-south-1 (capacity 1)
        assert router.route("creator-za", "s2") == "eu-west-1"

    def test_unhealthy_region_is_skipped(self):
        router = make_router()
        router.mark_unhealthy("af-south-1")
        router.mark_unhealthy("eu-west-1")
        assert router.route("creator-za", "s1") == "us-east-1"
        router.mark_healthy("af-south-1")
        assert router.route("creator-za", "s2") == "af-south-1"

    def test_all_regions_full_or_down_raises(self):
        router = make_router()
        router.route("creator-za", "s1")
        router.route("creator-za", "s2")
        router.route("creator-za", "s3")
        with pytest.raises(RuntimeError):
            router.route("creator-za", "s4")

    def test_release_frees_the_slot(self):
        router = make_router()
        router.route("creator-za", "s1")
        assert router.release("s1") is True
        assert router.region_load("af-south-1") == 0
        assert router.release("s1") is False
        # The slot is free, so the next stream gets the nearest region again.
        assert router.route("creator-za", "s2") == "af-south-1"

    def test_duplicate_stream_rejected(self):
        router = make_router()
        router.route("creator-za", "s1")
        with pytest.raises(ValueError):
            router.route("creator-za", "s1")

    def test_latency_tie_breaks_on_region_id(self):
        router = IngestRouter(
            {"b-region": 2, "a-region": 2},
            lambda creator, region: 50.0,
        )
        assert router.route("creator", "s1") == "a-region"


# --- Optimization 2: SEI-timestamped chat synchronization ----------------


class TestChatSynchronization:
    def test_sei_stamps_are_aligned_to_the_segment_grid(self):
        injector = SeiTimestampInjector(stream_start_ntp=1000.0, segment_duration_seconds=2.0)
        assert injector.stamp_segment(0) == 1000.0
        assert injector.stamp_segment(3) == 1006.0

    def test_future_message_held_until_video_catches_up(self):
        # PITFALLS.md #3: a viewer with a 5s buffer must not see the
        # spoiler the real-time chat already received.
        chat = ChatSynchronizer()
        chat.post(ntp_ts=1010.0, text="what a goal!")
        # Viewer A (2s buffer, watching position 1004) sees nothing.
        assert chat.renderable(video_position=1004.0) == []
        # Viewer A's video reaches the message's moment: now it renders.
        assert chat.renderable(video_position=1010.0) == ["what a goal!"]

    def test_messages_render_in_timestamp_order_despite_arrival_order(self):
        chat = ChatSynchronizer()
        chat.post(ntp_ts=1006.0, text="later")
        chat.post(ntp_ts=1002.0, text="earlier")
        assert chat.renderable(video_position=1010.0) == ["earlier", "later"]

    def test_each_message_renders_exactly_once(self):
        chat = ChatSynchronizer()
        chat.post(ntp_ts=1002.0, text="hi")
        assert chat.renderable(video_position=1005.0) == ["hi"]
        assert chat.renderable(video_position=1005.0) == []
        assert chat.pending_count == 0

    def test_pending_bound_drops_oldest_and_counts(self):
        chat = ChatSynchronizer(max_pending=3)
        for i in range(5):
            chat.post(ntp_ts=1000.0 + i, text="m{}".format(i))
        assert chat.pending_count == 3
        assert chat.dropped_count == 2
        # The two oldest were dropped; the newest three survive.
        assert chat.renderable(video_position=2000.0) == ["m2", "m3", "m4"]


# --- Optimization 3: viewer-join token-bucket burst protection ----------


class TestViewerJoinRateLimiter:
    def test_burst_up_to_capacity_then_rejected(self):
        now = [0.0]
        limiter = ViewerJoinRateLimiter(burst_capacity=3, refill_per_second=10.0,
                                        clock=lambda: now[0])
        assert [limiter.try_join("s1") for _ in range(3)] == [True, True, True]
        assert limiter.try_join("s1") is False
        assert limiter.rejected_joins == 1

    def test_tokens_refill_with_time(self):
        now = [0.0]
        limiter = ViewerJoinRateLimiter(burst_capacity=2, refill_per_second=10.0,
                                        clock=lambda: now[0])
        assert limiter.try_join("s1") is True
        assert limiter.try_join("s1") is True
        assert limiter.try_join("s1") is False
        now[0] = 0.1  # one token refills at 10/s
        assert limiter.try_join("s1") is True
        assert limiter.try_join("s1") is False

    def test_refill_is_capped_at_burst_capacity(self):
        now = [0.0]
        limiter = ViewerJoinRateLimiter(burst_capacity=2, refill_per_second=10.0,
                                        clock=lambda: now[0])
        now[0] = 100.0  # ages pass; the bucket must not overfill
        assert limiter.try_join("s1") is True
        assert limiter.try_join("s1") is True
        assert limiter.try_join("s1") is False

    def test_buckets_are_per_stream(self):
        now = [0.0]
        limiter = ViewerJoinRateLimiter(burst_capacity=1, refill_per_second=1.0,
                                        clock=lambda: now[0])
        assert limiter.try_join("s1") is True
        assert limiter.try_join("s1") is False
        assert limiter.try_join("s2") is True  # another stream unaffected

    def test_idle_refilled_buckets_evict_at_the_bound(self):
        # Review round 2 (B): eviction must look at PROJECTED tokens -
        # an idle bucket refills over time even though its stored level
        # still shows it partially drained.
        now = [0.0]
        limiter = ViewerJoinRateLimiter(burst_capacity=5, refill_per_second=1.0,
                                        clock=lambda: now[0], max_tracked_streams=3)
        for i in range(10):
            assert limiter.try_join("s{}".format(i)) is True
            assert limiter.tracked_streams() <= 3
            now[0] += 1000.0  # every earlier bucket refills to full
        assert limiter.tracked_streams() == 3

    def test_spray_raid_never_exceeds_the_bound(self):
        # Review round 2 (A): a spray of one-off joins across many
        # distinct streams with a slow refill keeps every bucket below
        # full; the LRU fallback must still hold the bound.
        now = [0.0]
        limiter = ViewerJoinRateLimiter(burst_capacity=5, refill_per_second=0.001,
                                        clock=lambda: now[0], max_tracked_streams=3)
        for i in range(100):
            assert limiter.try_join("spray-{}".format(i)) is True
            assert limiter.tracked_streams() <= 3
        assert limiter.tracked_streams() == 3
        # Trade-off: the evicted stream's burst allowance reset, so its
        # next join starts from a fresh full bucket.
        assert limiter.try_join("spray-0") is True

    def test_invalid_configuration_rejected(self):
        with pytest.raises(ValueError):
            ViewerJoinRateLimiter(burst_capacity=0, refill_per_second=1.0)
        with pytest.raises(ValueError):
            ViewerJoinRateLimiter(burst_capacity=1, refill_per_second=0.0)


# --- v1/v2 parity through the v3 classes ---------------------------------


class TestV2ParityThroughV3:
    def test_ingest_session_tracking(self):
        server = LiveStreamIngestServer()
        assert server.start_session("stream1") is True
        assert server.start_session("stream1") is False
        assert server.is_active("stream1") is True
        assert server.end_session("stream1") is True
        assert server.is_active("stream1") is False

    def test_transcode_failover_with_aligned_keyframes(self):
        ladder = AbrTranscoderLadder(nodes=["gpu-1", "gpu-2"])
        ladder.fail_node("gpu-1")
        output = ladder.transcode_segment_resilient("s1", 3, keyframe_interval_seconds=2.0)
        assert set(output.keys()) == {"1080p", "720p", "480p", "360p"}
        assert all(rend["node"] == "gpu-2" for rend in output.values())
        # Every rendition shares the same aligned IDR boundary (PITFALLS #4).
        assert len({rend["keyframe_ts"] for rend in output.values()}) == 1
        assert output["1080p"]["keyframe_ts"] == 6.0
        ladder.fail_node("gpu-2")
        with pytest.raises(RuntimeError):
            ladder.transcode_segment_resilient("s1", 4)

    def test_manifest_window_and_vod_archive(self):
        manager = LiveManifestManager(window_size=3)
        for i in range(5):
            manager.append_segment("s1", "1080p", "seg_{}.ts".format(i))
        manifest = manager.get_manifest("s1")
        assert [e["url"] for e in manifest] == ["seg_2.ts", "seg_3.ts", "seg_4.ts"]
        vod = manager.archive_vod("s1")
        assert [e["url"] for e in vod] == ["seg_{}.ts".format(i) for i in range(5)]
        assert manager.archive_vod("s1") == vod  # idempotent

    def test_singleflight_collapses_concurrent_misses(self):
        tree = OriginShieldTree(max_tier_entries=10)
        tree.write_to_origin("seg_0.m4s", "payload")
        results = []
        threads = [threading.Thread(target=lambda: results.append(tree.fetch("seg_0.m4s")))
                   for _ in range(20)]
        for t in threads:
            t.start()
        for t in threads:
            t.join()
        assert results == ["payload"] * 20
        assert tree.origin_reads == 1  # 20 viewers, ONE origin read

    def test_lru_bound_evicts_oldest(self):
        tree = OriginShieldTree(max_tier_entries=2)
        for i in range(4):
            tree.write_to_origin("seg_{}".format(i), "data{}".format(i))
        for i in range(4):
            tree.fetch("seg_{}".format(i))
        assert len(tree.l1_cache) <= 2
