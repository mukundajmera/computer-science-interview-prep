import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Tests for the v3-optimized meeting room scheduler: cancel, reschedule, recurring bookings, retries and tree removal.
 * Compile with the v3-optimized folder only: all three versions use the default package.
 */
class MeetingRoomSchedulerV3Test {

    private static class Rec implements NotificationListener {
        final List<Meeting> booked = new ArrayList<>();
        final List<Meeting> cancelled = new ArrayList<>();
        final List<Meeting> rescheduled = new ArrayList<>();

        @Override
        public void onMeetingBooked(Meeting meeting) {
            booked.add(meeting);
        }

        @Override
        public void onMeetingCancelled(Meeting meeting) {
            cancelled.add(meeting);
        }

        @Override
        public void onMeetingRescheduled(Meeting meeting) {
            rescheduled.add(meeting);
        }
    }

    private MeetingRoomScheduler sched;
    private User alice;
    private User bob;

    @BeforeEach
    void setUp() {
        sched = new MeetingRoomScheduler(new BestFitAllocationStrategy());
        alice = new User("U1", "Alice", "alice@example.com");
        bob = new User("U2", "Bob", "bob@example.com");
    }

    private MeetingRoom room(String id, int cap, String... amenities) {
        MeetingRoom r = new MeetingRoom(id, cap, new ArrayList<>(Arrays.asList(amenities)));
        sched.addRoom(r);
        return r;
    }

    private Meeting book(long start, long end, int cap, List<String> amenities, List<User> who) {
        return sched.bookMeeting("T", cap, new Interval(start, end), amenities, who);
    }

    private Meeting book(long start, long end) {
        return book(start, end, 5, Arrays.asList("Projector"), Arrays.asList(alice));
    }

    private static List<String> ids(List<Meeting> ms) {
        List<String> out = new ArrayList<>();
        for (Meeting m : ms) {
            out.add(m.getId());
        }
        return out;
    }

    private static String slots(List<Interval> list) {
        StringBuilder sb = new StringBuilder();
        for (Interval i : list) {
            sb.append(i.toString());
        }
        return sb.toString();
    }

    @Test
    void intervalRejectsEmptyAndReversedRanges() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> new Interval(5, 5));
        assertEquals("Start time must be before end time", e.getMessage());
        assertThrows(IllegalArgumentException.class, () -> new Interval(9, 3));
    }

    @Test
    void intervalOverlapRules() {
        Interval a = new Interval(10, 20);
        assertTrue(a.overlaps(new Interval(15, 25)));
        assertTrue(a.overlaps(new Interval(12, 14)));
        assertTrue(new Interval(0, 100).overlaps(a));
        assertFalse(a.overlaps(new Interval(20, 30)));
        assertFalse(a.overlaps(new Interval(0, 10)));
        assertEquals("[10, 20)", a.toString());
    }

    @Test
    void roomAcceptsTouchingMeetingsAndRejectsOverlap() {
        MeetingRoom r = new MeetingRoom("R1", 10, new ArrayList<>());
        Meeting m1 = new Meeting("a", "A", new Interval(100, 200), new ArrayList<>(), r);
        Meeting m2 = new Meeting("b", "B", new Interval(150, 250), new ArrayList<>(), r);
        Meeting m3 = new Meeting("c", "C", new Interval(200, 300), new ArrayList<>(), r);
        assertTrue(r.bookMeeting(m1));
        assertFalse(r.bookMeeting(m2));
        assertTrue(r.bookMeeting(m3));
        assertEquals(Arrays.asList("a", "c"), ids(r.getBookedMeetings()));
    }

    @Test
    void roomCopiesItsAmenitiesAndMeetingsList() {
        List<String> am = new ArrayList<>(Arrays.asList("Projector"));
        MeetingRoom r = new MeetingRoom("R1", 4, am);
        am.add("Phone");
        assertEquals(Arrays.asList("Projector"), r.getAmenities());
        r.bookMeeting(new Meeting("a", "A", new Interval(1, 2), new ArrayList<>(), r));
        r.getBookedMeetings().clear();
        assertEquals(1, r.getBookedMeetings().size());
    }

    @Test
    void bestFitPicksTheSmallestRoomThatFits() {
        room("Big", 20, "Projector");
        room("Mid", 8, "Projector");
        room("Small", 3, "Projector");
        assertEquals("Mid", book(100, 200).getRoom().getId());
    }

    @Test
    void bestFitFiltersOnCapacityAndAmenities() {
        room("R1", 5, "Projector");
        room("R2", 15, "Whiteboard");
        room("R3", 20, "Projector", "Whiteboard");
        assertEquals("R3", book(100, 200, 10, Arrays.asList("Projector"), Arrays.asList(alice)).getRoom().getId());
        assertEquals("R1", book(300, 400, 5, Arrays.asList("Projector"), Arrays.asList(alice)).getRoom().getId());
        assertNull(book(500, 600, 50, Arrays.asList("Projector"), Arrays.asList(alice)));
        assertNull(book(500, 600, 5, Arrays.asList("Piano"), Arrays.asList(alice)));
    }

    @Test
    void aBusyRoomIsSkippedForTheNextBest() {
        room("Small", 5, "Projector");
        room("Large", 20, "Projector");
        assertEquals("Small", book(100, 200).getRoom().getId());
        assertEquals("Large", book(150, 250).getRoom().getId());
        assertNull(book(160, 170));
    }

    @Test
    void noRoomsMeansNoMeeting() {
        assertNull(book(100, 200));
    }

    @Test
    void meetingIdsCountUpAndFailuresDoNotUseOne() {
        room("R1", 10, "Projector");
        assertNull(book(100, 200, 500, Arrays.asList("Projector"), Arrays.asList(alice)));
        assertEquals("M1", book(100, 200).getId());
        assertEquals("M2", book(200, 300).getId());
    }

    @Test
    void meetingKeepsACopyOfItsAttendeesAndExposesThemReadOnly() {
        room("R1", 10, "Projector");
        List<User> people = new ArrayList<>(Arrays.asList(alice));
        Meeting m = book(100, 200, 5, Arrays.asList("Projector"), people);
        people.add(bob);
        assertEquals(1, m.getAttendees().size());
        assertThrows(UnsupportedOperationException.class, () -> m.getAttendees().add(bob));
    }

    @Test
    void lastTwentyMeetingsAreNewestFirst() {
        room("R1", 50, "Projector");
        for (int i = 0; i < 25; i++) {
            assertNotNull(book(i * 10, i * 10 + 5));
        }
        List<Meeting> mine = sched.getLast20MeetingsForUser("U1");
        assertEquals(20, mine.size());
        assertEquals(240, mine.get(0).getInterval().getStartTime());
        assertEquals(50, mine.get(19).getInterval().getStartTime());
        assertEquals(ids(mine), ids(sched.getLast20MeetingsForRoom("R1")));
        assertEquals(0, sched.getLast20MeetingsForUser("nobody").size());
        assertEquals(0, sched.getLast20MeetingsForRoom("nope").size());
    }

    @Test
    void everyAttendeeGetsTheMeetingInTheirHistory() {
        room("R1", 10, "Projector");
        Meeting m = book(100, 200, 5, Arrays.asList("Projector"), Arrays.asList(alice, bob));
        assertEquals(Arrays.asList(m.getId()), ids(sched.getLast20MeetingsForUser("U1")));
        assertEquals(Arrays.asList(m.getId()), ids(sched.getLast20MeetingsForUser("U2")));
    }

    @Test
    void bookedNotificationFiresOncePerListener() {
        room("R1", 10, "Projector");
        Rec l1 = new Rec();
        Rec l2 = new Rec();
        sched.addNotificationListener(l1);
        sched.addNotificationListener(l2);
        Meeting m = book(100, 200);
        assertEquals(Arrays.asList(m.getId()), ids(l1.booked));
        assertEquals(Arrays.asList(m.getId()), ids(l2.booked));
        assertNull(book(150, 160, 500, Arrays.asList("Projector"), Arrays.asList(alice)));
        assertEquals(1, l1.booked.size());
    }

    @Test
    void freeSlotsWithNoMeetingsIsTheWholeWindow() {
        assertEquals("[0, 100)", slots(sched.findCommonFreeSlots(Arrays.asList(alice), 0, 100)));
    }

    @Test
    void freeSlotsAroundMeetings() {
        room("R1", 10, "Projector");
        book(20, 30);
        book(30, 40);
        book(60, 70);
        assertEquals("[0, 20)[40, 60)[70, 100)", slots(sched.findCommonFreeSlots(Arrays.asList(alice), 0, 100)));
    }

    @Test
    void freeSlotsMergeUsersAndClipToTheWindow() {
        room("R1", 10, "Projector");
        room("R2", 10, "Projector");
        book(10, 30, 5, Arrays.asList("Projector"), Arrays.asList(alice));
        book(20, 50, 5, Arrays.asList("Projector"), Arrays.asList(bob));
        assertEquals("[0, 10)", slots(sched.findCommonFreeSlots(Arrays.asList(alice, bob), 0, 40)));
        assertEquals("[0, 10)[50, 100)", slots(sched.findCommonFreeSlots(Arrays.asList(alice, bob), 0, 100)));
    }

    @Test
    void freeSlotsWhenAMeetingCoversTheWindowOrLiesOutsideIt() {
        room("R1", 10, "Projector");
        book(0, 200);
        assertEquals("", slots(sched.findCommonFreeSlots(Arrays.asList(alice), 50, 150)));
        MeetingRoom unused = room("R2", 10, "Projector");
        sched = new MeetingRoomScheduler(new BestFitAllocationStrategy());
        sched.addRoom(unused);
        book(0, 50);
        book(300, 400);
        assertEquals("[100, 200)", slots(sched.findCommonFreeSlots(Arrays.asList(alice), 100, 200)));
    }

    private Meeting tm(String id, long a, long b) {
        return new Meeting(id, id, new Interval(a, b), new ArrayList<>(), null);
    }

    @Test
    void emptyTreeHasNoOverlapAndNoMeetings() {
        IntervalTree t = new IntervalTree();
        assertFalse(t.hasOverlap(new Interval(0, 10)));
        assertEquals(0, t.getAllMeetings().size());
    }

    @Test
    void treeReturnsMeetingsInStartOrder() {
        IntervalTree t = new IntervalTree();
        t.insert(tm("c", 50, 60));
        t.insert(tm("a", 10, 20));
        t.insert(tm("b", 30, 40));
        t.insert(tm("d", 70, 80));
        assertEquals(Arrays.asList("a", "b", "c", "d"), ids(t.getAllMeetings()));
    }

    @Test
    void equalStartTimesAreBothKept() {
        IntervalTree t = new IntervalTree();
        t.insert(tm("a", 10, 20));
        t.insert(tm("b", 10, 15));
        assertEquals(Arrays.asList("a", "b"), ids(t.getAllMeetings()));
    }

    @Test
    void aLongLeftMeetingStillBlocksALateProbe() {
        IntervalTree t = new IntervalTree();
        t.insert(tm("mid", 50, 55));
        t.insert(tm("left", 10, 400));
        t.insert(tm("right", 90, 95));
        assertTrue(t.hasOverlap(new Interval(300, 310)));
        assertFalse(t.hasOverlap(new Interval(400, 410)));
    }

    @Test
    void touchingRangesDoNotOverlap() {
        IntervalTree t = new IntervalTree();
        t.insert(tm("a", 10, 20));
        assertFalse(t.hasOverlap(new Interval(20, 30)));
        assertFalse(t.hasOverlap(new Interval(0, 10)));
        assertTrue(t.hasOverlap(new Interval(19, 21)));
    }

    @Test
    void overlapAnswersMatchABruteForceScan() {
        java.util.Random rng = new java.util.Random(7);
        IntervalTree t = new IntervalTree();
        List<Interval> stored = new ArrayList<>();
        for (int i = 0; i < 120; i++) {
            long a = rng.nextInt(1000);
            Interval iv = new Interval(a, a + 1 + rng.nextInt(40));
            boolean clash = false;
            for (Interval s : stored) {
                clash |= iv.overlaps(s);
            }
            if (!clash) {
                t.insert(new Meeting("m" + i, "m", iv, new ArrayList<>(), null));
                stored.add(iv);
            }
        }
        assertTrue(stored.size() > 10);
        for (int i = 0; i < 400; i++) {
            long a = rng.nextInt(1000);
            Interval probe = new Interval(a, a + 1 + rng.nextInt(60));
            boolean expected = false;
            for (Interval s : stored) {
                expected |= probe.overlaps(s);
            }
            assertEquals(expected, t.hasOverlap(probe));
        }
    }

    @Test
    void treeRemoveHandlesLeafOneChildAndTwoChildNodes() {
        IntervalTree t = new IntervalTree();
        Meeting m = tm("m", 50, 60), l = tm("l", 20, 30), r = tm("r", 80, 90), ll = tm("ll", 10, 15), rl = tm("rl", 70, 75);
        for (Meeting x : new Meeting[] {m, l, r, ll, rl}) {
            t.insert(x);
        }
        t.remove(ll);
        assertEquals(Arrays.asList("l", "m", "rl", "r"), ids(t.getAllMeetings()));
        t.remove(m);
        assertEquals(Arrays.asList("l", "rl", "r"), ids(t.getAllMeetings()));
        assertFalse(t.hasOverlap(new Interval(40, 60)));
        assertTrue(t.hasOverlap(new Interval(72, 73)));
        t.remove(l);
        assertEquals(Arrays.asList("rl", "r"), ids(t.getAllMeetings()));
    }

    @Test
    void treeRemoveFreesTheLongRange() {
        IntervalTree t = new IntervalTree();
        Meeting big = tm("big", 10, 500);
        t.insert(tm("a", 5, 8));
        t.insert(big);
        assertTrue(t.hasOverlap(new Interval(300, 310)));
        t.remove(big);
        assertFalse(t.hasOverlap(new Interval(300, 310)));
    }

    @Test
    void treeRemoveOfAnUnknownMeetingChangesNothing() {
        IntervalTree t = new IntervalTree();
        t.insert(tm("a", 10, 20));
        t.remove(tm("ghost", 10, 20));
        t.remove(tm("other", 99, 100));
        assertEquals(Arrays.asList("a"), ids(t.getAllMeetings()));
    }

    @Test
    void treeRemovePicksTheRightMeetingAmongEqualStarts() {
        IntervalTree t = new IntervalTree();
        Meeting a = tm("a", 10, 20), b = tm("b", 10, 30), c = tm("c", 10, 40);
        t.insert(a);
        t.insert(b);
        t.insert(c);
        t.remove(b);
        assertEquals(Arrays.asList("a", "c"), ids(t.getAllMeetings()));
        assertTrue(t.hasOverlap(new Interval(35, 38)));
    }

    @Test
    void cancelFreesTheSlotAndTheHistory() {
        room("R1", 10, "Projector");
        Meeting m = book(100, 200);
        assertTrue(sched.cancelMeeting(m.getId()));
        assertEquals(0, sched.getLast20MeetingsForUser("U1").size());
        assertEquals(0, sched.getLast20MeetingsForRoom("R1").size());
        assertNotNull(book(100, 200));
    }

    @Test
    void cancelOfAnUnknownIdIsFalseAndSilent() {
        room("R1", 10, "Projector");
        Rec l = new Rec();
        sched.addNotificationListener(l);
        assertFalse(sched.cancelMeeting("M99"));
        assertEquals(0, l.cancelled.size());
    }

    @Test
    void cancelNotifiesAndKeepsOtherMeetings() {
        room("R1", 20, "Projector");
        Rec l = new Rec();
        sched.addNotificationListener(l);
        Meeting keep = sched.bookMeeting("keep", 5, new Interval(10, 20), new ArrayList<>(), Arrays.asList(alice, bob));
        Meeting gone = sched.bookMeeting("gone", 5, new Interval(30, 40), new ArrayList<>(), Arrays.asList(alice));
        assertTrue(sched.cancelMeeting(gone.getId()));
        assertEquals(Arrays.asList(gone.getId()), ids(l.cancelled));
        assertEquals(Arrays.asList(keep.getId()), ids(sched.getLast20MeetingsForUser("U1")));
        assertEquals(Arrays.asList(keep.getId()), ids(sched.getLast20MeetingsForUser("U2")));
    }

    @Test
    void rescheduleMovesTheMeetingAndNotifies() {
        room("R1", 10, "Projector");
        Rec l = new Rec();
        sched.addNotificationListener(l);
        Meeting old = book(100, 200);
        Meeting moved = sched.rescheduleMeeting(old.getId(), new Interval(300, 400));
        assertEquals(300, moved.getInterval().getStartTime());
        assertNotEquals(old.getId(), moved.getId());
        assertEquals(Arrays.asList(moved.getId()), ids(l.rescheduled));
        assertEquals(Arrays.asList(old.getId()), ids(l.cancelled));
        assertEquals(Arrays.asList(moved.getId()), ids(sched.getLast20MeetingsForRoom("R1")));
    }

    @Test
    void rescheduleOfAnUnknownMeetingReturnsNull() {
        room("R1", 10, "Projector");
        assertNull(sched.rescheduleMeeting("M42", new Interval(1, 2)));
    }

    @Test
    void aFailedRescheduleLosesTheOriginalMeeting() {
        // Pinned as current behavior (DEFECT candidate): the old meeting is cancelled before the
        // new slot is tried, and nothing restores it when the new slot is taken.
        room("R1", 10, "Projector");
        Meeting keep = book(300, 400);
        Meeting old = book(100, 200);
        assertNull(sched.rescheduleMeeting(old.getId(), new Interval(350, 360)));
        assertEquals(Arrays.asList(keep.getId()), ids(sched.getLast20MeetingsForRoom("R1")));
    }

    @Test
    void rescheduleForgetsTheAmenityRequirement() {
        // Pinned as current behavior: the re-booking passes no amenities, so best fit can pick a
        // smaller room without the amenity the first booking needed.
        room("Proj", 10, "Projector");
        room("Plain", 2);
        Meeting first = book(100, 200, 1, Arrays.asList("Projector"), Arrays.asList(alice));
        assertEquals("Proj", first.getRoom().getId());
        Meeting moved = sched.rescheduleMeeting(first.getId(), new Interval(300, 400));
        assertEquals("Plain", moved.getRoom().getId());
    }

    @Test
    void dailyAndWeeklyRecurrenceStepByWholeDays() {
        room("R1", 10, "Projector");
        List<Meeting> daily = sched.bookMeeting("D", 5, new Interval(100, 200), new ArrayList<>(), Arrays.asList(alice), "daily", 3);
        assertEquals(3, daily.size());
        for (int i = 0; i < 3; i++) {
            assertEquals(100 + i * 86400L, daily.get(i).getInterval().getStartTime());
            assertEquals(200 + i * 86400L, daily.get(i).getInterval().getEndTime());
        }
        List<Meeting> weekly = sched.bookMeeting("W", 5, new Interval(1000, 1100), new ArrayList<>(), Arrays.asList(alice), "weekly", 2);
        assertEquals(1000 + 7 * 86400L, weekly.get(1).getInterval().getStartTime());
        assertEquals(1100 + 7 * 86400L, weekly.get(1).getInterval().getEndTime());
    }

    @Test
    void noRecurrenceOrUnknownRecurrenceBooksOne() {
        room("R1", 10, "Projector");
        assertEquals(1, sched.bookMeeting("A", 5, new Interval(100, 200), new ArrayList<>(), Arrays.asList(alice), null, 5).size());
        assertEquals(1, sched.bookMeeting("B", 5, new Interval(300, 400), new ArrayList<>(), Arrays.asList(alice), "monthly", 5).size());
        assertEquals(0, sched.bookMeeting("C", 5, new Interval(500, 600), new ArrayList<>(), Arrays.asList(alice), "daily", 0).size());
    }

    @Test
    void recurrenceStopsAtTheFirstConflict() {
        room("R1", 10, "Projector");
        book(100 + 86400, 200 + 86400);
        List<Meeting> got = sched.bookMeeting("D", 5, new Interval(100, 200), new ArrayList<>(), Arrays.asList(alice), "daily", 4);
        assertEquals(1, got.size());
        assertEquals(100, got.get(0).getInterval().getStartTime());
    }

    @Test
    void retriesStopAfterThreeAndBurnMeetingIds() {
        // Pinned as current behavior: a strategy that keeps returning a busy room makes three
        // booking attempts, and each attempt takes a meeting id.
        MeetingRoom r = new MeetingRoom("R1", 10, new ArrayList<>());
        r.bookMeeting(new Meeting("x", "X", new Interval(100, 200), new ArrayList<>(), r));
        int[] calls = {0};
        RoomAllocationStrategy stubborn = (rooms, capacity, interval, amenities) -> {
            calls[0]++;
            return r;
        };
        MeetingRoomScheduler s = new MeetingRoomScheduler(stubborn);
        s.addRoom(r);
        assertEquals(0, s.bookMeeting("T", 1, new Interval(150, 160), new ArrayList<>(), Arrays.asList(alice), null, 1).size());
        assertEquals(3, calls[0]);
        Meeting ok = s.bookMeeting("T", 1, new Interval(300, 310), new ArrayList<>(), Arrays.asList(alice));
        assertEquals("M4", ok.getId());
    }

    @Test
    void amenitiesListIsAFreshCopyInV3() {
        MeetingRoom r = new MeetingRoom("R1", 4, new ArrayList<>(Arrays.asList("Projector")));
        r.getAmenities().add("Piano");
        assertEquals(1, r.getAmenities().size());
    }

    @Test
    void roomCancelAndHasOverlap() {
        MeetingRoom r = new MeetingRoom("R1", 4, new ArrayList<>());
        assertFalse(r.hasOverlap(new Interval(1, 5)));
        Meeting m = new Meeting("a", "A", new Interval(10, 20), new ArrayList<>(), r);
        r.bookMeeting(m);
        assertTrue(r.hasOverlap(new Interval(15, 18)));
        assertSame(m, r.cancelMeeting("a"));
        assertNull(r.cancelMeeting("a"));
        assertFalse(r.hasOverlap(new Interval(15, 18)));
    }
}
