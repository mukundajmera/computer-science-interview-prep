package v2extended;

import java.util.ArrayList;
import java.util.List;
import java.util.Collections;

/**
 * Two-phase commit with bounded commit retries, plus the v1 saga orchestrator.
 *
 * <p>v1 gives a participant that fails to commit one chance, then marks the whole transaction
 * inconsistent. Once every participant has voted yes the decision is commit, so a failed commit
 * should be retried. v2 retries each failed commit up to {@code maxCommitRetries} more times and
 * records each retry in the WAL.
 */
public class TwoPhaseCommitCoordinator {

    public interface Participant {
        boolean prepare();
        boolean commit();
        boolean abort();
    }

    private final List<Participant> participants;
    private final long timeoutMs;
    private final int maxCommitRetries;
    private final List<String> wal;

    public TwoPhaseCommitCoordinator(List<Participant> participants, long timeoutMs) {
        this(participants, timeoutMs, 2);
    }

    public TwoPhaseCommitCoordinator(List<Participant> participants, long timeoutMs, int maxCommitRetries) {
        if (maxCommitRetries < 0) {
            throw new IllegalArgumentException("max_commit_retries must be >= 0");
        }
        this.participants = participants;
        this.timeoutMs = timeoutMs;
        this.maxCommitRetries = maxCommitRetries;
        this.wal = new ArrayList<>();
    }

    public List<String> getWal() {
        return Collections.unmodifiableList(wal);
    }

    public boolean executeTransaction() {
        wal.add("TX_START");

        List<Participant> preparedParticipants = new ArrayList<>();
        boolean allPrepared = true;

        for (Participant p : participants) {
            try {
                // Mock timeout handling - in real world would use Future/Executors
                boolean vote = p.prepare();
                if (vote) {
                    preparedParticipants.add(p);
                    wal.add("PREPARE_OK");
                } else {
                    wal.add("PREPARE_NO");
                    allPrepared = false;
                    break;
                }
            } catch (Exception e) {
                wal.add("PREPARE_ERR");
                allPrepared = false;
                break;
            }
        }

        if (allPrepared) {
            wal.add("COMMIT_START");
            boolean commitSuccess = true;
            for (Participant p : preparedParticipants) {
                if (!commitWithRetries(p)) {
                    commitSuccess = false;
                }
            }

            if (commitSuccess) {
                wal.add("TX_COMMITTED");
                return true;
            } else {
                wal.add("TX_INCONSISTENT"); // Requires manual intervention
                return false;
            }
        } else {
            wal.add("ABORT_START");
            for (Participant p : preparedParticipants) {
                try {
                    boolean success = p.abort();
                    if (success) {
                        wal.add("ABORT_OK");
                    } else {
                        wal.add("ABORT_ERR");
                    }
                } catch (Exception e) {
                    wal.add("ABORT_ERR");
                }
            }
            wal.add("TX_ABORTED");
            return false;
        }
    }

    private boolean commitWithRetries(Participant participant) {
        int attempts = maxCommitRetries + 1;
        for (int attempt = 0; attempt < attempts; attempt++) {
            try {
                if (participant.commit()) {
                    wal.add("COMMIT_OK");
                    return true;
                }
            } catch (Exception e) {
                // A failed commit is retried below.
            }
            if (attempt < attempts - 1) {
                wal.add("COMMIT_RETRY");
            }
        }
        wal.add("COMMIT_ERR");
        return false;
    }

    public interface SagaStep {
        boolean execute();
        boolean compensate();
    }

    public static class SagaOrchestrator {
        private final List<SagaStep> steps;
        private String state;
        private final List<SagaStep> executedSteps;

        public SagaOrchestrator(List<SagaStep> steps) {
            this.steps = steps;
            this.state = "INIT";
            this.executedSteps = new ArrayList<>();
        }

        public String getState() {
            return state;
        }

        public boolean execute() {
            this.state = "RUNNING";

            for (SagaStep step : steps) {
                try {
                    boolean success = step.execute();
                    if (success) {
                        executedSteps.add(step);
                    } else {
                        this.state = "COMPENSATING";
                        compensate();
                        return false;
                    }
                } catch (Exception e) {
                    this.state = "COMPENSATING";
                    compensate();
                    return false;
                }
            }

            this.state = "COMPLETED";
            return true;
        }

        private void compensate() {
            for (int i = executedSteps.size() - 1; i >= 0; i--) {
                SagaStep step = executedSteps.get(i);
                try {
                    step.compensate();
                } catch (Exception e) {
                    // Log error, queue for manual intervention
                }
            }
            this.state = "COMPENSATED";
        }
    }
}
