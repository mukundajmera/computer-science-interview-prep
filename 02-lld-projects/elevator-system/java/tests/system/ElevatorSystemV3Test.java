package system;

import enums.Direction;
import models.Elevator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// Tests for the elevator-system v3-optimized track (dispatcher and pending queue).
class ElevatorSystemV3Test {

    @BeforeEach
    void setUp() {
        ElevatorSystem.resetInstance();
    }

    @AfterEach
    void tearDown() {
        ElevatorSystem.resetInstance();
    }

    @Test
    void getInstanceReturnsOneSharedSystemUntilReset() {
        ElevatorSystem a = ElevatorSystem.getInstance(10, 2);
        ElevatorSystem b = ElevatorSystem.getInstance(99, 9);
        assertSame(a, b);
        assertEquals(10, b.getNumFloors());
        ElevatorSystem.resetInstance();
        assertNotSame(a, ElevatorSystem.getInstance(10, 2));
    }

    @Test
    void invalidFloorRequestsAreIgnored() {
        ElevatorSystem s = ElevatorSystem.getInstance(10, 1);
        s.requestElevator(0, Direction.UP);
        s.requestElevator(11, Direction.DOWN);
        s.selectDestination(1, 12);
        assertFalse(s.getElevators().get(0).hasDestinations());
    }

    @Test
    void nearestIdleElevatorGetsTheRequest() {
        ElevatorSystem s = ElevatorSystem.getInstance(10, 2);
        s.selectDestination(2, 5);
        for (int i = 0; i < 5; i++) {
            s.step();
        }
        // elevator 2 is now at floor 5 and idle, elevator 1 is at floor 1
        s.requestElevator(6, Direction.UP);
        assertTrue(s.getElevators().get(1).hasDestinations());
        assertFalse(s.getElevators().get(0).hasDestinations());
    }

    @Test
    void unknownElevatorIdIsIgnored() {
        ElevatorSystem s = ElevatorSystem.getInstance(10, 2);
        s.selectDestination(9, 4);
        for (Elevator e : s.getElevators()) {
            assertFalse(e.hasDestinations());
        }
    }

    @Test
    void requestAgainstTheTravelDirectionIsQueuedUntilTheElevatorIsIdle() {
        ElevatorSystem s = ElevatorSystem.getInstance(10, 1);
        Elevator e = s.getElevators().get(0);
        s.selectDestination(1, 5);
        s.requestElevator(3, Direction.DOWN);
        assertFalse(e.getDestinations().contains(3));
        for (int i = 0; i < 4; i++) {
            s.step();
        }
        assertEquals(5, e.getCurrentFloor());
        assertFalse(e.getDestinations().contains(3));
        s.step();
        assertTrue(e.isIdle());
        s.step();
        assertTrue(e.getDestinations().contains(3));
        assertEquals(4, e.getCurrentFloor());
    }

    @Test
    void requestInTheTravelDirectionAheadOfTheElevatorIsAccepted() {
        ElevatorSystem s = ElevatorSystem.getInstance(10, 1);
        Elevator e = s.getElevators().get(0);
        s.selectDestination(1, 8);
        s.step();
        s.requestElevator(5, Direction.UP);
        assertTrue(e.getDestinations().contains(5));
    }

    @Test
    void requestBehindAnElevatorMovingTheSameWayIsQueued() {
        ElevatorSystem s = ElevatorSystem.getInstance(10, 1);
        Elevator e = s.getElevators().get(0);
        s.selectDestination(1, 9);
        for (int i = 0; i < 4; i++) {
            s.step();
        }
        assertEquals(5, e.getCurrentFloor());
        s.requestElevator(2, Direction.UP);
        assertFalse(e.getDestinations().contains(2));
    }
}
