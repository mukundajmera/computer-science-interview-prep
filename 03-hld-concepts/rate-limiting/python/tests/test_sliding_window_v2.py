"""
Tests for the v2 SlidingWindowRateLimiter: per-user sliding window counter,
weighted previous window, retry-after and statistics.

The module reads time.time() directly, so each test swaps the module's
``time`` for a fake clock. That makes every window position exact and the
tests never sleep.
"""

import importlib.util
import os
import types
import unittest

_HERE = os.path.dirname(os.path.abspath(__file__))
_PATH = os.path.join(_HERE, '..', 'v2-realistic', 'sliding_window.py')
_spec = importlib.util.spec_from_file_location('sliding_window_v2', _PATH)
sliding_window_v2 = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(sliding_window_v2)

SlidingWindowRateLimiter = sliding_window_v2.SlidingWindowRateLimiter


class FakeClock:
    """Controllable replacement for the time module (seconds)."""

    def __init__(self, start=1000.0):
        self.now = start

    def time(self):
        return self.now

    def advance(self, seconds):
        self.now += seconds


class TestSlidingWindowRateLimiterV2(unittest.TestCase):

    def setUp(self):
        self.clock = FakeClock()
        self._real_time = sliding_window_v2.time
        sliding_window_v2.time = types.SimpleNamespace(time=self.clock.time)

    def tearDown(self):
        sliding_window_v2.time = self._real_time

    def test_allows_up_to_max_then_rejects_with_remaining_counts(self):
        limiter = SlidingWindowRateLimiter(max_requests=3, window_seconds=10)
        results = [limiter.try_acquire("u") for _ in range(4)]
        self.assertEqual([r.allowed for r in results], [True, True, True, False])
        self.assertEqual([r.remaining for r in results], [2, 1, 0, 0])
        self.assertTrue(all(r.limit == 3 for r in results))
        self.assertEqual(results[0].retry_after_ms, 0)
        # Pinned as current behavior: retry_after is the previous-window
        # weight times the window, which is a full 10000ms at the start.
        self.assertEqual(results[3].retry_after_ms, 10000)

    def test_users_have_independent_windows(self):
        limiter = SlidingWindowRateLimiter(max_requests=1, window_seconds=10)
        self.assertTrue(limiter.try_acquire("alice").allowed)
        self.assertFalse(limiter.try_acquire("alice").allowed)
        self.assertTrue(limiter.try_acquire("bob").allowed)

    def test_previous_window_is_weighted_by_overlap(self):
        limiter = SlidingWindowRateLimiter(max_requests=10, window_seconds=10)
        for _ in range(10):
            self.assertTrue(limiter.try_acquire("u").allowed)
        self.assertFalse(limiter.try_acquire("u").allowed)
        # 15s later the window slid once: 5s into the new window, so the
        # previous 10 requests count as 10 * 0.5 = 5.
        self.clock.advance(15)
        first = limiter.try_acquire("u")
        self.assertTrue(first.allowed)
        self.assertEqual(first.remaining, 4)  # int(10 - 5 - 1)
        # Weighted counts 6, 7, 8, 9 are still under 10: four more pass.
        for _ in range(4):
            self.assertTrue(limiter.try_acquire("u").allowed)
        rejected = limiter.try_acquire("u")  # weighted count is now 10
        self.assertFalse(rejected.allowed)
        self.assertEqual(rejected.retry_after_ms, 5000)  # 0.5 * 10000

    def test_exact_window_boundary_still_counts_previous_in_full(self):
        limiter = SlidingWindowRateLimiter(max_requests=2, window_seconds=10)
        self.assertTrue(limiter.try_acquire("u").allowed)
        self.assertTrue(limiter.try_acquire("u").allowed)
        # Exactly one window later the slide happens, but the new window has
        # just started, so the previous window still has weight 1.0.
        self.clock.advance(10)
        blocked = limiter.try_acquire("u")
        self.assertFalse(blocked.allowed)
        self.assertEqual(blocked.retry_after_ms, 10000)

    def test_two_expired_windows_reset_the_user(self):
        limiter = SlidingWindowRateLimiter(max_requests=3, window_seconds=10)
        for _ in range(3):
            limiter.try_acquire("u")
        self.assertFalse(limiter.try_acquire("u").allowed)
        self.clock.advance(15)
        self.assertTrue(limiter.try_acquire("u").allowed)  # slides once: prev=3
        self.clock.advance(30)  # both windows are over
        fresh = limiter.try_acquire("u")
        self.assertTrue(fresh.allowed)
        self.assertEqual(fresh.remaining, 2)  # prev_count reset to 0, not 3

    def test_limit_of_one_rejects_when_weighted_count_equals_limit(self):
        # The check is weighted_count < max, so a count equal to the limit
        # is already rejected (edge case: max_requests=1).
        limiter = SlidingWindowRateLimiter(max_requests=1, window_seconds=60)
        self.assertTrue(limiter.try_acquire("u").allowed)
        self.assertFalse(limiter.try_acquire("u").allowed)

    def test_stats_track_allowed_rejected_and_rate(self):
        limiter = SlidingWindowRateLimiter(max_requests=2, window_seconds=10)
        self.assertEqual(limiter.stats.acceptance_rate, 100.0)  # no traffic
        for _ in range(3):
            limiter.try_acquire("u")
        self.assertEqual(limiter.stats.allowed, 2)
        self.assertEqual(limiter.stats.rejected, 1)
        self.assertAlmostEqual(limiter.stats.acceptance_rate, 200.0 / 3)


if __name__ == '__main__':
    unittest.main()
