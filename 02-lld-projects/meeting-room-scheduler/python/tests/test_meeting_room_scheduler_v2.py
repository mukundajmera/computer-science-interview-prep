"""Tests for the v2-extended meeting room scheduler: the v1 rules again, plus the interval tree that replaces the booked list.
Each test loads the v2-extended modules with the repo's isolated_module_path helper and drops them afterwards.
"""
import importlib
import random
import sys
import unittest
from contextlib import ExitStack
from pathlib import Path
from typing import List, Optional

TEST_DIR = Path(__file__).resolve().parent
HELPER_DIR = TEST_DIR.parents[2] / "test_helpers"
if str(HELPER_DIR) not in sys.path:
    sys.path.insert(0, str(HELPER_DIR))

from imports import assert_module_from, isolated_module_path

VERSION_DIR = TEST_DIR.parent / "v2-extended"
MODULES = ["interval", "interval_tree", "user", "meeting", "meeting_room",
           "allocation_strategy", "notification", "scheduler"]


class VersionCase(unittest.TestCase):
    def setUp(self):
        stack = ExitStack()
        stack.enter_context(isolated_module_path(VERSION_DIR, MODULES))
        self.addCleanup(stack.close)
        self.Interval = importlib.import_module("interval").Interval
        self.User = importlib.import_module("user").User
        self.Meeting = importlib.import_module("meeting").Meeting
        self.MeetingRoom = importlib.import_module("meeting_room").MeetingRoom
        alloc = importlib.import_module("allocation_strategy")
        self.BestFit = alloc.BestFitAllocationStrategy
        self.Strategy = alloc.RoomAllocationStrategy
        self.notification = importlib.import_module("notification")
        scheduler_mod = importlib.import_module("scheduler")
        assert_module_from(scheduler_mod, VERSION_DIR)
        assert_module_from(importlib.import_module("meeting_room"), VERSION_DIR)
        self.Scheduler = scheduler_mod.MeetingRoomScheduler
        self.sched = self.Scheduler(self.BestFit())
        self.alice = self.User("U1", "Alice", "alice@example.com")
        self.bob = self.User("U2", "Bob", "bob@example.com")

    def iv(self, a, b):
        return self.Interval(a, b)

    def room(self, rid="R1", cap=10, amenities=("Projector",)):
        r = self.MeetingRoom(rid, cap, list(amenities))
        self.sched.add_room(r)
        return r

    def _raw(self, start, end, cap=5, amenities=("Projector",), attendees=None, title="T", **kw):
        if attendees is None:
            attendees = [self.alice]
        return self.sched.book_meeting(title, cap, self.iv(start, end), list(amenities), attendees, **kw)

    def book_all(self, *a, **kw):
        return self._raw(*a, **kw)

    def book(self, *a, **kw):
        res = self._raw(*a, **kw)
        return res

    def listener(self):
        base = self.notification.NotificationListener
        events = {"booked": [], "cancelled": [], "rescheduled": []}

        class Recorder(base):
            def on_meeting_booked(self, meeting):
                events["booked"].append(meeting)

            def on_meeting_cancelled(self, meeting):
                events["cancelled"].append(meeting)

        return Recorder(), events


class CoreTests(VersionCase):
    def test_interval_rejects_empty_and_reversed_ranges(self):
        with self.assertRaises(ValueError) as ctx:
            self.iv(5, 5)
        self.assertEqual("Start time must be before end time", str(ctx.exception))
        with self.assertRaises(ValueError):
            self.iv(9, 3)

    def test_interval_overlap_rules(self):
        a = self.iv(10, 20)
        self.assertTrue(a.overlaps(self.iv(15, 25)))
        self.assertTrue(a.overlaps(self.iv(12, 14)))
        self.assertTrue(self.iv(0, 100).overlaps(a))
        self.assertFalse(a.overlaps(self.iv(20, 30)))
        self.assertFalse(a.overlaps(self.iv(0, 10)))
        self.assertEqual("[10, 20)", str(a))

    def test_room_accepts_touching_meetings_and_rejects_overlap(self):
        r = self.MeetingRoom("R1", 10, [])
        m1 = self.Meeting("a", "A", self.iv(100, 200), [], r)
        m2 = self.Meeting("b", "B", self.iv(150, 250), [], r)
        m3 = self.Meeting("c", "C", self.iv(200, 300), [], r)
        self.assertTrue(r.book_meeting(m1))
        self.assertFalse(r.book_meeting(m2))
        self.assertTrue(r.book_meeting(m3))
        self.assertEqual(["a", "c"], [m.id for m in r.get_booked_meetings()])

    def test_room_copies_its_amenities_and_returned_list(self):
        am = ["Projector"]
        r = self.MeetingRoom("R1", 4, am)
        am.append("Phone")
        self.assertEqual(["Projector"], r.amenities)
        r.book_meeting(self.Meeting("a", "A", self.iv(1, 2), [], r))
        r.get_booked_meetings().clear()
        self.assertEqual(1, len(r.get_booked_meetings()))

    def test_best_fit_picks_the_smallest_room_that_fits(self):
        self.room("Big", 20, ["Projector"])
        self.room("Mid", 8, ["Projector"])
        self.room("Small", 3, ["Projector"])
        m = self.book(100, 200, cap=5)
        self.assertEqual("Mid", m.room.id)

    def test_best_fit_filters_on_capacity_and_amenities(self):
        self.room("R1", 5, ["Projector"])
        self.room("R2", 15, ["Whiteboard"])
        self.room("R3", 20, ["Projector", "Whiteboard"])
        self.assertEqual("R3", self.book(100, 200, cap=10, amenities=["Projector"]).room.id)
        self.assertEqual("R1", self.book(300, 400, cap=5, amenities=["Projector"]).room.id)
        self.assertIsNone(self.book(500, 600, cap=50))
        self.assertIsNone(self.book(500, 600, cap=5, amenities=["Piano"]))

    def test_busy_room_is_skipped_for_the_next_best(self):
        self.room("Small", 5)
        self.room("Large", 20)
        self.assertEqual("Small", self.book(100, 200).room.id)
        self.assertEqual("Large", self.book(150, 250).room.id)
        self.assertIsNone(self.book(160, 170))

    def test_no_rooms_means_no_meeting(self):
        self.assertIsNone(self.book(100, 200))

    def test_meeting_ids_count_up_and_failures_do_not_use_one(self):
        self.room()
        self.assertIsNone(self.book(100, 200, cap=500))
        self.assertEqual("M1", self.book(100, 200).id)
        self.assertEqual("M2", self.book(200, 300).id)

    def test_meeting_keeps_a_copy_of_its_attendees(self):
        self.room()
        people = [self.alice]
        m = self.book(100, 200, attendees=people)
        people.append(self.bob)
        self.assertEqual([self.alice], m.attendees)

    def test_last_twenty_meetings_are_newest_first(self):
        self.room("R1", 50)
        for i in range(25):
            self.assertIsNotNone(self.book(i * 10, i * 10 + 5))
        mine = self.sched.get_last_20_meetings_for_user("U1")
        self.assertEqual(20, len(mine))
        self.assertEqual(240, mine[0].interval.start_time)
        self.assertEqual(50, mine[-1].interval.start_time)
        rooms = self.sched.get_last_20_meetings_for_room("R1")
        self.assertEqual([m.id for m in mine], [m.id for m in rooms])
        self.assertEqual([], self.sched.get_last_20_meetings_for_user("nobody"))
        self.assertEqual([], self.sched.get_last_20_meetings_for_room("nope"))

    def test_every_attendee_gets_the_meeting_in_their_history(self):
        self.room()
        m = self.book(100, 200, attendees=[self.alice, self.bob])
        self.assertEqual([m.id], [x.id for x in self.sched.get_last_20_meetings_for_user("U2")])
        self.assertEqual([m.id], [x.id for x in self.sched.get_last_20_meetings_for_user("U1")])

    def test_booked_notification_fires_once_per_listener(self):
        self.room()
        l1, e1 = self.listener()
        l2, e2 = self.listener()
        self.sched.add_notification_listener(l1)
        self.sched.add_notification_listener(l2)
        m = self.book(100, 200)
        self.assertEqual([m.id], [x.id for x in e1["booked"]])
        self.assertEqual([m.id], [x.id for x in e2["booked"]])
        self.assertIsNone(self.book(150, 160, cap=500))
        self.assertEqual(1, len(e1["booked"]))

    def test_free_slots_with_no_meetings_is_the_whole_window(self):
        slots = self.sched.find_common_free_slots([self.alice], 0, 100)
        self.assertEqual([(0, 100)], [(s.start_time, s.end_time) for s in slots])

    def test_free_slots_around_meetings(self):
        self.room()
        self.book(20, 30)
        self.book(30, 40)
        self.book(60, 70)
        slots = self.sched.find_common_free_slots([self.alice], 0, 100)
        self.assertEqual([(0, 20), (40, 60), (70, 100)], [(s.start_time, s.end_time) for s in slots])

    def test_free_slots_merge_users_and_clip_to_the_window(self):
        self.room("R1", 10)
        self.room("R2", 10)
        self.book(10, 30, attendees=[self.alice])
        self.book(20, 50, attendees=[self.bob])
        slots = self.sched.find_common_free_slots([self.alice, self.bob], 0, 40)
        self.assertEqual([(0, 10)], [(s.start_time, s.end_time) for s in slots])
        slots2 = self.sched.find_common_free_slots([self.alice, self.bob], 0, 100)
        self.assertEqual([(0, 10), (50, 100)], [(s.start_time, s.end_time) for s in slots2])

    def test_free_slots_when_a_meeting_covers_the_window(self):
        self.room()
        self.book(0, 200)
        self.assertEqual([], self.sched.find_common_free_slots([self.alice], 50, 150))

    def test_free_slots_ignore_meetings_before_and_after_the_window(self):
        self.room()
        self.book(0, 50)
        self.book(300, 400)
        slots = self.sched.find_common_free_slots([self.alice], 100, 200)
        self.assertEqual([(100, 200)], [(s.start_time, s.end_time) for s in slots])


class IntervalTreeTests(VersionCase):
    def setUp(self):
        super().setUp()
        self.Tree = importlib.import_module("interval_tree").IntervalTree

    def meeting(self, mid, a, b):
        return self.Meeting(mid, mid, self.iv(a, b), [], None)

    def test_empty_tree_has_no_overlap_and_no_meetings(self):
        t = self.Tree()
        self.assertFalse(t.has_overlap(self.iv(0, 10)))
        self.assertEqual([], t.get_all_meetings())

    def test_meetings_come_back_in_start_order(self):
        t = self.Tree()
        for mid, a, b in [("c", 50, 60), ("a", 10, 20), ("b", 30, 40), ("d", 70, 80)]:
            t.insert(self.meeting(mid, a, b))
        self.assertEqual(["a", "b", "c", "d"], [m.id for m in t.get_all_meetings()])

    def test_equal_start_times_are_both_kept(self):
        t = self.Tree()
        t.insert(self.meeting("a", 10, 20))
        t.insert(self.meeting("b", 10, 15))
        self.assertEqual(["a", "b"], [m.id for m in t.get_all_meetings()])

    def test_root_max_end_tracks_the_latest_end_in_either_subtree(self):
        t = self.Tree()
        t.insert(self.meeting("mid", 50, 55))
        t.insert(self.meeting("left", 10, 400))
        t.insert(self.meeting("right", 90, 95))
        self.assertEqual(400, t.root.max_end)
        self.assertTrue(t.has_overlap(self.iv(300, 310)))
        self.assertFalse(t.has_overlap(self.iv(400, 410)))

    def test_touching_ranges_do_not_overlap(self):
        t = self.Tree()
        t.insert(self.meeting("a", 10, 20))
        self.assertFalse(t.has_overlap(self.iv(20, 30)))
        self.assertFalse(t.has_overlap(self.iv(0, 10)))
        self.assertTrue(t.has_overlap(self.iv(19, 21)))

    def test_overlap_answers_match_a_brute_force_scan(self):
        rng = random.Random(7)
        t = self.Tree()
        stored = []
        for i in range(120):
            a = rng.randint(0, 1000)
            b = a + rng.randint(1, 40)
            iv = self.iv(a, b)
            if not any(iv.overlaps(s) for s in stored):
                t.insert(self.Meeting("m%d" % i, "m", iv, [], None))
                stored.append(iv)
        self.assertGreater(len(stored), 10)
        for _ in range(400):
            a = rng.randint(0, 1000)
            probe = self.iv(a, a + rng.randint(1, 60))
            self.assertEqual(any(probe.overlaps(s) for s in stored), t.has_overlap(probe))


class V2PinTests(VersionCase):
    def test_room_has_overlap_uses_the_tree(self):
        r = self.MeetingRoom("R1", 4, [])
        self.assertFalse(r.has_overlap(self.iv(1, 5)))
        r.book_meeting(self.Meeting("a", "A", self.iv(10, 20), [], r))
        self.assertTrue(r.has_overlap(self.iv(15, 18)))
        self.assertFalse(r.has_overlap(self.iv(20, 25)))

    def test_v2_still_cannot_cancel_reschedule_or_repeat(self):
        # Pinned as current behavior: v2 adds the tree but no removal path.
        self.assertFalse(hasattr(self.Scheduler, "cancel_meeting"))
        self.assertFalse(hasattr(self.Scheduler, "reschedule_meeting"))
        self.assertFalse(hasattr(self.MeetingRoom, "cancel_meeting"))
        self.assertFalse(hasattr(importlib.import_module("interval_tree").IntervalTree, "remove"))
        self.room()
        with self.assertRaises(TypeError):
            self.sched.book_meeting("T", 1, self.iv(1, 2), [], [self.alice], recurrence="daily")

    def test_v2_listener_has_cancel_hook_but_no_reschedule_hook(self):
        # Pinned as current behavior: the cancel hook exists but nothing in v2 calls it.
        self.assertTrue(hasattr(self.notification.NotificationListener, "on_meeting_cancelled"))
        self.assertFalse(hasattr(self.notification.NotificationListener, "on_meeting_rescheduled"))

    def test_book_returns_a_single_meeting_not_a_list(self):
        self.room()
        res = self.sched.book_meeting("T", 1, self.iv(1, 2), [], [self.alice])
        self.assertEqual("M1", res.id)
        self.assertIsNone(self.sched.book_meeting("T", 1, self.iv(1, 2), [], [self.alice]))


if __name__ == "__main__":
    unittest.main()
