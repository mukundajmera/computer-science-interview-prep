"""Two-phase commit with commit retries and WAL recovery, plus the v1 saga orchestrator.

v2 retries each failed commit up to `max_commit_retries` more times. v3 adds
crash recovery: `recover(log)` reads the write-ahead log a crashed coordinator
left behind. If the log shows the commit decision was written, recovery rolls
the commit forward to every participant. If the transaction started but no
commit decision was written, recovery aborts it (presumed abort).
"""
import time
from typing import List, Optional

class Participant:
    def prepare(self) -> bool:
        """Vote on whether the transaction can be committed."""
        raise NotImplementedError

    def commit(self) -> bool:
        """Commit the transaction."""
        raise NotImplementedError

    def abort(self) -> bool:
        """Abort the transaction."""
        raise NotImplementedError

class TwoPhaseCommitCoordinator:
    def __init__(self, participants: List[Participant], timeout_ms: int = 1000,
                 max_commit_retries: int = 2):
        if isinstance(max_commit_retries, bool) or not isinstance(max_commit_retries, int) \
                or max_commit_retries < 0:
            raise ValueError("max_commit_retries must be >= 0")
        self.participants = participants
        self.timeout_ms = timeout_ms
        self.max_commit_retries = max_commit_retries
        self.wal: List[str] = []

    def execute_transaction(self) -> bool:
        self.wal.append("TX_START")

        # Phase 1: Prepare
        prepared_participants: List[Participant] = []
        all_prepared = True

        for p in self.participants:
            try:
                # Mocking timeout with a simple try-catch block for demo purposes
                # In a real system, async with a timeout or threading would be used
                vote = p.prepare()
                if vote:
                    prepared_participants.append(p)
                    self.wal.append(f"PREPARE_OK")
                else:
                    self.wal.append(f"PREPARE_NO")
                    all_prepared = False
                    break
            except Exception:
                self.wal.append(f"PREPARE_ERR")
                all_prepared = False
                break

        # Phase 2: Commit or Abort
        if all_prepared:
            self.wal.append("COMMIT_START")
            commit_success = True
            for p in prepared_participants:
                if not self._commit_with_retries(p):
                    commit_success = False

            if commit_success:
                self.wal.append("TX_COMMITTED")
                return True
            else:
                self.wal.append("TX_INCONSISTENT") # Needs manual intervention
                return False
        else:
            self.wal.append("ABORT_START")
            for p in prepared_participants:
                try:
                    success = p.abort()
                    if success:
                        self.wal.append("ABORT_OK")
                    else:
                        self.wal.append("ABORT_ERR")
                except Exception:
                    self.wal.append("ABORT_ERR")
            self.wal.append("TX_ABORTED")
            return False

    def recover(self, log: List[str]) -> str:
        """Finish a transaction from the WAL of a crashed coordinator.

        Returns COMMITTED, ABORTED, INCONSISTENT or NONE. The recovered log
        replaces self.wal, and the steps recovery takes are appended to it.
        """
        self.wal = list(log)
        if "TX_COMMITTED" in self.wal:
            return "COMMITTED"
        if "TX_ABORTED" in self.wal:
            return "ABORTED"
        if "COMMIT_START" in self.wal:
            # The decision was commit, so every participant must commit.
            ok = True
            for p in self.participants:
                if not self._commit_with_retries(p):
                    ok = False
            if ok:
                self.wal.append("TX_COMMITTED")
                return "COMMITTED"
            self.wal.append("TX_INCONSISTENT")
            return "INCONSISTENT"
        if "TX_START" in self.wal:
            # No decision was written: abort everyone (presumed abort).
            self.wal.append("ABORT_START")
            for p in self.participants:
                try:
                    self.wal.append("ABORT_OK" if p.abort() else "ABORT_ERR")
                except Exception:
                    self.wal.append("ABORT_ERR")
            self.wal.append("TX_ABORTED")
            return "ABORTED"
        return "NONE"

    def _commit_with_retries(self, participant: Participant) -> bool:
        """Try to commit one participant, retrying a failure or exception."""
        attempts = self.max_commit_retries + 1
        for attempt in range(attempts):
            try:
                if participant.commit():
                    self.wal.append("COMMIT_OK")
                    return True
            except Exception:
                pass
            if attempt < attempts - 1:
                self.wal.append("COMMIT_RETRY")
        self.wal.append("COMMIT_ERR")
        return False


class SagaStep:
    def execute(self) -> bool:
        """Execute the forward action."""
        raise NotImplementedError

    def compensate(self) -> bool:
        """Execute the backward compensating action."""
        raise NotImplementedError

class SagaOrchestrator:
    def __init__(self, steps: List[SagaStep]):
        self.steps = steps
        self.state = "INIT"
        self.executed_steps: List[SagaStep] = []

    def execute(self) -> bool:
        self.state = "RUNNING"

        for step in self.steps:
            try:
                success = step.execute()
                if success:
                    self.executed_steps.append(step)
                else:
                    self.state = "COMPENSATING"
                    self._compensate()
                    return False
            except Exception:
                self.state = "COMPENSATING"
                self._compensate()
                return False

        self.state = "COMPLETED"
        return True

    def _compensate(self):
        for step in reversed(self.executed_steps):
            try:
                step.compensate()
            except Exception:
                # Log error and potentially queue for manual intervention
                pass
        self.state = "COMPENSATED"
