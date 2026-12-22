package v2extended;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class TwoPhaseCommitCoordinatorTest {

    @Test
    public void testSuccessfulTransaction() {
        List<TwoPhaseCommitCoordinator.Participant> participants = new ArrayList<>();
        participants.add(new TwoPhaseCommitCoordinator.Participant() {
            public boolean prepare() { return true; }
            public boolean commit() { return true; }
            public boolean abort() { return true; }
        });

        TwoPhaseCommitCoordinator coordinator = new TwoPhaseCommitCoordinator(participants, 1000);
        boolean result = coordinator.executeTransaction();

        Assertions.assertTrue(result);
        Assertions.assertTrue(coordinator.getWal().contains("TX_COMMITTED"));
    }

    @Test
    public void testNegativeMaxRetriesThrowsException() {
        List<TwoPhaseCommitCoordinator.Participant> participants = new ArrayList<>();
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new TwoPhaseCommitCoordinator(participants, 1000, -1);
        });
    }

    @Test
    public void testAbortOnPrepareFailure() {
        List<TwoPhaseCommitCoordinator.Participant> participants = new ArrayList<>();
        participants.add(new TwoPhaseCommitCoordinator.Participant() {
            public boolean prepare() { return false; }
            public boolean commit() { return true; }
            public boolean abort() { return true; }
        });

        TwoPhaseCommitCoordinator coordinator = new TwoPhaseCommitCoordinator(participants, 1000);
        boolean result = coordinator.executeTransaction();

        Assertions.assertFalse(result);
        Assertions.assertTrue(coordinator.getWal().contains("PREPARE_NO"));
        Assertions.assertTrue(coordinator.getWal().contains("TX_ABORTED"));
    }
}
