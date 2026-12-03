import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Tests for the v1-basic meeting room scheduler. The old file in this folder tested v3 only and moved to MeetingRoomSchedulerV3Test.
 * Compile with the v1-basic folder only: all three versions use the default package.
 */
class MeetingRoomSchedulerTest {

    private static class Rec implements NotificationListener {
        final List<Meeting> booked = new ArrayList<>();
        final List<Meeting> cancelled = new ArrayList<>();

        @Override
        public void onMeetingBooked(Meeting meeting) {
            booked.add(meeting);
        }

        @Override
        public void onMeetingCancelled(Meeting meeting) {
            cancelled.add(meeting);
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

    @Test
    void amenitiesListIsReadOnlyInV1() {
        // Pinned as current behavior: v1 returns an unmodifiable view, v3 returns a fresh copy.
        MeetingRoom r = new MeetingRoom("R1", 4, new ArrayList<>(Arrays.asList("Projector")));
        assertThrows(UnsupportedOperationException.class, () -> r.getAmenities().add("Piano"));
    }

    @Test
    void v1HasNoCancelRescheduleRecurrenceOrTree() throws Exception {
        // Pinned as current behavior: v1 only books and queries.
        for (java.lang.reflect.Method m : MeetingRoomScheduler.class.getDeclaredMethods()) {
            assertNotEquals("cancelMeeting", m.getName());
            assertNotEquals("rescheduleMeeting", m.getName());
        }
        assertEquals(5, MeetingRoomScheduler.class.getMethod("bookMeeting",
                String.class, int.class, Interval.class, List.class, List.class).getParameterCount());
        assertEquals(2, NotificationListener.class.getDeclaredMethods().length);
        for (java.lang.reflect.Method m : MeetingRoom.class.getDeclaredMethods()) {
            assertNotEquals("hasOverlap", m.getName());
        }
    }
}
