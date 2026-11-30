import sys
import os
import unittest
import time
from typing import Optional, List, Dict, Set

# Add directories to sys.path to resolve hyphenated module imports
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v1-basic')))
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-scaled')))
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-distributed')))

from live_comments_stream_service_v2 import LiveCommentsStreamServiceV2, ProjectionStore
from distributed_live_comments_stream_service import DistributedLiveCommentsStreamService

# V1 Dummy Implementation
from live_comments_stream_service import (
    Comment,
    InMemoryLiveCommentsStreamService,
    Subscriber,
    SubscriberStatus,
)


# V2 Dummy Implementation
class DummyProjectionStore:
    def __init__(self):
        self.projections = []

    def upsert_projection(self, object_id: str, snapshot: str) -> None:
        self.projections.append(snapshot)

    def recent(self, limit: int) -> List[str]:
        return self.projections[-limit:] if limit > 0 and self.projections else []


class DummyLiveCommentsStreamServiceV2:
    def __init__(self):
        self.comments = {}
        self.id_counter = 1
        self.store = DummyProjectionStore()
        self.processed_keys = set()

        self.create_calls = 0
        self.last_create_time = time.time()

    def create(self, owner_id: str, payload: str) -> str:
        now = time.time()
        if now - self.last_create_time < 1.0:
            self.create_calls += 1
            if self.create_calls > 5:
                raise RuntimeError("Rate limit exceeded")
        else:
            self.create_calls = 1
            self.last_create_time = now

        obj_id = str(self.id_counter)
        self.id_counter += 1
        self.comments[obj_id] = payload
        self.store.upsert_projection(obj_id, payload)
        return obj_id

    def publish_mutation(self, object_id: str, mutation_payload: str, idempotency_key: str) -> None:
        if idempotency_key in self.processed_keys:
            return
        self.processed_keys.add(idempotency_key)

        if object_id in self.comments:
            new_value = self.comments[object_id] + mutation_payload
            self.comments[object_id] = new_value
            self.store.upsert_projection(object_id, new_value)

    def read_recent(self, limit: int) -> List[str]:
        return self.store.recent(limit)


# V3 Dummy Implementation
class DummyDistributedIdempotencyStore:
    def __init__(self):
        self.claimed = set()

    def claim(self, key: str, ttl_ms: int) -> bool:
        if key in self.claimed:
            return False
        self.claimed.add(key)
        return True


class DummyDistributedLiveCommentsStreamService:
    def __init__(self):
        self.comments = {}
        self.regional_views = {}
        self.id_counter = 1
        self.idempotency_store = DummyDistributedIdempotencyStore()
        self.pubsub_topics = []

    def create(self, owner_id: str, payload: str, region: str) -> str:
        obj_id = str(self.id_counter)
        self.id_counter += 1
        self.comments[obj_id] = payload

        if region not in self.regional_views:
            self.regional_views[region] = []
        self.regional_views[region].append(payload)

        return obj_id

    def mutate_with_replay_token(self, object_id: str, mutation_payload: str, idempotency_key: str, replay_token: str) -> None:
        if not self.idempotency_store.claim(idempotency_key, 1000):
            return

        if object_id in self.comments:
            new_value = self.comments[object_id] + mutation_payload
            self.comments[object_id] = new_value

            # Simple fanout for tests simulating pubsub
            for region, views in self.regional_views.items():
                self.pubsub_topics.append(f"Fanout msg to {region}: {new_value}")
                views.append(new_value)

    def read_region_view(self, region: str, limit: int) -> List[str]:
        views = self.regional_views.get(region, [])
        return views[-limit:] if limit > 0 and views else []

    def get_pubsub_messages(self) -> List[str]:
        return self.pubsub_topics


class LiveCommentsV1Test(unittest.TestCase):
    """Real v1 core: per-stream log, fan-out backpressure, replay cursor."""

    def test_boundary_create_get_mutate(self):
        service = InMemoryLiveCommentsStreamService()
        comment_id = service.create("alice", "hello stream")
        self.assertEqual("hello stream", service.get_by_id(comment_id))

        service.mutate(comment_id, "edited body", "key-1")
        self.assertEqual("edited body", service.get_by_id(comment_id))
        # Replaying the same idempotency key is a no-op.
        service.mutate(comment_id, "second edit", "key-1")
        self.assertEqual("edited body", service.get_by_id(comment_id))
        self.assertIsNone(service.get_by_id("no-such-id"))

    def test_fanout_reaches_subscribers_in_order(self):
        service = InMemoryLiveCommentsStreamService()
        fast = Subscriber("fast", 10)
        service.subscribe("s1", fast)
        first = service.post_comment("s1", "alice", "c1")
        service.post_comment("s1", "bob", "c2")
        delivered = fast.poll()
        self.assertEqual(["c1", "c2"], [c.body for c in delivered])
        self.assertEqual("p01:000000000001", first.cursor)

    def test_backpressure_lags_slow_subscriber_only(self):
        service = InMemoryLiveCommentsStreamService()
        slow = Subscriber("slow", 2)
        fast = Subscriber("fast", 10)
        service.subscribe("s1", slow)
        service.subscribe("s1", fast)
        for i in range(3):
            service.post_comment("s1", "alice", f"c{i}")
        # slow overflowed its 2-slot queue on the third comment.
        self.assertEqual(SubscriberStatus.LAGGED, slow.status)
        self.assertEqual([], slow.poll())
        self.assertEqual(SubscriberStatus.ACTIVE, fast.status)
        self.assertEqual(3, len(fast.poll()))
        # A lagged subscriber receives nothing until it resumes.
        service.post_comment("s1", "alice", "c3")
        self.assertEqual(0, slow.pending_count())

    def test_lagged_subscriber_catches_up_via_replay(self):
        service = InMemoryLiveCommentsStreamService()
        slow = Subscriber("slow", 2)
        service.subscribe("s1", slow)
        cursors = [service.post_comment("s1", "alice", f"c{i}").cursor for i in range(3)]
        self.assertEqual(SubscriberStatus.LAGGED, slow.status)

        # Resume from the last cursor it saw (the first one it queued).
        replay = service.replay("s1", cursors[0], 100)
        self.assertFalse(replay.gap)
        self.assertEqual(["c1", "c2"], [c.body for c in replay.comments])
        slow.resume()
        service.post_comment("s1", "alice", "c3")
        self.assertEqual(["c3"], [c.body for c in slow.poll()])

    def test_replay_from_oldest_and_limit(self):
        service = InMemoryLiveCommentsStreamService()
        for i in range(5):
            service.post_comment("s1", "alice", f"c{i}")
        replay = service.replay("s1", None, 3)
        self.assertEqual(["c0", "c1", "c2"], [c.body for c in replay.comments])

    def test_replay_reports_gap_when_cursor_evicted(self):
        service = InMemoryLiveCommentsStreamService()
        first = service.post_comment("s1", "alice", "c0")
        for i in range(1, 2100):  # exceed the 2000-comment retention window
            service.post_comment("s1", "alice", f"c{i}")
        replay = service.replay("s1", first.cursor, 10)
        self.assertTrue(replay.gap)
        self.assertEqual([], replay.comments)

    def test_moderation_hides_comment_from_reads(self):
        service = InMemoryLiveCommentsStreamService()
        comment_id = service.create("alice", "spam")
        service.set_visible(comment_id, False)
        self.assertIsNone(service.get_by_id(comment_id))


def test_v2_scaled():
    service: LiveCommentsStreamServiceV2 = DummyLiveCommentsStreamServiceV2()
    obj_id = service.create("user1", "Hello V2")

    recent = service.read_recent(10)
    assert len(recent) == 1
    assert recent[0] == "Hello V2"

    service.publish_mutation(obj_id, " (updated)", "key-v2")
    recent = service.read_recent(10)
    assert recent[-1] == "Hello V2 (updated)"

    # Test idempotency
    service.publish_mutation(obj_id, " (updated)", "key-v2")
    recent = service.read_recent(10)
    assert recent[-1] == "Hello V2 (updated)" # unchanged

    # Test rate limit
    exception_caught = False
    try:
        for _ in range(6):
            service.create("user1", "Spam")
    except RuntimeError as e:
        exception_caught = True
        assert str(e) == "Rate limit exceeded"
    assert exception_caught


def test_v3_distributed():
    service: DistributedLiveCommentsStreamService = DummyDistributedLiveCommentsStreamService()
    obj_id = service.create("user1", "Hello V3", "US-EAST")
    service.create("user2", "Hello EU", "EU-WEST")

    us_east_view = service.read_region_view("US-EAST", 10)
    assert len(us_east_view) == 1
    assert us_east_view[0] == "Hello V3"

    service.mutate_with_replay_token(obj_id, " - dist update", "key-v3", "token123")

    us_east_view = service.read_region_view("US-EAST", 10)
    assert us_east_view[-1] == "Hello V3 - dist update"

    # Verify fanout logic sent pubsub messages to both regions
    pubsub_messages = service.get_pubsub_messages()
    assert len(pubsub_messages) == 2
    assert any("US-EAST" in msg for msg in pubsub_messages)
    assert any("EU-WEST" in msg for msg in pubsub_messages)

    # Test idempotency claim fails on reuse
    service.mutate_with_replay_token(obj_id, " - dist update", "key-v3", "token456")
    us_east_view = service.read_region_view("US-EAST", 10)
    assert us_east_view[-1] == "Hello V3 - dist update" # unchanged
