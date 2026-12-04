package v3optimized;

import java.util.ArrayList;
import java.util.List;
import java.util.Collections;

/**
 * Two-phase commit with commit retries and WAL recovery, plus the v1 saga orchestrator.
 *
 * <p>v2 retries each failed commit up to {@code maxCommitRetries} more times. v3 adds crash
 * recovery: {@link #recover(List)} reads the write-ahead log a crashed coordinator left behind. If
 * the log shows the commit decision was written, recovery rolls the commit forward to every
 * participant. If the transaction started but no commit decision was written, recovery aborts it
 * (presumed abort).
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
    private List<String> wal;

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

    /**
     * Finishes a transaction from the WAL of a crashed coordinator. Returns COMMITTED, ABORTED,
     * INCONSISTENT or NONE. The recovered log replaces the WAL, and the steps recovery takes are
     * appended to it.
     */
    public String recover(List<String> log) {
        wal = new ArrayList<>(log);
        if (wal.contains("TX_COMMITTED")) {
            return "COMMITTED";
        }
        if (wal.contains("TX_ABORTED")) {
            return "ABORTED";
        }
        if (wal.contains("COMMIT_START")) {
            // The decision was commit, so every participant must commit.
            boolean ok = true;
            for (Participant p : participants) {
                if (!commitWithRetries(p)) {
                    ok = false;
                }
            }
            if (ok) {
                wal.add("TX_COMMITTED");
                return "COMMITTED";
            }
            wal.add("TX_INCONSISTENT");
            return "INCONSISTENT";
        }
        if (wal.contains("TX_START")) {
            // No decision was written: abort everyone (presumed abort).
            wal.add("ABORT_START");
            for (Participant p : participants) {
                try {
                    wal.add(p.abort() ? "ABORT_OK" : "ABORT_ERR");
                } catch (Exception e) {
                    wal.add("ABORT_ERR");
                }
            }
            wal.add("TX_ABORTED");
            return "ABORTED";
        }
        return "NONE";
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
