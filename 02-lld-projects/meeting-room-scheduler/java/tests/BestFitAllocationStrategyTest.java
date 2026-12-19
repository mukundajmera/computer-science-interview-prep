import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class BestFitAllocationStrategyTest {

    @Test
    public void testAllocateRoomSelectsBestFitCapacity() {
        BestFitAllocationStrategy strategy = new BestFitAllocationStrategy();
        MeetingRoom roomSmall = new MeetingRoom("Small", 5, Collections.emptyList());
        MeetingRoom roomLarge = new MeetingRoom("Large", 20, Collections.emptyList());
        List<MeetingRoom> rooms = Arrays.asList(roomSmall, roomLarge);
        
        Interval interval = new Interval(10, 20);
        MeetingRoom result = strategy.allocateRoom(rooms, 4, interval, Collections.emptyList());
        
        Assertions.assertNotNull(result);
        Assertions.assertEquals("Small", result.getId());
    }

    @Test
    public void testAllocateRoomReturnsNullWhenNoRoomsAvailable() {
        BestFitAllocationStrategy strategy = new BestFitAllocationStrategy();
        List<MeetingRoom> rooms = new ArrayList<>();
        
        Interval interval = new Interval(10, 20);
        MeetingRoom result = strategy.allocateRoom(rooms, 10, interval, Collections.emptyList());
        
        Assertions.assertNull(result);
    }

    @Test
    public void testAllocateRoomRejectsRoomWithMissingAmenities() {
        BestFitAllocationStrategy strategy = new BestFitAllocationStrategy();
        MeetingRoom room = new MeetingRoom("R1", 10, Arrays.asList("Projector"));
        List<MeetingRoom> rooms = Collections.singletonList(room);
        
        Interval interval = new Interval(10, 20);
        List<String> requiredAmenities = Arrays.asList("Projector", "Whiteboard");
        
        MeetingRoom result = strategy.allocateRoom(rooms, 5, interval, requiredAmenities);
        
        Assertions.assertNull(result);
    }
}
