"""Observer pattern v3 tests: topic event bus."""
import importlib.util
from pathlib import Path
import unittest


PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, relative_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / relative_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module

event_bus_v3 = load_module("event_bus_v3", "python/v3-advanced/event_bus.py")


class TestEventBusV3(unittest.TestCase):
    def test_routes_topic_and_wildcard_subscribers(self):
        bus = event_bus_v3.EventBus()
        orders, audit = [], []
        bus.subscribe("order.created", lambda event: orders.append(event.payload["id"]))
        bus.subscribe("*", lambda event: audit.append(event.topic))
        bus.publish("order.created", {"id": "ord-1"})
        bus.publish("payment.failed", {"id": "pay-1"})
        self.assertEqual(orders, ["ord-1"])
        self.assertEqual(audit, ["order.created", "payment.failed"])

    def test_unsubscribe_prevents_future_notifications(self):
        bus = event_bus_v3.EventBus()
        received = []

        def handler(event):
            received.append(event.payload)

        bus.subscribe("inventory.low", handler)
        bus.publish("inventory.low", {"sku": "BOOK"})
        bus.unsubscribe("inventory.low", handler)
        bus.publish("inventory.low", {"sku": "LAPTOP"})
        self.assertEqual(received, [{"sku": "BOOK"}])

    def test_event_without_subscribers_goes_to_dead_letters(self):
        bus = event_bus_v3.EventBus()
        event = bus.publish("nobody.listens", {"n": 1})
        self.assertEqual([event], bus.dead_letters)

    def test_wildcard_only_subscriber_prevents_dead_letter(self):
        bus = event_bus_v3.EventBus()
        bus.subscribe("*", lambda event: None)
        bus.publish("any.topic", {})
        self.assertEqual([], bus.dead_letters)

    def test_payload_is_copied_and_duplicate_subscribe_ignored(self):
        bus = event_bus_v3.EventBus()
        calls = []

        def handler(event):
            calls.append(event.metadata)

        bus.subscribe("t", handler)
        bus.subscribe("t", handler)
        payload = {"a": 1}
        event = bus.publish("t", payload, {"trace": "x"})
        payload["a"] = 2
        self.assertEqual(1, event.payload["a"])
        self.assertEqual([{"trace": "x"}], calls)


if __name__ == "__main__":
    unittest.main()
