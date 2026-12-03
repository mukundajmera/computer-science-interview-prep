package models;

import enums.Direction;
import enums.ElevatorState;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

// Tests for the elevator-system v3-optimized track (Elevator and Request models).
class ElevatorModelV3Test {

    private static void moveTimes(Elevator e, int n) {
        for (int i = 0; i < n; i++) {
            e.move();
        }
    }

    @Test
    void addingTheCurrentFloorIsIgnored() {
        // Pinned as current behavior: the Java elevator ignores a request for the current floor (v1 too); the Python elevator queues it.
        Elevator e = new Elevator(1, 1, 10);
        e.addDestination(1);
        assertFalse(e.hasDestinations());
        assertTrue(e.isIdle());
    }

    @Test
    void floorsOutsideTheBuildingAreIgnored() {
        Elevator e = new Elevator(1, 1, 10);
        e.addDestination(0);
        e.addDestination(11);
        e.addDestination(-3);
        assertFalse(e.hasDestinations());
        assertEquals(Direction.NONE, e.getDirection());
    }

    @Test
    void arrivalNeedsOneMoreMoveToStopAndGoIdle() {
        Elevator e = new Elevator(1, 1, 10);
        e.addDestination(3);
        assertEquals(ElevatorState.MOVING_UP, e.getState());
        moveTimes(e, 2);
        assertEquals(3, e.getCurrentFloor());
        assertTrue(e.hasDestinations());
        e.move();
        assertFalse(e.hasDestinations());
        assertEquals(ElevatorState.IDLE, e.getState());
        assertEquals(Direction.NONE, e.getDirection());
    }

    @Test
    void destinationsAreKeptSortedAndDeduplicated() {
        Elevator e = new Elevator(1, 1, 10);
        e.addDestination(7);
        e.addDestination(3);
        e.addDestination(7);
        Set<Integer> d = e.getDestinations();
        assertEquals(2, d.size());
        assertEquals(Integer.valueOf(3), d.iterator().next());
    }

    @Test
    void getDestinationsReturnsACopy() {
        Elevator e = new Elevator(1, 1, 10);
        e.addDestination(4);
        e.getDestinations().clear();
        assertTrue(e.hasDestinations());
    }

    @Test
    void elevatorVisitsFloorsOnTheWayUpThenReversesForLowerOnes() {
        Elevator e = new Elevator(1, 1, 10);
        e.addDestination(4);
        e.addDestination(6);
        moveTimes(e, 3);
        assertEquals(4, e.getCurrentFloor());
        e.move();
        assertEquals(Set.of(6), e.getDestinations());
        moveTimes(e, 2);
        assertEquals(6, e.getCurrentFloor());
        moveTimes(e, 1);
        assertFalse(e.hasDestinations());
    }

    @Test
    void lowerRequestAddedWhileMovingUpIsServedAfterTheHigherOne() {
        Elevator e = new Elevator(1, 1, 10);
        e.addDestination(5);
        moveTimes(e, 4);
        assertEquals(5, e.getCurrentFloor());
        e.addDestination(2);
        e.move();
        assertEquals(5, e.getCurrentFloor());
        for (int i = 0; i < 20 && e.hasDestinations(); i++) {
            e.move();
        }
        assertFalse(e.hasDestinations());
        assertEquals(2, e.getCurrentFloor());
    }

    @Test
    void moveOnEmptyElevatorKeepsItIdle() {
        Elevator e = new Elevator(1, 1, 10);
        moveTimes(e, 3);
        assertEquals(1, e.getCurrentFloor());
        assertEquals(ElevatorState.IDLE, e.getState());
    }

    @Test
    void distanceIsAbsolute() {
        Elevator e = new Elevator(1, 1, 10);
        e.addDestination(6);
        moveTimes(e, 3);
        assertEquals(4, e.getCurrentFloor());
        assertEquals(1, e.distanceTo(5));
        assertEquals(3, e.distanceTo(1));
    }

    @Test
    void requestFromTwoFloorsInfersDirectionAndExternalRequestHasNone() {
        Request up = new Request(2, 8);
        Request down = new Request(8, 2);
        Request external = new Request(5, Direction.DOWN);
        assertEquals(Direction.UP, up.getDirection());
        assertEquals(Direction.DOWN, down.getDirection());
        assertFalse(up.isExternalRequest());
        assertTrue(external.isExternalRequest());
        assertEquals(-1, external.getDestinationFloor());
    }

    @Test
    void concurrentAddsFromManyThreadsAreAllKept() throws Exception {
        Elevator e = new Elevator(1, 1, 50);
        Thread[] ts = new Thread[8];
        for (int t = 0; t < 8; t++) {
            final int base = t * 5 + 2;
            ts[t] = new Thread(() -> {
                for (int f = base; f < base + 5; f++) {
                    e.addDestination(f);
                }
            });
            ts[t].start();
        }
        for (Thread t : ts) {
            t.join();
        }
        assertEquals(40, e.getDestinations().size());
    }
}
