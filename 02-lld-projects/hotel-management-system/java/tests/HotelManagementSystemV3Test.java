import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

// Tests for the hotel-management-system v3-optimized track: float folios and no OUT_OF_SERVICE status.
class HotelManagementSystemV3Test {

    private Room inspected(HotelManager manager, String id, RoomType type) {
        Room room = new Room(id, type);
        manager.addRoom(room);
        manager.updateHousekeepingStatus(id, HousekeepingStatus.INSPECTED);
        return room;
    }

    @Test
    void checkInNeedsAnInspectedUnoccupiedRoomOfTheRequestedType() {
        HotelManager manager = new HotelManager();
        manager.addRoom(new Room("1", RoomType.DELUXE));
        Room dirty = new Room("2", RoomType.DELUXE);
        manager.addRoom(dirty);
        manager.updateHousekeepingStatus("2", HousekeepingStatus.DIRTY);
        inspected(manager, "4", RoomType.SUITE);
        assertNull(manager.checkIn("R1", "Ann", RoomType.DELUXE));
        Stay stay = manager.checkIn("R2", "Ann", RoomType.SUITE);
        assertNotNull(stay);
        assertEquals("Ann", stay.getGuestName());
        assertEquals("4", stay.getRoom().getRoomId());
        assertTrue(stay.getRoom().isOccupied());
        assertNull(manager.checkIn("R3", "Bob", RoomType.SUITE));
    }

    @Test
    void checkOutLeavesTheRoomDirtyAndItNeedsInspectionBeforeTheNextGuest() {
        HotelManager manager = new HotelManager();
        Room room = inspected(manager, "1", RoomType.STANDARD);
        manager.checkIn("R1", "Ann", RoomType.STANDARD);
        manager.checkOut("1");
        assertFalse(room.isOccupied());
        assertEquals(HousekeepingStatus.DIRTY, room.getStatus());
        assertNull(manager.checkIn("R2", "Bob", RoomType.STANDARD));
        manager.updateHousekeepingStatus("1", HousekeepingStatus.INSPECTED);
        assertEquals("Bob", manager.checkIn("R2", "Bob", RoomType.STANDARD).getGuestName());
    }

    @Test
    void everyIssuedKeyIsDeactivatedAtCheckOutAndTheKeyListIsACopy() {
        HotelManager manager = new HotelManager();
        inspected(manager, "7", RoomType.STANDARD);
        Stay stay = manager.checkIn("R1", "Ann", RoomType.STANDARD);
        RoomKey k1 = stay.issueKey();
        RoomKey k2 = stay.issueKey();
        assertNotSame(k1, k2);
        assertEquals(2, stay.getKeys().size());
        stay.getKeys().clear();
        assertEquals(2, stay.getKeys().size());
        assertTrue(k1.isActive() && k2.isActive());
        manager.checkOut("7");
        assertFalse(k1.isActive());
        assertFalse(k2.isActive());
    }

    @Test
    void unsettledCheckOutIsRefusedAndLeavesEverythingAsItWas() {
        HotelManager manager = new HotelManager();
        Room room = inspected(manager, "1", RoomType.STANDARD);
        Stay stay = manager.checkIn("R1", "Ann", RoomType.STANDARD);
        RoomKey key = stay.issueKey();
        manager.postCharge("1", "Laundry", 20.0);
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> manager.checkOut("1"));
        assertTrue(e.getMessage().contains("Folio must be settled before check-out"));
        assertTrue(room.isOccupied());
        assertEquals(HousekeepingStatus.INSPECTED, room.getStatus());
        assertTrue(key.isActive());
        manager.settleFolio("1", 20.0);
        manager.checkOut("1");
        assertFalse(key.isActive());
    }

    @Test
    void overpaymentIsRejectedAndPartialPaymentsReduceTheBalance() {
        HotelManager manager = new HotelManager();
        inspected(manager, "1", RoomType.STANDARD);
        Stay stay = manager.checkIn("R1", "Ann", RoomType.STANDARD);
        manager.postCharge("1", "Spa", 100.0);
        manager.settleFolio("1", 40.0);
        assertEquals(60.0, stay.getFolio().getBalance(), 0.0);
        assertThrows(IllegalArgumentException.class, () -> manager.settleFolio("1", 60.01));
        assertEquals(60.0, stay.getFolio().getBalance(), 0.0);
    }

    @Test
    void postingToAnUnoccupiedRoomFailsButSettleAndCheckOutIgnoreIt() {
        HotelManager manager = new HotelManager();
        inspected(manager, "1", RoomType.STANDARD);
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> manager.postCharge("1", "x", 1.0));
        assertTrue(e.getMessage().contains("Room is not occupied"));
        // Pinned as current behavior: unlike Python (which raises ValueError in v2 and v3), Java silently
        // ignores settleFolio and checkOut for a room without a stay.
        manager.settleFolio("9", 1.0);
        manager.checkOut("9");
        manager.checkOut("1");
    }

    @Test
    void competingCheckInsForOneRoomGiveExactlyOneStay() throws Exception {
        HotelManager manager = new HotelManager();
        inspected(manager, "1", RoomType.STANDARD);
        int n = 10;
        CyclicBarrier barrier = new CyclicBarrier(n);
        AtomicInteger wins = new AtomicInteger();
        Thread[] threads = new Thread[n];
        for (int i = 0; i < n; i++) {
            final int id = i;
            threads[i] = new Thread(() -> {
                try {
                    barrier.await();
                } catch (Exception e) {
                    return;
                }
                if (manager.checkIn("R" + id, "G" + id, RoomType.STANDARD) != null) {
                    wins.incrementAndGet();
                }
            });
            threads[i].start();
        }
        for (Thread t : threads) {
            t.join(5000);
        }
        assertEquals(1, wins.get());
    }

    @Test
    void folioFloatBalanceLeavesARoundingRemainderThatBlocksCheckOut() {
        HotelManager manager = new HotelManager();
        Room room = inspected(manager, "1", RoomType.STANDARD);
        Stay stay = manager.checkIn("R1", "Ann", RoomType.STANDARD);
        manager.postCharge("1", "Snack", 0.1);
        manager.postCharge("1", "Drink", 0.2);
        assertEquals(0.1 + 0.2, stay.getFolio().getBalance(), 0.0);
        manager.settleFolio("1", 0.3);
        // Pinned as current behavior (a real defect): v2 keeps cents, v3 keeps doubles, so paying 0.30 for
        // 0.10 + 0.20 leaves a tiny positive balance and check-out is refused.
        assertTrue(stay.getFolio().getBalance() > 0.0 && stay.getFolio().getBalance() < 1e-9);
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> manager.checkOut("1"));
        assertTrue(e.getMessage().contains("Folio must be settled before check-out"));
        assertTrue(room.isOccupied());
    }

    @Test
    void amountsThatAreExactInBinarySettleAndCheckOut() {
        HotelManager manager = new HotelManager();
        inspected(manager, "1", RoomType.STANDARD);
        Stay stay = manager.checkIn("R1", "Ann", RoomType.STANDARD);
        manager.postCharge("1", "Room service", 50.0);
        manager.postCharge("1", "Spa", 100.5);
        assertEquals(150.5, stay.getFolio().getBalance(), 0.0);
        manager.settleFolio("1", 100.0);
        assertThrows(IllegalArgumentException.class, () -> manager.settleFolio("1", 51.0));
        manager.settleFolio("1", 50.5);
        manager.checkOut("1");
        assertFalse(stay.getRoom().isOccupied());
    }

    @Test
    void housekeepingStatusHasNoOutOfServiceValue() {
        assertEquals(3, HousekeepingStatus.values().length);
        assertEquals(HousekeepingStatus.INSPECTED, HousekeepingStatus.valueOf("INSPECTED"));
        assertThrows(IllegalArgumentException.class, () -> HousekeepingStatus.valueOf("OUT_OF_SERVICE"));
    }
}
