import importlib.util
import os
import threading
import unittest
from typing import Any, List

HERE = os.path.dirname(os.path.abspath(__file__))


def load_track(folder: str, name: str):
    """Load one version folder under a unique module name so v1 is never tested by mistake."""
    path = os.path.join(HERE, "..", folder, "in_memory_event_bus.py")
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


class GatedHandler:
    """Handler that blocks on the first event until release() so queue states are deterministic."""

    def __init__(self) -> None:
        self.received: List[Any] = []
        self.started = threading.Event()
        self.gate = threading.Event()

    def __call__(self, event: Any) -> None:
        self.received.append(event)
        self.started.set()
        self.gate.wait(5)

    def release(self) -> None:
        self.gate.set()


class InMemoryEventBusV2Test(unittest.TestCase):
    """v2-extended: subscribe() is one method that serves both the push (4 args) and the group (2 args) form."""

    @classmethod
    def setUpClass(cls):
        cls.mod = load_track("v2-extended", "in_memory_event_bus_v2")

    def test_four_argument_subscribe_registers_a_push_handler(self):
        bus = self.mod.InMemoryEventBus()
        bus.create_topic("t", 1)
        got = []
        done = threading.Event()
        bus.subscribe("t", lambda e: (got.append(e), done.set()), 2, "BLOCK")
        bus.subscribe("g", "t")  # the two forms live side by side
        bus.publish("t", "hello")
        self.assertTrue(done.wait(2))
        bus.unsubscribe_all()
        self.assertEqual(got, ["hello"])
        self.assertEqual(bus.poll("g", "t", 0), "hello")

    def test_v2_has_no_subscribe_push_and_no_retry_support(self):
        # Pinned as current behavior: v1 and v3 have subscribe_push; v2 folded it into subscribe().
        # fail_event and the dead-letter map arrive only in v3.
        bus = self.mod.InMemoryEventBus()
        self.assertFalse(hasattr(bus, "subscribe_push"))
        self.assertFalse(hasattr(bus, "fail_event"))
        self.assertFalse(hasattr(bus, "dlq"))

    def test_partition_key_uses_absolute_value_modulo_partition_count(self):
        bus = self.mod.InMemoryEventBus()
        bus.create_topic("t", 3)
        bus.publish("t", "a", 0)
        bus.publish("t", "b", 4)
        bus.publish("t", "c", -1)  # abs(-1) % 3 = 1; a plain -1 % 3 would give 2
        bus.publish("t", "d", 3)
        parts = bus.topics["t"].partitions
        self.assertEqual(parts[0].events, ["a", "d"])
        self.assertEqual(parts[1].events, ["b", "c"])
        self.assertEqual(parts[2].events, [])

    def test_groups_keep_separate_offsets_and_commit_never_moves_back(self):
        bus = self.mod.InMemoryEventBus()
        bus.create_topic("t", 1)
        bus.subscribe("g1", "t")
        bus.subscribe("g2", "t")
        for m in ("m0", "m1", "m2"):
            bus.publish("t", m)
        bus.commit_offset("g1", "t", 0, 2)
        bus.commit_offset("g1", "t", 0, 1)  # lower offset is ignored
        self.assertEqual(bus.poll("g1", "t", 0), "m2")
        self.assertEqual(bus.poll("g2", "t", 0), "m0")

    def test_poll_returns_none_when_not_subscribed_or_nothing_new(self):
        bus = self.mod.InMemoryEventBus()
        bus.create_topic("t", 1)
        self.assertIsNone(bus.poll("g", "t", 0))  # group never subscribed
        bus.subscribe("g", "t")
        self.assertIsNone(bus.poll("g", "t", 0))  # nothing published yet
        bus.publish("t", "m0")
        bus.commit_offset("g", "t", 0, 1)
        self.assertIsNone(bus.poll("g", "t", 0))  # caught up
        self.assertIsNone(bus.poll("g", "missing", 0))

    def test_subscribe_with_wrong_argument_count_raises_value_error(self):
        bus = self.mod.InMemoryEventBus()
        with self.assertRaises(ValueError):
            bus.subscribe("only-one")
        with self.assertRaises(ValueError):
            bus.subscribe("a", "b", "c")

    def test_concurrent_publishers_lose_nothing_and_keep_per_key_order(self):
        bus = self.mod.InMemoryEventBus()
        bus.create_topic("t", 4)

        def publish(key):
            for i in range(100):
                bus.publish("t", (key, i), key)

        threads = [threading.Thread(target=publish, args=(k,)) for k in range(4)]
        for t in threads:
            t.start()
        for t in threads:
            t.join()
        for k in range(4):
            self.assertEqual(bus.topics["t"].partitions[k].events, [(k, i) for i in range(100)])

    def _fill_queue(self, policy):
        bus = self.mod.InMemoryEventBus()
        bus.create_topic("t", 1)
        handler = GatedHandler()
        self.addCleanup(bus.unsubscribe_all)
        self.addCleanup(handler.release)
        bus.subscribe("t", handler, 1, policy)
        bus.publish("t", "m1")
        self.assertTrue(handler.started.wait(2))
        bus.publish("t", "m2")  # worker is busy with m1, so m2 fills the capacity-1 queue
        return bus, handler

    def test_reject_policy_raises_when_the_queue_is_full(self):
        bus, handler = self._fill_queue("REJECT")
        with self.assertRaises(RuntimeError):
            bus.publish("t", "m3")
        handler.release()

    def test_drop_policy_silently_drops_the_overflow_event(self):
        bus, handler = self._fill_queue("DROP")
        bus.publish("t", "m3")  # dropped, no error
        handler.release()
        bus.unsubscribe_all()
        self.assertEqual(handler.received, ["m1", "m2"])

    def test_block_policy_delivers_every_event_in_order(self):
        bus, handler = self._fill_queue("BLOCK")
        publisher = threading.Thread(target=bus.publish, args=("t", "m3"))
        publisher.start()
        publisher.join(0.3)
        self.assertTrue(publisher.is_alive())  # blocked on the full queue
        handler.release()
        publisher.join(3)
        self.assertFalse(publisher.is_alive())
        bus.unsubscribe_all()
        self.assertEqual(handler.received, ["m1", "m2", "m3"])

    def test_failing_handler_does_not_stop_later_events(self):
        bus = self.mod.InMemoryEventBus()
        bus.create_topic("t", 1)
        seen = []
        done = threading.Event()

        def handler(event):
            seen.append(event)
            if event == "bad":
                raise ValueError("boom")
            done.set()

        bus.subscribe("t", handler, 4, "BLOCK")
        bus.publish("t", "bad")
        bus.publish("t", "good")
        self.assertTrue(done.wait(2))
        bus.unsubscribe_all()
        self.assertEqual(seen, ["bad", "good"])


if __name__ == "__main__":
    unittest.main()
