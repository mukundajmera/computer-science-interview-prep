import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MeetingTest {

    @Test
    public void testMeetingCreationAndGetters() {
        Interval interval = new Interval(10, 20);
        MeetingRoom room = new MeetingRoom("Room1", 5, Collections.emptyList());
        List<User> attendees = new ArrayList<>();
        attendees.add(new User("U1", "Alice", "alice@test.com"));
        
        Meeting meeting = new Meeting("M1", "Project Sync", interval, attendees, room);
        
        Assertions.assertEquals("M1", meeting.getId());
        Assertions.assertEquals("Project Sync", meeting.getTitle());
        Assertions.assertEquals(interval, meeting.getInterval());
        Assertions.assertEquals(1, meeting.getAttendees().size());
    }

    @Test
    public void testMeetingWithEmptyAttendeesList() {
        Interval interval = new Interval(100, 200);
        MeetingRoom room = new MeetingRoom("Room2", 10, Collections.emptyList());
        
        Meeting meeting = new Meeting("M2", "Empty Meeting", interval, Collections.emptyList(), room);
        
        Assertions.assertNotNull(meeting);
        Assertions.assertEquals(0, meeting.getAttendees().size());
        Assertions.assertEquals(room, meeting.getRoom());
    }

    @Test
    public void testInvalidIntervalThrowsException() {
        // Testing the dependency (Interval) which is used by Meeting constructor
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Interval(50, 50);
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Interval(100, 50);
        });
    }
}
