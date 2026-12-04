package tests;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import v3optimized.TwoPhaseCommitCoordinator;
import v3optimized.TwoPhaseCommitCoordinator.Participant;
import v3optimized.TwoPhaseCommitCoordinator.SagaOrchestrator;
import v3optimized.TwoPhaseCommitCoordinator.SagaStep;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Tests for the v3 coordinator: commit retries (inherited from v2) and WAL recovery. */
public class TwoPhaseCommitV3Test {

    /** Answers come from a script of "T", "F" or "X" (throw); the last item repeats. */
    static class Scripted implements Participant {
        final String name;
        final List<String> log;
        final String[] prepare;
        final String[] commit;
        final String[] abort;
        int prepareCalls;
        int commitCalls;
        int abortCalls;

        Scripted(String name, List<String> log, String prepare, String commit, String abort) {
            this.name = name;
            this.log = log;
            this.prepare = prepare.split(",");
            this.commit = commit.split(",");
            this.abort = abort.split(",");
        }

        static Scripted ok(String name, List<String> log) {
            return new Scripted(name, log, "T", "T", "T");
        }

        static boolean answer(String[] script, int call) {
            String item = script[Math.min(call, script.length) - 1];
            if (item.equals("X")) {
                throw new RuntimeException("boom");
            }
            return item.equals("T");
        }

        public boolean prepare() { log.add(name + ".prepare"); return answer(prepare, ++prepareCalls); }
        public boolean commit() { log.add(name + ".commit"); return answer(commit, ++commitCalls); }
        public boolean abort() { log.add(name + ".abort"); return answer(abort, ++abortCalls); }
    }

    static class Step implements SagaStep {
        final String name;
        final List<String> log;
        final String execute;
        final String compensate;

        Step(String name, List<String> log, String execute, String compensate) {
            this.name = name;
            this.log = log;
            this.execute = execute;
            this.compensate = compensate;
        }

        public boolean execute() {
            log.add(name + ".execute");
            if (execute.equals("X")) throw new RuntimeException("boom");
            return execute.equals("T");
        }

        public boolean compensate() {
            log.add(name + ".compensate");
            if (compensate.equals("X")) throw new RuntimeException("boom");
            return compensate.equals("T");
        }
    }

    static List<Participant> list(Participant... ps) {
        return new ArrayList<Participant>(Arrays.asList(ps));
    }

    static List<String> wal(String... items) {
        return Arrays.asList(items);
    }

    @Test
    public void allYesCommitsEveryParticipantInOrder() {
        List<String> log = new ArrayList<String>();
        TwoPhaseCommitCoordinator c = new TwoPhaseCommitCoordinator(
            list(Scripted.ok("a", log), Scripted.ok("b", log)), 1000);
        assertTrue(c.getWal().isEmpty());
        assertTrue(c.executeTransaction());
        assertEquals(wal("a.prepare", "b.prepare", "a.commit", "b.commit"), log);
        assertEquals(wal("TX_START", "PREPARE_OK", "PREPARE_OK", "COMMIT_START",
            "COMMIT_OK", "COMMIT_OK", "TX_COMMITTED"), c.getWal());
    }

    @Test
    public void aNoVoteAbortsOnlyThePreparedParticipants() {
        List<String> log = new ArrayList<String>();
        TwoPhaseCommitCoordinator c = new TwoPhaseCommitCoordinator(list(Scripted.ok("a", log),
            new Scripted("b", log, "F", "T", "T"), Scripted.ok("c", log)), 1000);
        assertFalse(c.executeTransaction());
        assertEquals(wal("a.prepare", "b.prepare", "a.abort"), log);
        assertEquals(wal("TX_START", "PREPARE_OK", "PREPARE_NO", "ABORT_START", "ABORT_OK",
            "TX_ABORTED"), c.getWal());
    }

    @Test
    public void aPrepareExceptionAbortsThePreparedParticipants() {
        List<String> log = new ArrayList<String>();
        TwoPhaseCommitCoordinator c = new TwoPhaseCommitCoordinator(list(Scripted.ok("a", log),
            new Scripted("b", log, "X", "T", "T")), 1000);
        assertFalse(c.executeTransaction());
        assertEquals(wal("TX_START", "PREPARE_OK", "PREPARE_ERR", "ABORT_START", "ABORT_OK",
            "TX_ABORTED"), c.getWal());
    }

    @Test
    public void abortFailuresAreLoggedAndDoNotStopTheOtherAborts() {
        List<String> log = new ArrayList<String>();
        TwoPhaseCommitCoordinator c = new TwoPhaseCommitCoordinator(list(
            new Scripted("a", log, "T", "T", "F"), new Scripted("b", log, "T", "T", "X"),
            Scripted.ok("c", log), new Scripted("d", log, "F", "T", "T")), 1000);
        assertFalse(c.executeTransaction());
        assertEquals(wal("TX_START", "PREPARE_OK", "PREPARE_OK", "PREPARE_OK", "PREPARE_NO",
            "ABORT_START", "ABORT_ERR", "ABORT_ERR", "ABORT_OK", "TX_ABORTED"), c.getWal());
    }

    @Test
    public void aPrepareExceptionStopsThePrepareLoop() {
        List<String> log = new ArrayList<String>();
        TwoPhaseCommitCoordinator c = new TwoPhaseCommitCoordinator(list(
            new Scripted("a", log, "X", "T", "T"), Scripted.ok("b", log)), 1000);
        assertFalse(c.executeTransaction());
        assertEquals(wal("a.prepare"), log);
    }

    @Test
    public void aFailedCommitIsRetriedAndThenSucceeds() {
        List<String> log = new ArrayList<String>();
        Scripted flaky = new Scripted("a", log, "T", "F,F,T", "T");
        TwoPhaseCommitCoordinator c = new TwoPhaseCommitCoordinator(list(flaky, Scripted.ok("b", log)), 1000);
        assertTrue(c.executeTransaction());
        assertEquals(3, flaky.commitCalls);
        assertEquals(wal("TX_START", "PREPARE_OK", "PREPARE_OK", "COMMIT_START", "COMMIT_RETRY",
            "COMMIT_RETRY", "COMMIT_OK", "COMMIT_OK", "TX_COMMITTED"), c.getWal());
    }

    @Test
    public void aCommitExceptionIsRetried() {
        List<String> log = new ArrayList<String>();
        Scripted flaky = new Scripted("a", log, "T", "X,T", "T");
        TwoPhaseCommitCoordinator c = new TwoPhaseCommitCoordinator(list(flaky), 1000);
        assertTrue(c.executeTransaction());
        assertEquals(2, flaky.commitCalls);
        assertEquals(wal("TX_START", "PREPARE_OK", "COMMIT_START", "COMMIT_RETRY", "COMMIT_OK",
            "TX_COMMITTED"), c.getWal());
    }

    @Test
    public void exhaustedRetriesLeaveTheTransactionInconsistent() {
        List<String> log = new ArrayList<String>();
        Scripted broken = new Scripted("a", log, "T", "F", "T");
        TwoPhaseCommitCoordinator c = new TwoPhaseCommitCoordinator(list(broken, Scripted.ok("b", log)), 1000);
        assertFalse(c.executeTransaction());
        assertEquals(3, broken.commitCalls);
        assertEquals(wal("TX_START", "PREPARE_OK", "PREPARE_OK", "COMMIT_START", "COMMIT_RETRY",
            "COMMIT_RETRY", "COMMIT_ERR", "COMMIT_OK", "TX_INCONSISTENT"), c.getWal());
        assertEquals("b.commit", log.get(log.size() - 1));
        assertEquals(0, broken.abortCalls);
    }

    @Test
    public void zeroRetriesGivesOneAttemptAndNoRetryEntry() {
        Scripted broken = new Scripted("a", new ArrayList<String>(), "T", "F", "T");
        TwoPhaseCommitCoordinator c = new TwoPhaseCommitCoordinator(list(broken), 1000, 0);
        assertFalse(c.executeTransaction());
        assertEquals(1, broken.commitCalls);
        assertEquals(wal("TX_START", "PREPARE_OK", "COMMIT_START", "COMMIT_ERR", "TX_INCONSISTENT"), c.getWal());
    }

    @Test
    public void customRetryCountIsHonoured() {
        Scripted broken = new Scripted("a", new ArrayList<String>(), "T", "F", "T");
        TwoPhaseCommitCoordinator c = new TwoPhaseCommitCoordinator(list(broken), 1000, 1);
        assertFalse(c.executeTransaction());
        assertEquals(2, broken.commitCalls);
        assertEquals(1, java.util.Collections.frequency(c.getWal(), "COMMIT_RETRY"));
    }

    @Test
    public void defaultConstructorUsesTwoRetries() {
        Scripted broken = new Scripted("a", new ArrayList<String>(), "T", "F", "T");
        new TwoPhaseCommitCoordinator(list(broken), 1000).executeTransaction();
        assertEquals(3, broken.commitCalls);
    }

    @Test
    public void negativeRetriesAreRejected() {
        try {
            new TwoPhaseCommitCoordinator(list(), 1000, -1);
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("max_commit_retries must be >= 0", e.getMessage());
        }
        assertTrue(new TwoPhaseCommitCoordinator(list(), 1000, 0).executeTransaction());
    }

    @Test
    public void anEmptyParticipantListCommits() {
        TwoPhaseCommitCoordinator c = new TwoPhaseCommitCoordinator(list(), 1000);
        assertTrue(c.executeTransaction());
        assertEquals(wal("TX_START", "COMMIT_START", "TX_COMMITTED"), c.getWal());
    }

    @Test
    public void walViewIsReadOnly() {
        TwoPhaseCommitCoordinator c = new TwoPhaseCommitCoordinator(list(), 1000);
        try {
            c.getWal().add("x");
            fail("expected UnsupportedOperationException");
        } catch (UnsupportedOperationException e) {
            assertTrue(c.getWal().isEmpty());
        }
    }

    @Test
    public void sagaStartsInInitAndCompletesWhenAllStepsPass() {
        List<String> log = new ArrayList<String>();
        SagaOrchestrator saga = new SagaOrchestrator(Arrays.<SagaStep>asList(
            new Step("a", log, "T", "T"), new Step("b", log, "T", "T")));
        assertEquals("INIT", saga.getState());
        assertTrue(saga.execute());
        assertEquals("COMPLETED", saga.getState());
        assertEquals(wal("a.execute", "b.execute"), log);
    }

    @Test
    public void aFailedStepCompensatesEarlierStepsInReverse() {
        List<String> log = new ArrayList<String>();
        SagaOrchestrator saga = new SagaOrchestrator(Arrays.<SagaStep>asList(
            new Step("a", log, "T", "T"), new Step("b", log, "T", "X"),
            new Step("c", log, "F", "T"), new Step("d", log, "T", "T")));
        assertFalse(saga.execute());
        assertEquals("COMPENSATED", saga.getState());
        assertEquals(wal("a.execute", "b.execute", "c.execute", "b.compensate", "a.compensate"), log);
    }

    @Test
    public void aStepExceptionAlsoCompensates() {
        List<String> log = new ArrayList<String>();
        SagaOrchestrator saga = new SagaOrchestrator(Arrays.<SagaStep>asList(
            new Step("a", log, "T", "T"), new Step("b", log, "X", "T")));
        assertFalse(saga.execute());
        assertEquals(wal("a.execute", "b.execute", "a.compensate"), log);
    }

    @Test
    public void stateIsRunningWhileExecutingAndCompensatingWhileRollingBack() {
        final List<String> seen = new ArrayList<String>();
        final SagaOrchestrator[] holder = new SagaOrchestrator[1];
        SagaStep probe = new SagaStep() {
            public boolean execute() { seen.add("execute:" + holder[0].getState()); return true; }
            public boolean compensate() { seen.add("compensate:" + holder[0].getState()); return true; }
        };
        SagaStep fail = new SagaStep() {
            public boolean execute() { seen.add("fail:" + holder[0].getState()); return false; }
            public boolean compensate() { return true; }
        };
        holder[0] = new SagaOrchestrator(Arrays.asList(probe, fail));
        assertFalse(holder[0].execute());
        assertEquals(wal("execute:RUNNING", "fail:RUNNING", "compensate:COMPENSATING"), seen);
        assertEquals("COMPENSATED", holder[0].getState());
    }

    @Test
    public void stateIsCompensatingWhileRollingBackAfterAStepException() {
        final List<String> seen = new ArrayList<String>();
        final SagaOrchestrator[] holder = new SagaOrchestrator[1];
        SagaStep probe = new SagaStep() {
            public boolean execute() { return true; }
            public boolean compensate() { seen.add(holder[0].getState()); return true; }
        };
        SagaStep boom = new SagaStep() {
            public boolean execute() { throw new RuntimeException("boom"); }
            public boolean compensate() { return true; }
        };
        holder[0] = new SagaOrchestrator(Arrays.asList(probe, boom));
        assertFalse(holder[0].execute());
        assertEquals(wal("COMPENSATING"), seen);
        assertEquals("COMPENSATED", holder[0].getState());
    }
    static TwoPhaseCommitCoordinator recoverer(List<String> log, String commit, String abort) {
        return new TwoPhaseCommitCoordinator(list(new Scripted("a", log, "T", commit, abort),
            Scripted.ok("b", log)), 1000);
    }

    @Test
    public void aLoggedCommitDecisionIsRolledForwardToEveryParticipant() {
        List<String> log = new ArrayList<String>();
        TwoPhaseCommitCoordinator c = recoverer(log, "T", "T");
        assertEquals("COMMITTED", c.recover(wal("TX_START", "PREPARE_OK", "PREPARE_OK", "COMMIT_START", "COMMIT_OK")));
        assertEquals(wal("a.commit", "b.commit"), log);
        assertEquals(wal("TX_START", "PREPARE_OK", "PREPARE_OK", "COMMIT_START", "COMMIT_OK",
            "COMMIT_OK", "COMMIT_OK", "TX_COMMITTED"), c.getWal());
    }

    @Test
    public void rollForwardRetriesAFailedCommit() {
        List<String> log = new ArrayList<String>();
        TwoPhaseCommitCoordinator c = recoverer(log, "F,T", "T");
        assertEquals("COMMITTED", c.recover(wal("TX_START", "COMMIT_START")));
        assertEquals(wal("a.commit", "a.commit", "b.commit"), log);
        assertEquals(wal("TX_START", "COMMIT_START", "COMMIT_RETRY", "COMMIT_OK", "COMMIT_OK",
            "TX_COMMITTED"), c.getWal());
    }

    @Test
    public void rollForwardThatCannotFinishIsInconsistent() {
        List<String> log = new ArrayList<String>();
        TwoPhaseCommitCoordinator c = recoverer(log, "F", "T");
        assertEquals("INCONSISTENT", c.recover(wal("TX_START", "COMMIT_START")));
        assertEquals("TX_INCONSISTENT", c.getWal().get(c.getWal().size() - 1));
        assertEquals("b.commit", log.get(log.size() - 1));
    }

    @Test
    public void aStartedTransactionWithoutADecisionIsAborted() {
        List<String> log = new ArrayList<String>();
        TwoPhaseCommitCoordinator c = recoverer(log, "T", "T");
        assertEquals("ABORTED", c.recover(wal("TX_START", "PREPARE_OK")));
        assertEquals(wal("a.abort", "b.abort"), log);
        assertEquals(wal("TX_START", "PREPARE_OK", "ABORT_START", "ABORT_OK", "ABORT_OK", "TX_ABORTED"), c.getWal());
    }

    @Test
    public void presumedAbortLogsFailedAndThrowingAborts() {
        List<String> log = new ArrayList<String>();
        TwoPhaseCommitCoordinator c = new TwoPhaseCommitCoordinator(list(
            new Scripted("a", log, "T", "T", "F"), new Scripted("b", log, "T", "T", "X"),
            Scripted.ok("c", log)), 1000);
        assertEquals("ABORTED", c.recover(wal("TX_START")));
        assertEquals(wal("TX_START", "ABORT_START", "ABORT_ERR", "ABORT_ERR", "ABORT_OK", "TX_ABORTED"), c.getWal());
        assertEquals(wal("a.abort", "b.abort", "c.abort"), log);
    }

    @Test
    public void finishedTransactionsAreNotReplayed() {
        String[][] cases = {{"TX_COMMITTED", "COMMITTED"}, {"TX_ABORTED", "ABORTED"}};
        for (String[] kase : cases) {
            List<String> log = new ArrayList<String>();
            TwoPhaseCommitCoordinator c = recoverer(log, "T", "T");
            assertEquals(kase[1], c.recover(wal("TX_START", "COMMIT_START", kase[0])));
            assertTrue(log.isEmpty());
            assertEquals(wal("TX_START", "COMMIT_START", kase[0]), c.getWal());
        }
    }

    @Test
    public void anEmptyLogDoesNothing() {
        List<String> log = new ArrayList<String>();
        TwoPhaseCommitCoordinator c = recoverer(log, "T", "T");
        assertEquals("NONE", c.recover(new ArrayList<String>()));
        assertTrue(log.isEmpty());
        assertTrue(c.getWal().isEmpty());
    }

    @Test
    public void recoveryCopiesTheLogItIsGiven() {
        List<String> source = new ArrayList<String>(wal("TX_START", "COMMIT_START"));
        TwoPhaseCommitCoordinator c = recoverer(new ArrayList<String>(), "T", "T");
        c.recover(source);
        assertEquals(wal("TX_START", "COMMIT_START"), source);
        assertNotSame(source, c.getWal());
    }

    @Test
    public void aCommitStartAloneIsEnoughToRollForward() {
        List<String> log = new ArrayList<String>();
        assertEquals("COMMITTED", recoverer(log, "T", "T").recover(wal("COMMIT_START")));
        assertEquals(wal("a.commit", "b.commit"), log);
    }

    @Test
    public void recoveryHandlesAnyExceptionType() {
        List<String> log = new ArrayList<String>();
        TwoPhaseCommitCoordinator c = new TwoPhaseCommitCoordinator(list(
            new Scripted("a", log, "T", "T", "X"), new Scripted("b", log, "T", "T", "F")), 1000);
        assertEquals("ABORTED", c.recover(wal("TX_START")));
        assertEquals(wal("TX_START", "ABORT_START", "ABORT_ERR", "ABORT_ERR", "TX_ABORTED"), c.getWal());
        Scripted flaky = new Scripted("c", new ArrayList<String>(), "T", "X,T", "T");
        c = new TwoPhaseCommitCoordinator(list(flaky), 1000);
        assertEquals("COMMITTED", c.recover(wal("COMMIT_START")));
        assertEquals(2, flaky.commitCalls);
        assertEquals(wal("COMMIT_START", "COMMIT_RETRY", "COMMIT_OK", "TX_COMMITTED"), c.getWal());
    }

    @Test
    public void recoveryUsesTheConfiguredRetryCount() {
        Scripted broken = new Scripted("a", new ArrayList<String>(), "T", "F", "T");
        TwoPhaseCommitCoordinator c = new TwoPhaseCommitCoordinator(list(broken), 1000, 0);
        assertEquals("INCONSISTENT", c.recover(wal("COMMIT_START")));
        assertEquals(1, broken.commitCalls);
        assertEquals(wal("COMMIT_START", "COMMIT_ERR", "TX_INCONSISTENT"), c.getWal());
    }

    @Test
    public void anAbortedLogIsNotAbortedAgain() {
        List<String> log = new ArrayList<String>();
        TwoPhaseCommitCoordinator c = new TwoPhaseCommitCoordinator(list(Scripted.ok("a", log)), 1000);
        assertEquals("ABORTED", c.recover(wal("TX_START", "ABORT_START", "TX_ABORTED")));
        assertTrue(log.isEmpty());
    }

    @Test
    public void committedWinsOverAbortedInEitherOrder() {
        String[][] tails = {{"TX_COMMITTED", "TX_ABORTED"}, {"TX_ABORTED", "TX_COMMITTED"}};
        for (String[] tail : tails) {
            List<String> log = new ArrayList<String>();
            TwoPhaseCommitCoordinator c = recoverer(log, "T", "T");
            assertEquals("COMMITTED", c.recover(wal("TX_START", tail[0], tail[1])));
            assertTrue(log.isEmpty());
        }
    }

    @Test
    public void anInconsistentTailAfterCommitStartIsRetriedAndCanCommit() {
        List<String> log = new ArrayList<String>();
        TwoPhaseCommitCoordinator c = recoverer(log, "T", "T");
        List<String> done = wal("TX_START", "COMMIT_START", "COMMIT_OK", "COMMIT_ERR", "TX_INCONSISTENT");
        assertEquals("COMMITTED", c.recover(done));
        assertEquals(wal("a.commit", "b.commit"), log);
        assertEquals(wal("TX_START", "COMMIT_START", "COMMIT_OK", "COMMIT_ERR", "TX_INCONSISTENT",
            "COMMIT_OK", "COMMIT_OK", "TX_COMMITTED"), c.getWal());
    }

    @Test
    public void presumedAbortAbortsEveryParticipantNotOnlyPreparedOnes() {
        List<String> log = new ArrayList<String>();
        TwoPhaseCommitCoordinator c = new TwoPhaseCommitCoordinator(list(
            Scripted.ok("a", log), Scripted.ok("b", log), Scripted.ok("c", log)), 1000);
        assertEquals("ABORTED", c.recover(wal("TX_START", "PREPARE_OK", "PREPARE_NO")));
        assertEquals(wal("a.abort", "b.abort", "c.abort"), log);
    }
}
