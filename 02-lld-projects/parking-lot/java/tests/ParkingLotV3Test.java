package v3_optimized;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tests for the v3-optimized track of parking-lot (Java).
 *
 * v3 grew from v1 (no payments or reservations) and adds concurrency:
 * synchronized singleton accessors, concurrent maps with a putIfAbsent
 * double-park rollback, and the ParkingPricingPolicy extension interface.
 */
class ParkingLotV3Test {

    @BeforeEach
    void setUp() {
        ParkingLot.resetInstance();
    }

    @AfterEach
    void tearDown() {
        ParkingLot.resetInstance();
    }

    private ParkingLot lotWithFloor() {
        ParkingLot lot = ParkingLot.getInstance();
        lot.addFloor(10, 30, 10);
        return lot;
    }

    @Test
    void concurrentParking() throws Exception {
        ParkingLot lot = lotWithFloor();
        List<Ticket> tickets = java.util.Collections.synchronizedList(new ArrayList<>());

        Runnable worker = () -> {
            for (int i = 0; i < 5; i++) {
                Ticket t = lot.parkVehicle(new Car(Thread.currentThread().getName() + "-" + i));
                if (t != null) {
                    tickets.add(t);
                }
            }
        };
        Thread[] threads = new Thread[8];
        for (int i = 0; i < 8; i++) {
            threads[i] = new Thread(worker, "T" + i);
            threads[i].start();
        }
        for (Thread t : threads) {
            t.join();
        }

        assertEquals(40, tickets.size());
        assertEquals(40, lot.getActiveVehicleCount());
    }

    @Test
    void sameCarRaceParksOnceAndRollsBack() throws Exception {
        // The double-park guard is putIfAbsent plus a spot rollback, so the
        // losing threads free the spots they took.
        ParkingLot lot = lotWithFloor();
        int carsBefore = lot.getAvailableSpots(VehicleType.CAR);
        AtomicInteger wins = new AtomicInteger();
        CountDownLatch gate = new CountDownLatch(1);

        Runnable race = () -> {
            try {
                gate.await();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            if (lot.parkVehicle(new Car("SAME-001")) != null) {
                wins.incrementAndGet();
            }
        };
        Thread[] threads = new Thread[10];
        for (int i = 0; i < 10; i++) {
            threads[i] = new Thread(race);
            threads[i].start();
        }
        gate.countDown();
        for (Thread t : threads) {
            t.join();
        }

        assertEquals(1, wins.get());
        assertEquals(1, lot.getActiveVehicleCount());
        assertEquals(carsBefore - 1, lot.getAvailableSpots(VehicleType.CAR));
    }

    @Test
    void parkAndUnparkRaceReturnsToZero() throws Exception {
        ParkingLot lot = lotWithFloor();

        Runnable worker = () -> {
            for (int i = 0; i < 5; i++) {
                Ticket t = lot.parkVehicle(new Car(Thread.currentThread().getName() + "-" + i));
                if (t != null) {
                    lot.unparkVehicle(t);
                }
            }
        };
        Thread[] threads = new Thread[8];
        for (int i = 0; i < 8; i++) {
            threads[i] = new Thread(worker, "W" + i);
            threads[i].start();
        }
        for (Thread t : threads) {
            t.join();
        }

        assertEquals(0, lot.getActiveVehicleCount());
        assertEquals(40, lot.getAvailableSpots(VehicleType.CAR));
    }

    @Test
    void racingGetInstanceSharesOneLot() throws Exception {
        ParkingLot.resetInstance();
        List<ParkingLot> lots = java.util.Collections.synchronizedList(new ArrayList<>());
        CountDownLatch gate = new CountDownLatch(1);

        Runnable getter = () -> {
            try {
                gate.await();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            lots.add(ParkingLot.getInstance());
        };
        Thread[] threads = new Thread[10];
        for (int i = 0; i < 10; i++) {
            threads[i] = new Thread(getter);
            threads[i].start();
        }
        gate.countDown();
        for (Thread t : threads) {
            t.join();
        }

        assertEquals(10, lots.size());
        for (ParkingLot other : lots) {
            assertSame(lots.get(0), other);
        }
    }

    @Test
    void unparkWithAUsedTicketReturnsMinusOne() {
        ParkingLot lot = lotWithFloor();
        Ticket ticket = lot.parkVehicle(new Car("C-001"));
        lot.unparkVehicle(ticket);
        assertEquals(-1.0, lot.unparkVehicle(ticket));
    }

    @Test
    void parkNullThrows() {
        ParkingLot lot = lotWithFloor();
        assertThrows(IllegalArgumentException.class, () -> lot.parkVehicle(null));
    }

    @Test
    void v3HasNoPaymentsOrReservations() {
        // Pinned as current behavior: v3 grew from v1. The v2 Payment class
        // and PaymentMethod enum do not exist here (Python v3 matches).
        assertThrows(ClassNotFoundException.class, () -> Class.forName("v3_optimized.Payment"));
        assertThrows(ClassNotFoundException.class, () -> Class.forName("v3_optimized.PaymentMethod"));
        for (java.lang.reflect.Method m : ParkingLot.class.getDeclaredMethods()) {
            if (m.getName().toLowerCase().contains("reserv")) fail(m.getName());
        }
    }

    @Test
    void pricingPolicyContractIsUsable() {
        // ParkingPricingPolicy is the v3 extension point; a lambda
        // implementation prices a ticket.
        ParkingPricingPolicy flat = ticket -> 7.5;
        ParkingSpot spot = new ParkingSpot("F1-C001", SpotType.COMPACT_SPOT, 1);
        Car car = new Car("C-002");
        spot.park(car);
        assertEquals(7.5, flat.calculateFee(new Ticket(car, spot)));
    }

    /** A car that counts how often the lot looks at its type (done when asking a floor for a spot). */
    private static class CountingCar extends Car {
        final AtomicInteger typeReads = new AtomicInteger();
        CountingCar(String plate) { super(plate); }
        @Override public VehicleType getType() {
            typeReads.incrementAndGet();
            return super.getType();
        }
    }

    @Test
    void duplicatePlateIsRejectedBeforeAnySpotIsTaken() {
        ParkingLot lot = lotWithFloor();
        assertNotNull(lot.parkVehicle(new Car("DUP-1")));
        CountingCar dup = new CountingCar("DUP-1");
        assertNull(lot.parkVehicle(dup));
        assertEquals(0, dup.typeReads.get());
        assertEquals(1, lot.getActiveVehicleCount());
    }

    @Test
    void samePlateAttemptWhileOneIsInFlightIsRejected() {
        ParkingLot lot = lotWithFloor();
        List<Ticket> nested = new ArrayList<>();
        AtomicInteger depth = new AtomicInteger();
        Car inFlight = new Car("FLY-1") {
            @Override public VehicleType getType() {
                if (depth.getAndIncrement() == 0) {
                    nested.add(lot.parkVehicle(new Car("FLY-1")));
                }
                return super.getType();
            }
        };
        assertNotNull(lot.parkVehicle(inFlight));
        assertEquals(1, nested.size());
        assertNull(nested.get(0));
        assertEquals(1, lot.getActiveVehicleCount());
    }

    @Test
    void plateCanParkAgainAfterUnpark() {
        // Regression guard (passes on old code too).
        ParkingLot lot = lotWithFloor();
        Ticket t = lot.parkVehicle(new Car("R-1"));
        lot.unparkVehicle(t);
        assertNotNull(lot.parkVehicle(new Car("R-1")));
    }

    @Test
    void rejectedForAFullLotCanParkLater() {
        // Regression guard (passes on old code too): the plate claim is released on every exit path.
        ParkingLot lot = ParkingLot.getInstance();
        lot.addFloor(0, 0, 1);
        Ticket first = lot.parkVehicle(new Car("A-1"));
        assertNull(lot.parkVehicle(new Car("B-1")));
        lot.unparkVehicle(first);
        assertNotNull(lot.parkVehicle(new Car("B-1")));
    }
}
