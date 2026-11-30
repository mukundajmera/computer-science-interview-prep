import sys
import os
import unittest

# Insert base directory into path for dynamic imports
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..', 'v1-basic')))

from price_tracking_platform_service import InMemoryPriceTrackingService  # noqa: E402


class PriceTrackingPlatformServiceTest(unittest.TestCase):
    """Tests the REAL v1 core in python/v1-basic (no local fakes)."""

    def new_service(self):
        clock = iter(range(1_000_000, 2_000_000))
        return InMemoryPriceTrackingService(clock_ms=lambda: next(clock))

    def test_boundary_create_get_mutate(self):
        svc = self.new_service()
        rule_id = svc.create("user1", "product-9")
        self.assertIsNotNone(svc.get_by_id(rule_id))
        svc.mutate(rule_id, "15000", "m1")
        self.assertEqual(svc.get_rule(rule_id).target_price_cents, 15000)
        svc.mutate(rule_id, "999", "m1")  # idempotent replay is a no-op
        self.assertEqual(svc.get_rule(rule_id).target_price_cents, 15000)

    def test_alert_fires_at_or_below_target(self):
        svc = self.new_service()
        rule = svc.add_watch("user1", "product-1", 10_000)
        self.assertEqual(svc.record_price("product-1", 12_000), [])
        fired = svc.record_price("product-1", 9_999)
        self.assertEqual(len(fired), 1)
        self.assertEqual(fired[0].rule_id, rule.rule_id)
        self.assertEqual(fired[0].price_cents, 9_999)
        self.assertEqual(fired[0].target_price_cents, 10_000)

    def test_dedupe_while_price_stays_below_target(self):
        svc = self.new_service()
        svc.add_watch("user1", "product-1", 10_000)
        self.assertEqual(len(svc.record_price("product-1", 10_000)), 1)  # fires at target
        self.assertEqual(svc.record_price("product-1", 9_500), [])       # no spam
        self.assertEqual(svc.record_price("product-1", 8_000), [])
        self.assertEqual(len(svc.notifications()), 1)

    def test_rearm_after_recovery(self):
        svc = self.new_service()
        svc.add_watch("user1", "product-1", 10_000)
        self.assertEqual(len(svc.record_price("product-1", 9_000)), 1)
        self.assertEqual(svc.record_price("product-1", 11_000), [])      # re-arm
        self.assertEqual(len(svc.record_price("product-1", 9_500)), 1)   # fires again
        self.assertEqual(len(svc.notifications()), 2)

    def test_disabled_rules_never_fire(self):
        svc = self.new_service()
        svc.add_watch("user1", "product-1", 0)
        self.assertEqual(svc.record_price("product-1", 0), [])
        self.assertEqual(svc.record_price("product-1", 1), [])
        self.assertEqual(svc.notifications(), [])

    def test_multiple_rules_evaluate_independently(self):
        svc = self.new_service()
        svc.add_watch("user1", "product-1", 10_000)
        svc.add_watch("user2", "product-1", 8_000)
        self.assertEqual(len(svc.record_price("product-1", 9_000)), 1)
        self.assertEqual(len(svc.record_price("product-1", 7_000)), 1)
        self.assertEqual(len(svc.notifications()), 2)

    def test_price_history_and_latest(self):
        svc = self.new_service()
        self.assertIsNone(svc.latest_price("product-1"))
        svc.record_price("product-1", 5_000)
        svc.record_price("product-1", 4_800)
        svc.record_price("product-1", 4_900)
        self.assertEqual(svc.latest_price("product-1").price_cents, 4_900)
        history = svc.price_history("product-1", 2)
        self.assertEqual([p.price_cents for p in history], [4_800, 4_900])

    def test_reject_negative_values(self):
        svc = self.new_service()
        with self.assertRaises(ValueError):
            svc.add_watch("u", "p", -1)
        with self.assertRaises(ValueError):
            svc.record_price("p", -1)


if __name__ == "__main__":
    unittest.main()
