"""
Tests for the v3 RealtimeUpdateCoordinator: fanout with a per-connection
delivered offset, a bounded replay buffer, resume_from, and slow consumers.
The push adapter is a plain recording callable, so nothing is asynchronous.
"""

import importlib.util
import os
import sys
import unittest

_HERE = os.path.dirname(os.path.abspath(__file__))


def _load(path, name, extra_modules=None):
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    saved = {}
    for alias, mod in (extra_modules or {}).items():
        saved[alias] = sys.modules.get(alias)
        sys.modules[alias] = mod
    try:
        spec.loader.exec_module(module)
    finally:
        for alias, previous in saved.items():
            if previous is None:
                sys.modules.pop(alias, None)
            else:
                sys.modules[alias] = previous
    return module


connection_registry_for_v3 = _load(
    os.path.join(_HERE, '..', 'v2-realistic', 'connection_registry.py'),
    'connection_registry_for_v3')
# The v3 module does `from connection_registry import ConnectionRegistry`;
# resolve that name to the v2 file for the duration of the import only.
distributed_realtime_router_v3 = _load(
    os.path.join(_HERE, '..', 'v3-production', 'distributed_realtime_router.py'),
    'distributed_realtime_router_v3',
    {'connection_registry': connection_registry_for_v3})

ConnectionRegistry = connection_registry_for_v3.ConnectionRegistry
RealtimeUpdateCoordinator = distributed_realtime_router_v3.RealtimeUpdateCoordinator


class Recorder:
    """Push adapter that records deliveries and can raise on demand."""

    def __init__(self):
        self.delivered = []
        self.fail_payload = None
        self.fail_message = "SlowConsumer"

    def __call__(self, connection_id, payload):
        if payload == self.fail_payload:
            raise RuntimeError(self.fail_message)
        self.delivered.append((connection_id, payload))


class TestRealtimeUpdateCoordinatorV3(unittest.TestCase):

    def setUp(self):
        self.registry = ConnectionRegistry()
        self.push = Recorder()
        self.coordinator = RealtimeUpdateCoordinator(self.registry, self.push)

    def test_publish_fans_out_to_every_subscriber_of_the_topic_only(self):
        self.registry.subscribe("news", "c1")
        self.registry.subscribe("news", "c2")
        self.registry.subscribe("sports", "c3")
        self.coordinator.publish("news", "m1", 1)
        self.assertEqual(self.push.delivered, [("c1", "m1"), ("c2", "m1")])

    def test_offsets_at_or_below_the_last_delivered_are_skipped(self):
        self.registry.subscribe("news", "c1")
        self.coordinator.publish("news", "m5", 5)
        self.coordinator.publish("news", "old", 3)
        self.coordinator.publish("news", "dup", 5)  # equal offset is skipped
        self.coordinator.publish("news", "m6", 6)
        self.assertEqual([p for _, p in self.push.delivered], ["m5", "m6"])

    def test_offset_zero_is_never_delivered_to_a_new_connection(self):
        # Pinned as current behavior: the default last offset is 0 and the
        # check is `offset > last`, so a first event with offset 0 is skipped
        # (java delivers it).
        self.registry.subscribe("news", "c1")
        self.coordinator.publish("news", "zero", 0)
        self.assertEqual(self.push.delivered, [])

    def test_resume_replays_only_messages_after_the_client_offset(self):
        self.coordinator.publish("news", "m1", 1)
        self.coordinator.publish("news", "m2", 2)
        self.coordinator.publish("news", "m3", 3)
        self.coordinator.resume_from("c1", 1, "news")
        self.assertEqual(self.push.delivered, [("c1", "m2"), ("c1", "m3")])
        # Replayed offsets are recorded as delivered: duplicates are skipped.
        self.coordinator.publish("news", "m3-again", 3)
        self.coordinator.publish("news", "m2-again", 2)
        self.assertEqual(self.push.delivered, [("c1", "m2"), ("c1", "m3")])
        # The resumed connection is subscribed and continues from offset 3.
        self.coordinator.publish("news", "m4", 4)
        self.assertEqual(self.push.delivered[-1], ("c1", "m4"))
        self.assertEqual(len(self.push.delivered), 3)

    def test_resume_on_a_topic_without_history_records_the_client_offset(self):
        self.coordinator.resume_from("c1", 10, "fresh")
        self.assertEqual(self.push.delivered, [])
        self.coordinator.publish("fresh", "old", 9)   # below the client offset
        self.coordinator.publish("fresh", "new", 11)
        self.assertEqual(self.push.delivered, [("c1", "new")])

    def test_resume_beyond_the_newest_offset_replays_nothing(self):
        self.coordinator.publish("news", "m1", 1)
        self.coordinator.resume_from("c1", 5, "news")
        self.assertEqual(self.push.delivered, [])

    def test_replay_buffer_keeps_only_the_newest_max_buffer_size(self):
        coordinator = RealtimeUpdateCoordinator(self.registry, self.push, max_buffer_size=3)
        for offset in range(1, 6):
            coordinator.publish("news", "m%d" % offset, offset)
        coordinator.resume_from("c1", 0, "news")
        self.assertEqual([p for _, p in self.push.delivered], ["m3", "m4", "m5"])

    def test_default_buffer_holds_100_messages(self):
        for offset in range(1, 102):
            self.coordinator.publish("news", "m%d" % offset, offset)
        self.coordinator.resume_from("c1", 0, "news")
        payloads = [p for _, p in self.push.delivered]
        self.assertEqual(len(payloads), 100)
        self.assertEqual(payloads[0], "m2")
        self.assertEqual(payloads[-1], "m101")

    def test_slow_consumer_is_cut_off_until_it_resumes(self):
        self.registry.subscribe("news", "c1")
        self.push.fail_payload = "m2"
        self.coordinator.publish("news", "m1", 1)
        self.coordinator.publish("news", "m2", 2)  # raises SlowConsumer
        self.coordinator.publish("news", "m3", 3)  # skipped: c1 is flagged slow
        self.assertEqual(self.push.delivered, [("c1", "m1")])
        self.push.fail_payload = None
        self.coordinator.resume_from("c1", 1, "news")
        self.assertEqual(self.push.delivered[1:], [("c1", "m2"), ("c1", "m3")])
        self.coordinator.publish("news", "m4", 4)  # flag cleared by resume
        self.assertEqual(self.push.delivered[-1], ("c1", "m4"))

    def test_other_push_errors_do_not_flag_the_connection_as_slow(self):
        self.registry.subscribe("news", "c1")
        self.push.fail_payload = "m1"
        self.push.fail_message = "boom"
        self.coordinator.publish("news", "m1", 1)  # error swallowed, offset not advanced
        self.push.fail_payload = None
        self.coordinator.publish("news", "m2", 2)
        self.assertEqual(self.push.delivered, [("c1", "m2")])

    def test_slow_consumer_during_resume_stops_the_replay(self):
        self.coordinator.publish("news", "m1", 1)
        self.coordinator.publish("news", "m2", 2)
        self.coordinator.publish("news", "m3", 3)
        self.push.fail_payload = "m2"
        self.coordinator.resume_from("c1", 0, "news")
        self.assertEqual(self.push.delivered, [("c1", "m1")])  # m3 never attempted
        self.coordinator.publish("news", "m4", 4)
        self.assertEqual(self.push.delivered, [("c1", "m1")])  # c1 flagged slow


if __name__ == '__main__':
    unittest.main()
