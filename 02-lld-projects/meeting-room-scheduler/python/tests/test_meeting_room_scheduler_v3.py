"""Tests for the v3-optimized meeting room scheduler: cancel, reschedule, recurring bookings, retries and tree removal.
Each test loads the v3-optimized modules with the repo's isolated_module_path helper and drops them afterwards.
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

VERSION_DIR = TEST_DIR.parent / "v3-optimized"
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
        return res[0] if res else None

    def listener(self):
        base = self.notification.NotificationListener
        events = {"booked": [], "cancelled": [], "rescheduled": []}

        class Recorder(base):
            def on_meeting_booked(self, meeting):
                events["booked"].append(meeting)

            def on_meeting_cancelled(self, meeting):
                events["cancelled"].append(meeting)

            def on_meeting_rescheduled(self, meeting):
                events["rescheduled"].append(meeting)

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

    def test_remove_a_leaf_a_one_child_node_and_a_two_child_node(self):
        t = self.Tree()
        ms = {k: self.meeting(k, a, b) for k, a, b in
              [("m", 50, 60), ("l", 20, 30), ("r", 80, 90), ("ll", 10, 15), ("rl", 70, 75)]}
        for k in ["m", "l", "r", "ll", "rl"]:
            t.insert(ms[k])
        t.remove(ms["ll"])
        self.assertEqual(["l", "m", "rl", "r"], [m.id for m in t.get_all_meetings()])
        # m now has two children (l and r): the in-order successor takes its place
        t.remove(ms["m"])
        self.assertEqual(["l", "rl", "r"], [m.id for m in t.get_all_meetings()])
        self.assertEqual(90, t.root.max_end)
        self.assertFalse(t.has_overlap(self.iv(40, 60)))
        self.assertTrue(t.has_overlap(self.iv(72, 73)))
        t.remove(ms["l"])
        self.assertEqual(["rl", "r"], [m.id for m in t.get_all_meetings()])

    def test_remove_updates_max_end_so_the_freed_range_is_bookable(self):
        t = self.Tree()
        big = self.meeting("big", 10, 500)
        t.insert(self.meeting("a", 5, 8))
        t.insert(big)
        self.assertTrue(t.has_overlap(self.iv(300, 310)))
        t.remove(big)
        self.assertFalse(t.has_overlap(self.iv(300, 310)))
        self.assertEqual(8, t.root.max_end)

    def test_remove_of_an_unknown_meeting_changes_nothing(self):
        t = self.Tree()
        t.insert(self.meeting("a", 10, 20))
        t.remove(self.meeting("ghost", 10, 20))
        t.remove(self.meeting("other", 99, 100))
        self.assertEqual(["a"], [m.id for m in t.get_all_meetings()])

    def test_remove_picks_the_right_meeting_among_equal_starts(self):
        t = self.Tree()
        a, b, c = self.meeting("a", 10, 20), self.meeting("b", 10, 30), self.meeting("c", 10, 40)
        for m in (a, b, c):
            t.insert(m)
        t.remove(b)
        self.assertEqual(["a", "c"], [m.id for m in t.get_all_meetings()])
        self.assertEqual(40, t.root.max_end)


class V3FeatureTests(VersionCase):
    def test_cancel_frees_the_slot_and_the_history(self):
        self.room()
        m = self.book(100, 200)
        self.assertTrue(self.sched.cancel_meeting(m.id))
        self.assertEqual([], self.sched.get_last_20_meetings_for_user("U1"))
        self.assertEqual([], self.sched.get_last_20_meetings_for_room("R1"))
        self.assertEqual(1, len(self.sched.book_meeting("T", 5, self.iv(100, 200), [], [self.alice])))

    def test_cancel_of_an_unknown_id_is_false_and_silent(self):
        self.room()
        l, ev = self.listener()
        self.sched.add_notification_listener(l)
        self.assertFalse(self.sched.cancel_meeting("M99"))
        self.assertEqual([], ev["cancelled"])

    def test_cancel_notifies_listeners_and_keeps_other_meetings(self):
        self.room("R1", 20)
        l, ev = self.listener()
        self.sched.add_notification_listener(l)
        keep = self.sched.book_meeting("keep", 5, self.iv(10, 20), [], [self.alice, self.bob])[0]
        gone = self.sched.book_meeting("gone", 5, self.iv(30, 40), [], [self.alice])[0]
        self.assertTrue(self.sched.cancel_meeting(gone.id))
        self.assertEqual([gone.id], [m.id for m in ev["cancelled"]])
        self.assertEqual([keep.id], [m.id for m in self.sched.get_last_20_meetings_for_user("U1")])
        self.assertEqual([keep.id], [m.id for m in self.sched.get_last_20_meetings_for_user("U2")])

    def test_reschedule_moves_the_meeting_and_notifies(self):
        self.room()
        l, ev = self.listener()
        self.sched.add_notification_listener(l)
        old = self.book(100, 200)
        new = self.sched.reschedule_meeting(old.id, self.iv(300, 400))
        self.assertEqual(300, new.interval.start_time)
        self.assertNotEqual(old.id, new.id)
        self.assertEqual([new.id], [m.id for m in ev["rescheduled"]])
        self.assertEqual([old.id], [m.id for m in ev["cancelled"]])
        self.assertEqual([new.id], [m.id for m in self.sched.get_last_20_meetings_for_room("R1")])

    def test_reschedule_of_an_unknown_meeting_returns_none(self):
        self.room()
        self.assertIsNone(self.sched.reschedule_meeting("M42", self.iv(1, 2)))

    def test_failed_reschedule_loses_the_original_meeting(self):
        # Pinned as current behavior (DEFECT candidate): the old meeting is cancelled before the
        # new slot is tried, and nothing restores it when the new slot is taken.
        self.room()
        keep = self.book(300, 400)
        old = self.book(100, 200)
        self.assertIsNone(self.sched.reschedule_meeting(old.id, self.iv(350, 360)))
        ids = [m.id for m in self.sched.get_last_20_meetings_for_room("R1")]
        self.assertEqual([keep.id], ids)

    def test_reschedule_forgets_the_amenity_requirement(self):
        # Pinned as current behavior: the re-booking passes no amenities, so the best-fit room
        # can be a smaller room without the amenity the first booking needed.
        self.room("Proj", 10, ["Projector"])
        self.room("Plain", 2, [])
        first = self.book(100, 200, cap=1, amenities=["Projector"])
        self.assertEqual("Proj", first.room.id)
        moved = self.sched.reschedule_meeting(first.id, self.iv(300, 400))
        self.assertEqual("Plain", moved.room.id)

    def test_daily_and_weekly_recurrence_step_by_whole_days(self):
        self.room()
        daily = self.book_all(100, 200, recurrence="daily", count=3)
        self.assertEqual([100, 100 + 86400, 100 + 2 * 86400], [m.interval.start_time for m in daily])
        self.assertEqual([200, 200 + 86400, 200 + 2 * 86400], [m.interval.end_time for m in daily])
        weekly = self.book_all(1000, 1100, recurrence="weekly", count=2)
        self.assertEqual([1000, 1000 + 7 * 86400], [m.interval.start_time for m in weekly])
        self.assertEqual([1100, 1100 + 7 * 86400], [m.interval.end_time for m in weekly])

    def test_no_recurrence_or_unknown_recurrence_books_one(self):
        self.room()
        self.assertEqual(1, len(self.book_all(100, 200, count=5)))
        self.assertEqual(1, len(self.book_all(300, 400, recurrence="monthly", count=5)))
        self.assertEqual([], self.book_all(500, 600, recurrence="daily", count=0))

    def test_recurrence_stops_at_the_first_conflict(self):
        self.room()
        self.book(100 + 86400, 200 + 86400)
        got = self.book_all(100, 200, recurrence="daily", count=4)
        self.assertEqual([100], [m.interval.start_time for m in got])

    def test_retries_stop_after_three_and_burn_meeting_ids(self):
        # Pinned as current behavior: a strategy that keeps returning a busy room makes three
        # booking attempts, and each attempt takes a meeting id.
        r = self.MeetingRoom("R1", 10, [])
        r.book_meeting(self.Meeting("x", "X", self.iv(100, 200), [], r))
        calls = []
        room = r

        class Stubborn(self.Strategy):
            def allocate_room(self, rooms, capacity, interval, amenities):
                calls.append(1)
                return room

        sched = self.Scheduler(Stubborn())
        sched.add_room(r)
        self.assertEqual([], sched.book_meeting("T", 1, self.iv(150, 160), [], [self.alice]))
        self.assertEqual(3, len(calls))
        ok = sched.book_meeting("T", 1, self.iv(300, 310), [], [self.alice])
        self.assertEqual("M4", ok[0].id)

    def test_listener_must_implement_all_three_hooks(self):
        base = self.notification.NotificationListener

        class Partial(base):
            def on_meeting_booked(self, meeting):
                pass

            def on_meeting_cancelled(self, meeting):
                pass

        with self.assertRaises(TypeError):
            Partial()


if __name__ == "__main__":
    unittest.main()
