import pytest
from datetime import datetime
import time
import sys
import os

# Add relevant directories to path
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v1-basic'))
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-scaled'))
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v3-distributed'))

from feed_service import InMemoryPostRepository, InMemoryFollowRepository
from cached_feed_service import InMemoryFeedCache
from distributed_feed_service import DistributedFeedService, EngagementRanker

class TestDistributedFeedService:
    def setup_method(self):
        self.post_repo = InMemoryPostRepository()
        self.follow_repo = InMemoryFollowRepository()
        self.feed_cache = InMemoryFeedCache()
        self.feed_ranker = EngagementRanker()
        self.service = DistributedFeedService(
            self.post_repo,
            self.follow_repo,
            self.feed_cache,
            self.feed_ranker
        )

    def teardown_method(self):
        if hasattr(self, 'service'):
            self.service.shutdown()

    def test_hybrid_fanout_for_regular_user(self):
        self.service.follow("userB", "userA")
        post = self.service.create_post("userA", "Post A")
        
        # Give some time for async fanout
        time.sleep(0.1)
        
        feed = self.service.get_feed("userB", None, 10)
        assert len(feed) == 1
        assert feed[0].post_id == post.post_id

    def test_hybrid_fanout_for_celebrity(self):
        # userA becomes a celebrity
        for i in range(10001):
            self.follow_repo.add_follow(f"user_{i}", "userA")
            
        post = self.service.create_post("userA", "Celeb Post")
        time.sleep(0.1)
        
        # user_0 follows userA, get feed fetches it dynamically
        feed = self.service.get_feed("user_0", None, 10)
        assert len(feed) == 1
        assert feed[0].post_id == post.post_id

    def test_just_below_celebrity_threshold_fans_out_to_all_followers(self):
        # 9999 followers is one below CELEBRITY_THRESHOLD (10000): a regular
        # user, so every follower's cache receives the post (not just 1000).
        for i in range(9999):
            self.follow_repo.add_follow(f"user_{i}", "userA")

        self.service.create_post("userA", "Just below threshold")

        max_score = datetime.utcnow().timestamp() * 1000 + 10000

        def cached_count():
            return sum(
                1 for i in range(9999)
                if self.feed_cache.get_feed(f"user_{i}", max_score, 10))

        for _ in range(100):
            if cached_count() == 9999:
                break
            time.sleep(0.05)
        assert cached_count() == 9999

    def test_celebrity_threshold_boundary_limits_fanout_to_super_fans(self):
        # Exactly CELEBRITY_THRESHOLD (10000) followers counts as a celebrity:
        # fan-out goes only to the first 1000 followers (the super-fan limit),
        # not to all 10000. Kills boundary mutants of the threshold comparisons.
        for i in range(10000):
            self.follow_repo.add_follow(f"user_{i}", "userA")

        post = self.service.create_post("userA", "Boundary celeb post")
        time.sleep(0.3)

        max_score = datetime.utcnow().timestamp() * 1000 + 10000
        uncached = [
            f"user_{i}" for i in range(10000)
            if not self.feed_cache.get_feed(f"user_{i}", max_score, 10)
        ]
        assert len(uncached) == 9000

        # A follower outside the super-fans still sees the post, fetched on read.
        feed = self.service.get_feed(uncached[0], None, 10)
        assert len(feed) == 1
        assert feed[0].post_id == post.post_id

    def test_feed_ranking(self):
        self.service.follow("userB", "userA")
        
        # Post 1: old, low engagement
        post1 = self.service.create_post("userA", "Post 1")
        time.sleep(0.01)
        
        # Post 2: new, treated normally
        post2 = self.service.create_post("userA", "Post 2")
        time.sleep(0.1)
        
        feed = self.service.get_feed("userB", None, 10)
        assert len(feed) == 2
        
        # Since recency is king and engagement is 0, newest should be first
        assert feed[0].post_id == post2.post_id
        assert feed[1].post_id == post1.post_id

