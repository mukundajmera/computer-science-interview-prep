"""Unit and concurrency tests for dynamic-config-feature-flag v1-basic."""

import os
import sys
import threading
from typing import List, Optional
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "v1-basic")))

from configuration_store import FeatureFlag  # noqa: E402
from evaluation_context import EvaluationContext  # noqa: E402
from evaluation_strategy import (  # noqa: E402
    AllowlistStrategy,
    BooleanStrategy,
    PercentageRolloutStrategy,
    RuleBasedStrategy,
)
from feature_flag_manager import FeatureFlagManager  # noqa: E402
from flag_observer import FlagObserver  # noqa: E402
from rule_engine import (  # noqa: E402
    LogicalCondition,
    NumericCondition,
    NumericOperator,
    StringCondition,
    StringOperator,
)


class _FakeClock:
    """Deterministic injectable clock so tests never sleep."""

    def __init__(self, initial_millis: int) -> None:
        self._now = initial_millis

    def advance_millis(self, delta: int) -> None:
        self._now += delta

    def __call__(self) -> int:
        return self._now


class _RecordingObserver(FlagObserver):
    def __init__(self) -> None:
        self.events: List[str] = []
        self._lock = threading.Lock()

    def on_update(
        self,
        flag_key: str,
        old_flag: Optional[FeatureFlag],
        new_flag: FeatureFlag,
    ) -> None:
        with self._lock:
            self.events.append(
                "{}:v{}@{}".format(flag_key, new_flag.version, new_flag.updated_at_millis)
            )


class TestFeatureFlagManager(unittest.TestCase):
    """Behavior-identical test suite mirroring FeatureFlagManagerTest.java."""

    def setUp(self) -> None:
        FeatureFlagManager.reset_instance()
        self.fake_clock = _FakeClock(1700000000000)
        self.manager = FeatureFlagManager.get_instance(clock=self.fake_clock)

    def tearDown(self) -> None:
        FeatureFlagManager.reset_instance()

    def test_boolean_flag_on_and_off(self) -> None:
        ctx = EvaluationContext("user-1")
        self.manager.update_flag("kill-switch", BooleanStrategy(True))
        self.assertTrue(self.manager.evaluate("kill-switch", ctx, False))

        self.manager.update_flag("kill-switch", BooleanStrategy(False))
        self.assertFalse(self.manager.evaluate("kill-switch", ctx, True))

    def test_allowlist_hit_and_miss(self) -> None:
        self.manager.update_flag("beta-ui", AllowlistStrategy(["user-1", "user-42"]))

        self.assertTrue(self.manager.evaluate("beta-ui", EvaluationContext("user-42"), False))
        self.assertFalse(self.manager.evaluate("beta-ui", EvaluationContext("user-99"), True))

    def test_allowlist_missing_user_id_returns_default(self) -> None:
        self.manager.update_flag("beta-ui", AllowlistStrategy(["user-1"]))

        self.assertTrue(self.manager.evaluate("beta-ui", EvaluationContext(None), True))
        self.assertFalse(self.manager.evaluate("beta-ui", None, False))

    def test_percentage_rollout_fixed_sha256_test_vectors(self) -> None:
        self.assertEqual(83, PercentageRolloutStrategy.compute_bucket("new-checkout", "user-1"))
        self.assertEqual(0, PercentageRolloutStrategy.compute_bucket("new-checkout", "user-42"))
        self.assertEqual(
            29, PercentageRolloutStrategy.compute_bucket("dark-mode", "alice@example.com")
        )
        self.assertEqual(60, PercentageRolloutStrategy.compute_bucket("search-v2", "user-999"))

    def test_percentage_rollout_stability_and_boundaries(self) -> None:
        self.manager.update_flag("dark-mode", PercentageRolloutStrategy("dark-mode", 30))
        alice = EvaluationContext("alice@example.com")  # bucket 29

        for _ in range(50):
            self.assertTrue(self.manager.evaluate("dark-mode", alice, False))

        self.manager.update_flag("dark-mode", PercentageRolloutStrategy("dark-mode", 29))
        self.assertFalse(self.manager.evaluate("dark-mode", alice, True))

        self.manager.update_flag("new-checkout", PercentageRolloutStrategy("new-checkout", 0))
        self.assertFalse(
            self.manager.evaluate("new-checkout", EvaluationContext("user-42"), True)
        )

        self.manager.update_flag("new-checkout", PercentageRolloutStrategy("new-checkout", 100))
        self.assertTrue(
            self.manager.evaluate("new-checkout", EvaluationContext("user-1"), False)
        )

    def test_percentage_rollout_distribution_over_1000_synthetic_users(self) -> None:
        self.manager.update_flag("gradual-search", PercentageRolloutStrategy("gradual-search", 30))
        enabled_count = sum(
            1
            for i in range(1000)
            if self.manager.evaluate(
                "gradual-search", EvaluationContext("synthetic-user-{}".format(i)), False
            )
        )
        self.assertGreaterEqual(enabled_count, 240)
        self.assertLessEqual(enabled_count, 360)

    def test_percentage_rollout_invalid_bounds_rejected(self) -> None:
        with self.assertRaises(ValueError):
            PercentageRolloutStrategy("flag", -1)
        with self.assertRaises(ValueError):
            PercentageRolloutStrategy("flag", 101)

    def test_rule_evaluation_nested_and_or_not(self) -> None:
        region_rule = LogicalCondition.or_any(
            StringCondition("country", StringOperator.EQUALS, "US"),
            StringCondition("country", StringOperator.IN, target_values=["CA", "UK"]),
        )
        version_rule = NumericCondition(
            "appVersion", NumericOperator.GREATER_THAN_OR_EQUAL, 2.0
        )
        not_blocked = LogicalCondition.negate(
            StringCondition("tier", StringOperator.EQUALS, "blocked")
        )
        composite = LogicalCondition.and_all(region_rule, version_rule, not_blocked)

        self.manager.update_flag("smart-feed", RuleBasedStrategy(composite))

        matching_us = EvaluationContext(
            "u1", {"country": "US", "appVersion": 2.1, "tier": "standard"}
        )
        matching_uk = EvaluationContext(
            "u2", {"country": "UK", "appVersion": 2.0, "tier": "pro"}
        )
        blocked_user = EvaluationContext(
            "u3", {"country": "US", "appVersion": 3.0, "tier": "blocked"}
        )
        old_version = EvaluationContext(
            "u4", {"country": "CA", "appVersion": 1.9, "tier": "pro"}
        )
        wrong_country = EvaluationContext(
            "u5", {"country": "DE", "appVersion": 3.0, "tier": "pro"}
        )

        self.assertTrue(self.manager.evaluate("smart-feed", matching_us, False))
        self.assertTrue(self.manager.evaluate("smart-feed", matching_uk, False))
        self.assertFalse(self.manager.evaluate("smart-feed", blocked_user, True))
        self.assertFalse(self.manager.evaluate("smart-feed", old_version, True))
        self.assertFalse(self.manager.evaluate("smart-feed", wrong_country, True))

    def test_rule_string_regex_and_missing_attribute_handling(self) -> None:
        rule = LogicalCondition.and_all(
            StringCondition("email", StringOperator.MATCHES_REGEX, r"^.+@example\.com$"),
            NumericCondition("age", NumericOperator.LESS_THAN, 65),
        )
        self.manager.update_flag("internal-preview", RuleBasedStrategy(rule))

        valid = EvaluationContext("u1", {"email": "dev@example.com", "age": 30})
        missing_age = EvaluationContext("u2", {"email": "dev@example.com"})

        self.assertTrue(self.manager.evaluate("internal-preview", valid, False))
        self.assertFalse(self.manager.evaluate("internal-preview", missing_age, True))
        self.assertTrue(self.manager.evaluate("internal-preview", None, True))

    def test_unknown_flag_returns_caller_default(self) -> None:
        ctx = EvaluationContext("user-1")
        self.assertTrue(self.manager.evaluate("does-not-exist", ctx, True))
        self.assertFalse(self.manager.evaluate("does-not-exist", ctx, False))
        self.assertTrue(self.manager.evaluate(None, ctx, True))

    def test_update_notifies_observers_and_uses_injectable_clock(self) -> None:
        observer = _RecordingObserver()
        self.manager.subscribe("promo-banner", observer)

        self.manager.update_flag("promo-banner", BooleanStrategy(False))

        self.fake_clock.advance_millis(5000)
        # Identical strategy should not fire duplicate notification
        self.manager.update_flag("promo-banner", BooleanStrategy(False))

        self.fake_clock.advance_millis(10000)
        self.manager.update_flag("promo-banner", BooleanStrategy(True))

        self.assertEqual(
            ["promo-banner:v1@1700000000000", "promo-banner:v2@1700000015000"],
            observer.events,
        )

        self.manager.unsubscribe("promo-banner", observer)
        self.manager.update_flag("promo-banner", BooleanStrategy(False))
        self.assertEqual(2, len(observer.events))

    def test_concurrent_updates_and_reads_across_eight_threads(self) -> None:
        self.manager.update_flag("hot-flag", BooleanStrategy(False))
        observer = _RecordingObserver()
        self.manager.subscribe("hot-flag", observer)

        barrier = threading.Barrier(8)
        errors: List[BaseException] = []

        def worker(thread_id: int) -> None:
            try:
                barrier.wait(timeout=1.0)
                if thread_id < 2:
                    for i in range(100):
                        enabled = ((i + thread_id) % 2) == 0
                        self.manager.update_flag("hot-flag", BooleanStrategy(enabled))
                else:
                    ctx = EvaluationContext("reader-{}".format(thread_id))
                    for _ in range(300):
                        self.manager.evaluate("hot-flag", ctx, False)
            except BaseException as exc:  # pragma: no cover - asserted empty
                errors.append(exc)

        threads = [threading.Thread(target=worker, args=(t,)) for t in range(8)]
        for thread in threads:
            thread.start()
        for thread in threads:
            thread.join(timeout=1.0)
            self.assertFalse(thread.is_alive())

        self.assertEqual([], errors)
        self.assertIsNotNone(self.manager.get_flag("hot-flag"))
        self.assertGreater(len(observer.events), 0)

    def test_singleton_identity_and_reset_instance(self) -> None:
        first = FeatureFlagManager.get_instance()
        first.update_flag("temp-flag", BooleanStrategy(True))
        self.assertIs(first, FeatureFlagManager.get_instance())
        self.assertTrue(
            FeatureFlagManager.get_instance().evaluate(
                "temp-flag", EvaluationContext("u1"), False
            )
        )

        FeatureFlagManager.reset_instance()
        second = FeatureFlagManager.get_instance(clock=self.fake_clock)
        self.assertIsNot(first, second)
        self.assertFalse(second.evaluate("temp-flag", EvaluationContext("u1"), False))


if __name__ == "__main__":
    unittest.main()
