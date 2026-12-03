import enums.ReservationStatus;
import enums.RoomStatus;
import enums.RoomType;
import models.Guest;
import models.Reservation;
import models.Room;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Tests for the hotel-reservation v3-optimized track.
// Pinned as current behavior: the v3-optimized Java sources are exact copies of v1-basic (only the demo differs),
// so these tests also describe v1. The Python v3-optimized track does add behavior; Java does not.
class HotelReservationV3Test {

    private static final LocalDate IN = LocalDate.of(2030, 1, 10);
    private static final LocalDate OUT = LocalDate.of(2030, 1, 13);

    @BeforeEach
    void resetSingleton() throws Exception {
        Field f = Hotel.class.getDeclaredField("instance");
        f.setAccessible(true);
        f.set(null, null);
    }

    private Guest guest() {
        return new Guest("G1", "John", "john@email.com", "555-123");
    }

    @Test
    void reservationTotalIsNightsTimesTheRoomPrice() {
        Room room = new Room("201", RoomType.DOUBLE, 2);
        Reservation res = new Reservation(guest(), room, IN, OUT);
        assertEquals(3, res.getNumberOfNights());
        assertEquals(3 * room.getBasePrice(), res.getTotalAmount(), 0.0001);
        assertEquals(ReservationStatus.PENDING, res.getStatus());
        Reservation sameDay = new Reservation(guest(), room, IN, IN);
        assertEquals(0.0, sameDay.getTotalAmount(), 0.0);
    }

    @Test
    void reservationStatusFollowsTheLifecycleAndCanBeCancelled() {
        Room room = new Room("201", RoomType.DOUBLE, 2);
        Reservation res = new Reservation(guest(), room, IN, OUT);
        res.confirm();
        assertEquals(ReservationStatus.CONFIRMED, res.getStatus());
        res.checkIn();
        assertEquals(ReservationStatus.CHECKED_IN, res.getStatus());
        res.checkOut();
        assertEquals(ReservationStatus.CHECKED_OUT, res.getStatus());
        res.cancel();
        // Pinned as current behavior: there is no transition guard, even a finished stay can be cancelled.
        assertEquals(ReservationStatus.CANCELLED, res.getStatus());
    }

    @Test
    void overlappingDatesAreBlockedAndBackToBackStaysAreBlockedToo() {
        Hotel hotel = Hotel.getInstance("H");
        Room room = new Room("201", RoomType.DOUBLE, 2);
        hotel.addRoom(room);
        Guest g = guest();
        assertNotNull(hotel.makeReservation(g, room, IN, OUT));
        assertNull(hotel.makeReservation(g, room, LocalDate.of(2030, 1, 12), LocalDate.of(2030, 1, 15)));
        // Pinned as current behavior: the Java check is inclusive of the boundary days, so a stay that starts
        // on the check-out day of another is refused. Python v1-v3 allow this.
        assertNull(hotel.makeReservation(g, room, OUT, LocalDate.of(2030, 1, 15)));
        assertNull(hotel.makeReservation(g, room, LocalDate.of(2030, 1, 8), IN));
        assertNotNull(hotel.makeReservation(g, room, LocalDate.of(2030, 1, 14), LocalDate.of(2030, 1, 16)));
        assertEquals(2, g.getReservationHistory().size());
    }

    @Test
    void checkInAndCheckOutMoveTheRoomToOccupiedThenCleaning() {
        Hotel hotel = Hotel.getInstance("H");
        Room room = new Room("201", RoomType.DOUBLE, 2);
        hotel.addRoom(room);
        Reservation res = hotel.makeReservation(guest(), room, IN, OUT);
        hotel.checkIn(res.getReservationId());
        assertEquals(RoomStatus.OCCUPIED, room.getStatus());
        assertEquals(ReservationStatus.CHECKED_IN, res.getStatus());
        assertTrue(hotel.searchAvailableRooms(LocalDate.of(2030, 2, 1), LocalDate.of(2030, 2, 3), null).isEmpty());
        hotel.checkOut(res.getReservationId());
        assertEquals(RoomStatus.CLEANING, room.getStatus());
        hotel.checkIn("RES-unknown");
        assertEquals(RoomStatus.CLEANING, room.getStatus());
    }

    @Test
    void searchFiltersByTypeDatesAndRoomStatus() {
        Hotel hotel = Hotel.getInstance("H");
        Room single = new Room("101", RoomType.SINGLE, 1);
        Room dbl = new Room("201", RoomType.DOUBLE, 2);
        Room broken = new Room("202", RoomType.DOUBLE, 2);
        broken.setStatus(RoomStatus.MAINTENANCE);
        hotel.addRoom(single);
        hotel.addRoom(dbl);
        hotel.addRoom(broken);
        List<Room> doubles = hotel.searchAvailableRooms(IN, OUT, RoomType.DOUBLE);
        assertEquals(1, doubles.size());
        assertSame(dbl, doubles.get(0));
        assertEquals(2, hotel.searchAvailableRooms(IN, OUT, null).size());
        hotel.makeReservation(guest(), dbl, IN, OUT);
        assertTrue(hotel.searchAvailableRooms(IN, OUT, RoomType.DOUBLE).isEmpty());
    }

    @Test
    void hotelIsASingletonThatKeepsTheFirstName() {
        Hotel first = Hotel.getInstance("First");
        Hotel second = Hotel.getInstance("Second");
        assertSame(first, second);
        assertEquals("First", second.getName());
    }

    @Test
    void amenitiesAreReturnedAsACopyAndThePriceCanBeChanged() {
        Room room = new Room("301", RoomType.DELUXE, 3);
        room.addAmenity("Ocean View");
        room.getAmenities().add("Hot Tub");
        assertEquals(1, room.getAmenities().size());
        assertTrue(room.getAmenities().contains("Ocean View"));
        room.setBasePrice(250.0);
        Reservation res = new Reservation(guest(), room, IN, OUT);
        assertEquals(750.0, res.getTotalAmount(), 0.0001);
        assertEquals(3, room.getMaxOccupancy());
    }
}
