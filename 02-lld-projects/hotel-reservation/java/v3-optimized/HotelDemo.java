import enums.RoomType;
import models.Guest;
import models.Reservation;
import models.Room;
import java.time.LocalDate;
import java.util.List;

public class HotelDemo {
    public static void main(String[] args) {
        System.out.println("=== Hotel Reservation System v3 - Optimized Demo ===\n");
        
        // Get hotel instance
        Hotel hotel = Hotel.getInstance("Grand Hotel");
        
        // Add rooms with amenities
        System.out.println("--- Adding Rooms ---");
        Room room101 = new Room("101", RoomType.SINGLE, 1);
        Room room201 = new Room("201", RoomType.DOUBLE, 2);
        Room room301 = new Room("301", RoomType.DELUXE, 3);
        room301.addAmenity("Ocean View");
        Room room401 = new Room("401", RoomType.SUITE, 4);
        room401.addAmenity("Balcony");
        hotel.addRoom(room101);
        hotel.addRoom(room201);
        hotel.addRoom(room301);
        hotel.addRoom(room401);
        
        // Register guest
        Guest guest = new Guest("G001", "John Smith", "john@email.com", "555-0101");
        hotel.registerGuest(guest);
        
        // Search and book
        System.out.println("\n--- Search and Booking ---");
        LocalDate checkIn = LocalDate.now().plusDays(5);
        LocalDate checkOut = LocalDate.now().plusDays(8);
        
        List<Room> available = hotel.searchAvailableRooms(checkIn, checkOut, RoomType.DELUXE);
        System.out.println("Available deluxe rooms: " + available.size());
        
        Room selectedRoom = available.get(0);
        System.out.println("Selected: " + selectedRoom);
        
        Reservation res = hotel.makeReservation(guest, selectedRoom, checkIn, checkOut);
        res.confirm();
        System.out.println("\n" + res);
        System.out.println("Nights: " + res.getNumberOfNights());
        System.out.println("Total amount: $" + String.format("%.2f", res.getTotalAmount()));
        
        // Check-in
        System.out.println("\n--- Check-In ---");
        hotel.checkIn(res.getReservationId());
        System.out.println("Room status: " + selectedRoom.getStatus());
        
        // Check-out
        System.out.println("\n--- Check-Out ---");
        hotel.checkOut(res.getReservationId());
        System.out.println("Reservation status: " + res.getStatus());
        System.out.println("Room status: " + selectedRoom.getStatus());
        
        // Demonstrate cancellation
        System.out.println("\n--- Cancellation ---");
        Reservation res2 = hotel.makeReservation(guest, room201,
            LocalDate.now().plusDays(30), LocalDate.now().plusDays(32));
        System.out.println("Created: " + res2);
        res2.cancel();
        System.out.println("Status after cancellation: " + res2.getStatus());
        System.out.println("Guest total reservations: " + guest.getReservationHistory().size());
        
        System.out.println("\n=== Demo Complete ===");
    }
}
