import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.TreeSet;

/**
 * Tests for the v2-scaled SeatHoldCoordinator (SeatHoldCoordinator.java) with
 * in-test fakes for LockStore and HoldLedger. Compile against the v2-scaled
 * folder. The existing multi-version TicketingPlatformTest.java is left as is.
 */
class SeatHoldCoordinatorV2Test {

    static class FakeLockStore implements SeatHoldCoordinator.LockStore {
        final Map<String, String> owners = new HashMap<>();
        final List<String> unlocks = new ArrayList<>();
        final Map<String, Instant> expiries = new HashMap<>();

        @Override
        public boolean tryLockSeat(String eventId, String seatId, String holdId, Instant expiresAt) {
            String key = eventId + "/" + seatId;
            if (owners.containsKey(key)) {
                return false;
            }
            owners.put(key, holdId);
            expiries.put(key, expiresAt);
            return true;
        }

        @Override
        public void unlockSeat(String eventId, String seatId, String holdId) {
            String key = eventId + "/" + seatId;
            unlocks.add(key);
            if (holdId.equals(owners.get(key))) {
                owners.remove(key);
            }
        }

        @Override
        public Optional<String> currentOwner(String eventId, String seatId) {
            return Optional.ofNullable(owners.get(eventId + "/" + seatId));
        }
    }

    static class FakeLedger implements SeatHoldCoordinator.HoldLedger {
        final Map<String, SeatHoldCoordinator.HoldToken> tokens = new HashMap<>();
        final List<String> expired = new ArrayList<>();
        boolean failOnSave = false;
        SeatHoldCoordinator.HoldToken replacement = null;

        @Override
        public SeatHoldCoordinator.HoldToken save(SeatHoldCoordinator.HoldToken token) {
            if (failOnSave) {
                throw new IllegalStateException("ledger down");
            }
            tokens.put(token.getHoldId(), token);
            return replacement != null ? replacement : token;
        }

        @Override
        public Optional<SeatHoldCoordinator.HoldToken> find(String holdId) {
            return Optional.ofNullable(tokens.get(holdId));
        }

        @Override
        public void markExpired(String holdId) {
            expired.add(holdId);
        }
    }

    @Test
    void testReserveLocksEverySeatAndSavesTokenWithTtl() {
        FakeLockStore locks = new FakeLockStore();
        FakeLedger ledger = new FakeLedger();
        SeatHoldCoordinator coordinator = new SeatHoldCoordinator(locks, ledger);

        Instant before = Instant.now();
        SeatHoldCoordinator.HoldToken token =
            coordinator.reserveSeats("u1", "evt1", Arrays.asList("A1", "A2"), 300);
        Instant after = Instant.now();

        assertEquals("u1", token.getUserId());
        assertEquals("evt1", token.getEventId());
        assertEquals(Arrays.asList("A1", "A2"), token.getSeatIds());
        assertFalse(token.getHoldId().isEmpty());
        assertEquals(token.getHoldId(), locks.currentOwner("evt1", "A1").get());
        assertEquals(token.getHoldId(), locks.currentOwner("evt1", "A2").get());
        assertSame(token, ledger.tokens.get(token.getHoldId()));
        assertEquals(token.getExpiresAt(), locks.expiries.get("evt1/A1"));
        assertEquals(token.getExpiresAt(), locks.expiries.get("evt1/A2"));
        assertFalse(token.getExpiresAt().isBefore(before.plusSeconds(300)));
        assertFalse(token.getExpiresAt().isAfter(after.plusSeconds(300)));
    }

    @Test
    void testReserveReturnsWhateverTheLedgerSaveReturns() {
        FakeLedger ledger = new FakeLedger();
        ledger.replacement = new SeatHoldCoordinator.HoldToken("ledger-id", "evt1", "u1", Arrays.asList("A1"), Instant.now());
        SeatHoldCoordinator coordinator = new SeatHoldCoordinator(new FakeLockStore(), ledger);

        SeatHoldCoordinator.HoldToken returned = coordinator.reserveSeats("u1", "evt1", Arrays.asList("A1"), 60);

        assertSame(ledger.replacement, returned);
    }

    @Test
    void testEachReservationGetsItsOwnHoldId() {
        SeatHoldCoordinator coordinator = new SeatHoldCoordinator(new FakeLockStore(), new FakeLedger());

        SeatHoldCoordinator.HoldToken first = coordinator.reserveSeats("u1", "evt1", Arrays.asList("A1"), 60);
        SeatHoldCoordinator.HoldToken second = coordinator.reserveSeats("u2", "evt1", Arrays.asList("A2"), 60);

        assertNotEquals(first.getHoldId(), second.getHoldId());
    }

    @Test
    void testContestedSeatThrowsAndRollsBackSeatsAlreadyLocked() {
        FakeLockStore locks = new FakeLockStore();
        FakeLedger ledger = new FakeLedger();
        locks.owners.put("evt1/B2", "someone-else");
        SeatHoldCoordinator coordinator = new SeatHoldCoordinator(locks, ledger);

        RuntimeException error = assertThrows(RuntimeException.class,
            () -> coordinator.reserveSeats("u1", "evt1", Arrays.asList("B1", "B2", "B3"), 60));

        assertEquals("Seat B2 is already held or booked", error.getMessage());
        // B1 was locked first and must be released; B3 was never tried.
        assertEquals(Arrays.asList("evt1/B1"), locks.unlocks);
        assertFalse(locks.currentOwner("evt1", "B1").isPresent());
        assertFalse(locks.currentOwner("evt1", "B3").isPresent());
        // The seat held by someone else is untouched.
        assertEquals("someone-else", locks.currentOwner("evt1", "B2").get());
        assertTrue(ledger.tokens.isEmpty());
    }

    @Test
    void testDuplicateSeatInRequestFailsOnSecondLockAndRollsBack() {
        FakeLockStore locks = new FakeLockStore();
        SeatHoldCoordinator coordinator = new SeatHoldCoordinator(locks, new FakeLedger());

        RuntimeException error = assertThrows(RuntimeException.class,
            () -> coordinator.reserveSeats("u1", "evt1", Arrays.asList("A1", "A1"), 60));

        assertEquals("Seat A1 is already held or booked", error.getMessage());
        assertTrue(locks.owners.isEmpty());
    }

    @Test
    void testLedgerFailureReleasesAllLocksAndRethrows() {
        FakeLockStore locks = new FakeLockStore();
        FakeLedger ledger = new FakeLedger();
        ledger.failOnSave = true;
        SeatHoldCoordinator coordinator = new SeatHoldCoordinator(locks, ledger);

        IllegalStateException error = assertThrows(IllegalStateException.class,
            () -> coordinator.reserveSeats("u1", "evt1", Arrays.asList("A1", "A2"), 60));

        assertEquals("ledger down", error.getMessage());
        assertTrue(locks.owners.isEmpty());
        assertEquals(Arrays.asList("evt1/A1", "evt1/A2"), locks.unlocks);
    }

    @Test
    void testReleaseUnlocksSeatsMarksExpiredAndFreesSeatsForOthers() {
        FakeLockStore locks = new FakeLockStore();
        FakeLedger ledger = new FakeLedger();
        SeatHoldCoordinator coordinator = new SeatHoldCoordinator(locks, ledger);
        SeatHoldCoordinator.HoldToken token =
            coordinator.reserveSeats("u1", "evt1", Arrays.asList("A1", "A2"), 60);

        assertTrue(coordinator.releaseSeats(token.getHoldId(), "user cancelled"));

        assertTrue(locks.owners.isEmpty());
        assertEquals(Arrays.asList(token.getHoldId()), ledger.expired);
        // The seats can now be held by someone else.
        SeatHoldCoordinator.HoldToken next = coordinator.reserveSeats("u2", "evt1", Arrays.asList("A1"), 60);
        assertEquals(next.getHoldId(), locks.currentOwner("evt1", "A1").get());
    }

    @Test
    void testReleaseOfUnknownHoldReturnsFalseAndTouchesNothing() {
        FakeLockStore locks = new FakeLockStore();
        FakeLedger ledger = new FakeLedger();
        SeatHoldCoordinator coordinator = new SeatHoldCoordinator(locks, ledger);

        assertFalse(coordinator.releaseSeats("no-such-hold", "x"));

        assertTrue(locks.unlocks.isEmpty());
        assertTrue(ledger.expired.isEmpty());
    }

    @Test
    void testExpireStaleHoldsIsCurrentlyAStubReturningZero() {
        SeatHoldCoordinator coordinator = new SeatHoldCoordinator(new FakeLockStore(), new FakeLedger());

        // Pinned as current behavior: expiry is left to the lock store TTL.
        assertEquals(0, coordinator.expireStaleHolds(Instant.now()));
    }

    /**
     * Cheap shape pins for the nested interfaces: each stays an interface with
     * exactly these operations, no default methods, no type parameters and no
     * constants.
     */
    @Test
    void testNestedInterfacesKeepTheirOperationsAndStayPlain() {
        Object[][] expected = {
            {SeatHoldCoordinator.LockStore.class, "currentOwner,tryLockSeat,unlockSeat"},
            {SeatHoldCoordinator.HoldLedger.class, "find,markExpired,save"}
        };
        for (Object[] row : expected) {
            Class<?> type = (Class<?>) row[0];
            TreeSet<String> names = new TreeSet<>();
            for (Method m : type.getDeclaredMethods()) {
                names.add(m.getName());
                assertFalse(m.isDefault());
                assertFalse(Modifier.isStatic(m.getModifiers()));
            }
            assertTrue(type.isInterface(), type.getSimpleName());
            assertEquals(0, type.getTypeParameters().length, type.getSimpleName());
            assertEquals(0, type.getDeclaredFields().length, type.getSimpleName());
            assertEquals(new TreeSet<>(java.util.Arrays.asList(((String) row[1]).split(","))), names, type.getSimpleName());
        }
    }
}
