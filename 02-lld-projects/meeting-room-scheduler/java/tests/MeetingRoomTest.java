import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MeetingRoomTest {

    @Test
    public void testMeetingRoomInitialization() {
        List<String> amenities = Arrays.asList("Projector", "WiFi");
        MeetingRoom room = new MeetingRoom("Room1", 10, amenities);
        
        Assertions.assertEquals("Room1", room.getId());
        Assertions.assertEquals(10, room.getCapacity());
        Assertions.assertEquals(2, room.getAmenities().size());
    }

    @Test
    public void testBookMeetingSuccessAndOverlap() {
        MeetingRoom room = new MeetingRoom("R1", 5, new ArrayList<>());
        Interval interval = new Interval(10, 20);
        Meeting meeting = new Meeting("M1", "Test", interval, new ArrayList<>(), room);
        
        boolean booked = room.bookMeeting(meeting);
        Assertions.assertTrue(booked);
        
        // Check overlap for same interval
        boolean overlap = room.hasOverlap(new Interval(15, 25));
        Assertions.assertEquals(true, overlap);
        
        // Check no overlap for later interval
        boolean noOverlap = room.hasOverlap(new Interval(20, 30));
        Assertions.assertEquals(false, noOverlap);
    }

    @Test
    public void testCancelMeetingRejection() {
        MeetingRoom room = new MeetingRoom("R1", 5, new ArrayList<>());
        
        // Attempt to cancel a meeting that doesn't exist
        Meeting cancelled = room.cancelMeeting("NonExistentID");
        Assertions.assertNull(cancelled);
        
        // Verify that booking an invalid interval throws exception
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Interval(50, 40);
        });
    }
}
