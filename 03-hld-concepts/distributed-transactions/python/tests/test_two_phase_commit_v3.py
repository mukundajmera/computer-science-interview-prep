"""Tests for the v3 two-phase commit coordinator and saga orchestrator: commit retries (inherited from v2) and WAL recovery.
The module is loaded under its own name so these tests never exercise another version."""
import importlib.util
import os
import sys
import unittest

_PATH = os.path.join(os.path.dirname(__file__), "..", "v3-optimized", "two_phase_commit_coordinator.py")
_spec = importlib.util.spec_from_file_location("two_phase_commit_coordinator_v3", _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
Participant = _module.Participant
TwoPhaseCommitCoordinator = _module.TwoPhaseCommitCoordinator
SagaStep = _module.SagaStep
SagaOrchestrator = _module.SagaOrchestrator


class Scripted(Participant):
    """A participant whose answers are scripted. A script item is True, False or an Exception."""

    def __init__(self, name, log, prepare=(True,), commit=(True,), abort=(True,)):
        self.name = name
        self.log = log
        self.scripts = {"prepare": list(prepare), "commit": list(commit), "abort": list(abort)}
        self.calls = {"prepare": 0, "commit": 0, "abort": 0}

    def _answer(self, kind):
        self.calls[kind] += 1
        self.log.append(self.name + "." + kind)
        script = self.scripts[kind]
        item = script[min(self.calls[kind], len(script)) - 1]
        if isinstance(item, Exception):
            raise item
        return item

    def prepare(self):
        return self._answer("prepare")

    def commit(self):
        return self._answer("commit")

    def abort(self):
        return self._answer("abort")


class Step(SagaStep):
    def __init__(self, name, log, execute=True, compensate=True):
        self.name = name
        self.log = log
        self.execute_result = execute
        self.compensate_result = compensate

    def execute(self):
        self.log.append(self.name + ".execute")
        if isinstance(self.execute_result, Exception):
            raise self.execute_result
        return self.execute_result

    def compensate(self):
        self.log.append(self.name + ".compensate")
        if isinstance(self.compensate_result, Exception):
            raise self.compensate_result
        return self.compensate_result


class TestTwoPhaseCommitV3(unittest.TestCase):
    def test_all_yes_commits_every_participant_in_order(self):
        log = []
        c = TwoPhaseCommitCoordinator([Scripted("a", log), Scripted("b", log)])
        self.assertEqual([], c.wal)
        self.assertIs(True, c.execute_transaction())
        self.assertEqual(["a.prepare", "b.prepare", "a.commit", "b.commit"], log)
        self.assertEqual(["TX_START", "PREPARE_OK", "PREPARE_OK", "COMMIT_START",
                          "COMMIT_OK", "COMMIT_OK", "TX_COMMITTED"], c.wal)

    def test_a_no_vote_aborts_only_the_prepared_participants(self):
        log = []
        c = TwoPhaseCommitCoordinator([Scripted("a", log), Scripted("b", log, prepare=(False,)),
                                       Scripted("c", log)])
        self.assertIs(False, c.execute_transaction())
        self.assertEqual(["a.prepare", "b.prepare", "a.abort"], log)
        self.assertEqual(["TX_START", "PREPARE_OK", "PREPARE_NO", "ABORT_START",
                          "ABORT_OK", "TX_ABORTED"], c.wal)

    def test_a_prepare_exception_aborts_the_prepared_participants(self):
        log = []
        c = TwoPhaseCommitCoordinator([Scripted("a", log), Scripted("b", log, prepare=(RuntimeError("x"),))])
        self.assertIs(False, c.execute_transaction())
        self.assertEqual(["a.prepare", "b.prepare", "a.abort"], log)
        self.assertEqual(["TX_START", "PREPARE_OK", "PREPARE_ERR", "ABORT_START",
                          "ABORT_OK", "TX_ABORTED"], c.wal)

    def test_abort_failures_are_logged_and_do_not_stop_the_other_aborts(self):
        log = []
        c = TwoPhaseCommitCoordinator([
            Scripted("a", log, abort=(False,)),
            Scripted("b", log, abort=(RuntimeError("x"),)),
            Scripted("c", log),
            Scripted("d", log, prepare=(False,)),
        ])
        self.assertIs(False, c.execute_transaction())
        self.assertEqual(["TX_START", "PREPARE_OK", "PREPARE_OK", "PREPARE_OK", "PREPARE_NO", "ABORT_START",
                          "ABORT_ERR", "ABORT_ERR", "ABORT_OK", "TX_ABORTED"], c.wal)
        self.assertEqual(["a.abort", "b.abort", "c.abort"], log[-3:])

    def test_a_failed_commit_is_retried_and_then_succeeds(self):
        log = []
        flaky = Scripted("a", log, commit=(False, False, True))
        c = TwoPhaseCommitCoordinator([flaky, Scripted("b", log)])
        self.assertIs(True, c.execute_transaction())
        self.assertEqual(3, flaky.calls["commit"])
        self.assertEqual(["TX_START", "PREPARE_OK", "PREPARE_OK", "COMMIT_START", "COMMIT_RETRY",
                          "COMMIT_RETRY", "COMMIT_OK", "COMMIT_OK", "TX_COMMITTED"], c.wal)

    def test_a_commit_exception_is_retried(self):
        log = []
        flaky = Scripted("a", log, commit=(RuntimeError("x"), True))
        c = TwoPhaseCommitCoordinator([flaky])
        self.assertIs(True, c.execute_transaction())
        self.assertEqual(2, flaky.calls["commit"])
        self.assertEqual(["TX_START", "PREPARE_OK", "COMMIT_START", "COMMIT_RETRY", "COMMIT_OK",
                          "TX_COMMITTED"], c.wal)

    def test_exhausted_retries_leave_the_transaction_inconsistent(self):
        log = []
        broken = Scripted("a", log, commit=(False,))
        c = TwoPhaseCommitCoordinator([broken, Scripted("b", log)])
        self.assertIs(False, c.execute_transaction())
        self.assertEqual(3, broken.calls["commit"])
        self.assertEqual(["TX_START", "PREPARE_OK", "PREPARE_OK", "COMMIT_START", "COMMIT_RETRY",
                          "COMMIT_RETRY", "COMMIT_ERR", "COMMIT_OK", "TX_INCONSISTENT"], c.wal)
        self.assertEqual("b.commit", log[-1])

    def test_zero_retries_gives_one_attempt_and_no_retry_entry(self):
        log = []
        broken = Scripted("a", log, commit=(False,))
        c = TwoPhaseCommitCoordinator([broken], max_commit_retries=0)
        self.assertIs(False, c.execute_transaction())
        self.assertEqual(1, broken.calls["commit"])
        self.assertEqual(["TX_START", "PREPARE_OK", "COMMIT_START", "COMMIT_ERR", "TX_INCONSISTENT"], c.wal)

    def test_custom_retry_count_is_honoured(self):
        log = []
        broken = Scripted("a", log, commit=(False,))
        c = TwoPhaseCommitCoordinator([broken], max_commit_retries=1)
        self.assertIs(False, c.execute_transaction())
        self.assertEqual(2, broken.calls["commit"])
        self.assertEqual(1, c.wal.count("COMMIT_RETRY"))

    def test_the_commit_phase_never_calls_abort(self):
        log = []
        a = Scripted("a", log, commit=(False,))
        c = TwoPhaseCommitCoordinator([a])
        c.execute_transaction()
        self.assertEqual(0, a.calls["abort"])

    def test_defaults_and_stored_settings(self):
        parts = [Scripted("a", [])]
        c = TwoPhaseCommitCoordinator(parts)
        self.assertEqual(2, c.max_commit_retries)
        self.assertEqual(1000, c.timeout_ms)
        self.assertIs(parts, c.participants)
        c = TwoPhaseCommitCoordinator(parts, timeout_ms=50, max_commit_retries=4)
        self.assertEqual(50, c.timeout_ms)
        self.assertEqual(4, c.max_commit_retries)

    def test_max_commit_retries_must_be_a_non_negative_int(self):
        for bad in (-1, True, False, 1.5, None, "2"):
            with self.subTest(bad=bad):
                with self.assertRaises(ValueError) as ctx:
                    TwoPhaseCommitCoordinator([], max_commit_retries=bad)
                self.assertEqual("max_commit_retries must be >= 0", str(ctx.exception))
        self.assertEqual(0, TwoPhaseCommitCoordinator([], max_commit_retries=0).max_commit_retries)

    def test_a_prepare_exception_stops_the_prepare_loop(self):
        log = []
        c = TwoPhaseCommitCoordinator([Scripted("a", log, prepare=(ValueError("x"),)), Scripted("b", log)])
        self.assertIs(False, c.execute_transaction())
        self.assertEqual(["a.prepare"], log)

    def test_commit_helper_returns_real_booleans(self):
        log = []
        c = TwoPhaseCommitCoordinator([])
        self.assertIs(True, c._commit_with_retries(Scripted("a", log)))
        self.assertIs(False, c._commit_with_retries(Scripted("b", log, commit=(False,))))

    def test_abstract_methods_raise(self):
        for obj, names in ((Participant(), ("prepare", "commit", "abort")),
                           (SagaStep(), ("execute", "compensate"))):
            for name in names:
                with self.subTest(name=name):
                    with self.assertRaises(NotImplementedError):
                        getattr(obj, name)()

    def test_an_empty_participant_list_commits(self):
        c = TwoPhaseCommitCoordinator([])
        self.assertIs(True, c.execute_transaction())
        self.assertEqual(["TX_START", "COMMIT_START", "TX_COMMITTED"], c.wal)


class TestSagaV3(unittest.TestCase):
    def test_a_new_orchestrator_is_in_init(self):
        self.assertEqual("INIT", SagaOrchestrator([]).state)

    def test_all_steps_succeed(self):
        log = []
        saga = SagaOrchestrator([Step("a", log), Step("b", log)])
        self.assertIs(True, saga.execute())
        self.assertEqual("COMPLETED", saga.state)
        self.assertEqual(["a.execute", "b.execute"], log)

    def test_a_failed_step_compensates_the_earlier_steps_in_reverse(self):
        log = []
        saga = SagaOrchestrator([Step("a", log), Step("b", log), Step("c", log, execute=False),
                                 Step("d", log)])
        self.assertIs(False, saga.execute())
        self.assertEqual("COMPENSATED", saga.state)
        self.assertEqual(["a.execute", "b.execute", "c.execute", "b.compensate", "a.compensate"], log)

    def test_a_step_exception_also_compensates(self):
        log = []
        saga = SagaOrchestrator([Step("a", log), Step("b", log, execute=RuntimeError("x"))])
        self.assertIs(False, saga.execute())
        self.assertEqual("COMPENSATED", saga.state)
        self.assertEqual(["a.execute", "b.execute", "a.compensate"], log)

    def test_a_compensation_failure_does_not_stop_the_others(self):
        log = []
        saga = SagaOrchestrator([Step("a", log), Step("b", log, compensate=RuntimeError("x")),
                                 Step("c", log, execute=False)])
        self.assertIs(False, saga.execute())
        self.assertEqual("COMPENSATED", saga.state)
        self.assertEqual(["a.execute", "b.execute", "c.execute", "b.compensate", "a.compensate"], log)

    def test_a_first_step_failure_compensates_nothing(self):
        log = []
        saga = SagaOrchestrator([Step("a", log, execute=False)])
        self.assertIs(False, saga.execute())
        self.assertEqual(["a.execute"], log)
        self.assertEqual("COMPENSATED", saga.state)

    def test_state_is_running_while_executing_and_compensating_while_rolling_back(self):
        seen = []

        class Probe(SagaStep):
            def execute(inner):
                seen.append(("execute", saga.state))
                return True

            def compensate(inner):
                seen.append(("compensate", saga.state))
                return True

        class Fail(SagaStep):
            def execute(inner):
                seen.append(("fail", saga.state))
                return False

            def compensate(inner):
                return True

        saga = SagaOrchestrator([Probe(), Fail()])
        self.assertIs(False, saga.execute())
        self.assertEqual([("execute", "RUNNING"), ("fail", "RUNNING"), ("compensate", "COMPENSATING")], seen)
        self.assertEqual("COMPENSATED", saga.state)

    def test_state_is_compensating_while_rolling_back_after_a_step_exception(self):
        seen = []

        class Probe(SagaStep):
            def execute(inner):
                return True

            def compensate(inner):
                seen.append(saga.state)
                return True

        class Boom(SagaStep):
            def execute(inner):
                raise RuntimeError("x")

        saga = SagaOrchestrator([Probe(), Boom()])
        self.assertIs(False, saga.execute())
        self.assertEqual(["COMPENSATING"], seen)
        self.assertEqual("COMPENSATED", saga.state)

    def test_any_exception_type_is_handled_in_every_phase(self):
        log = []
        c = TwoPhaseCommitCoordinator([Scripted("a", log, abort=(ValueError("x"),)),
                                       Scripted("b", log, prepare=(False,))])
        self.assertIs(False, c.execute_transaction())
        self.assertIn("ABORT_ERR", c.wal)
        flaky = Scripted("c", [], commit=(ValueError("x"), True))
        c = TwoPhaseCommitCoordinator([flaky])
        self.assertIs(True, c.execute_transaction())
        self.assertEqual(2, flaky.calls["commit"])
        log = []
        saga = SagaOrchestrator([Step("a", log, compensate=ValueError("x")),
                                 Step("b", log, execute=ValueError("x"))])
        self.assertIs(False, saga.execute())
        self.assertEqual("COMPENSATED", saga.state)
        self.assertEqual(["a.execute", "b.execute", "a.compensate"], log)

class TestRecoveryV3(unittest.TestCase):
    def _coordinator(self, log, **kw):
        return TwoPhaseCommitCoordinator([Scripted("a", log, **kw), Scripted("b", log)])

    def test_a_logged_commit_decision_is_rolled_forward_to_every_participant(self):
        log = []
        c = self._coordinator(log)
        result = c.recover(["TX_START", "PREPARE_OK", "PREPARE_OK", "COMMIT_START", "COMMIT_OK"])
        self.assertEqual("COMMITTED", result)
        self.assertEqual(["a.commit", "b.commit"], log)
        self.assertEqual(["TX_START", "PREPARE_OK", "PREPARE_OK", "COMMIT_START", "COMMIT_OK",
                          "COMMIT_OK", "COMMIT_OK", "TX_COMMITTED"], c.wal)

    def test_roll_forward_retries_a_failed_commit(self):
        log = []
        c = self._coordinator(log, commit=(False, True))
        self.assertEqual("COMMITTED", c.recover(["TX_START", "COMMIT_START"]))
        self.assertEqual(["a.commit", "a.commit", "b.commit"], log)
        self.assertEqual(["TX_START", "COMMIT_START", "COMMIT_RETRY", "COMMIT_OK", "COMMIT_OK",
                          "TX_COMMITTED"], c.wal)

    def test_roll_forward_that_cannot_finish_is_inconsistent(self):
        log = []
        c = self._coordinator(log, commit=(False,))
        self.assertEqual("INCONSISTENT", c.recover(["TX_START", "COMMIT_START"]))
        self.assertEqual("TX_INCONSISTENT", c.wal[-1])
        self.assertEqual("b.commit", log[-1])

    def test_a_started_transaction_without_a_decision_is_aborted(self):
        log = []
        c = self._coordinator(log)
        self.assertEqual("ABORTED", c.recover(["TX_START", "PREPARE_OK"]))
        self.assertEqual(["a.abort", "b.abort"], log)
        self.assertEqual(["TX_START", "PREPARE_OK", "ABORT_START", "ABORT_OK", "ABORT_OK",
                          "TX_ABORTED"], c.wal)

    def test_presumed_abort_logs_failed_and_raising_aborts(self):
        log = []
        c = TwoPhaseCommitCoordinator([Scripted("a", log, abort=(False,)),
                                       Scripted("b", log, abort=(RuntimeError("x"),)),
                                       Scripted("c", log)])
        self.assertEqual("ABORTED", c.recover(["TX_START"]))
        self.assertEqual(["TX_START", "ABORT_START", "ABORT_ERR", "ABORT_ERR", "ABORT_OK",
                          "TX_ABORTED"], c.wal)
        self.assertEqual(["a.abort", "b.abort", "c.abort"], log)

    def test_finished_transactions_are_not_replayed(self):
        for done, expected in (("TX_COMMITTED", "COMMITTED"), ("TX_ABORTED", "ABORTED")):
            with self.subTest(done=done):
                log = []
                c = self._coordinator(log)
                self.assertEqual(expected, c.recover(["TX_START", "COMMIT_START", done]))
                self.assertEqual([], log)
                self.assertEqual(["TX_START", "COMMIT_START", done], c.wal)

    def test_an_empty_log_does_nothing(self):
        log = []
        c = self._coordinator(log)
        self.assertEqual("NONE", c.recover([]))
        self.assertEqual([], log)
        self.assertEqual([], c.wal)

    def test_recovery_copies_the_log_it_is_given(self):
        source = ["TX_START", "COMMIT_START"]
        c = self._coordinator([])
        c.recover(source)
        self.assertEqual(["TX_START", "COMMIT_START"], source)
        self.assertIsNot(source, c.wal)

    def test_a_commit_decision_wins_over_a_start_only_log_entry_order(self):
        log = []
        c = self._coordinator(log)
        self.assertEqual("COMMITTED", c.recover(["COMMIT_START"]))
        self.assertEqual(["a.commit", "b.commit"], log)

    def test_recovered_log_matches_what_a_crash_after_commit_start_leaves(self):
        log = []
        crashed = TwoPhaseCommitCoordinator([Scripted("a", log, commit=(RuntimeError("crash"),) * 9),
                                             Scripted("b", log)], max_commit_retries=0)
        crashed.execute_transaction()
        self.assertIn("COMMIT_START", crashed.wal)
        fresh = TwoPhaseCommitCoordinator([Scripted("a", []), Scripted("b", [])])
        self.assertEqual("COMMITTED", fresh.recover(crashed.wal[:4]))

    def test_recovery_handles_any_exception_type(self):
        log = []
        c = TwoPhaseCommitCoordinator([Scripted("a", log, abort=(ValueError("x"),)),
                                       Scripted("b", log, abort=(RuntimeError("x"),))])
        self.assertEqual("ABORTED", c.recover(["TX_START"]))
        self.assertEqual(["TX_START", "ABORT_START", "ABORT_ERR", "ABORT_ERR", "TX_ABORTED"], c.wal)
        flaky = Scripted("c", [], commit=(ValueError("x"), True))
        c = TwoPhaseCommitCoordinator([flaky])
        self.assertEqual("COMMITTED", c.recover(["COMMIT_START"]))
        self.assertEqual(2, flaky.calls["commit"])
        self.assertEqual(["COMMIT_START", "COMMIT_RETRY", "COMMIT_OK", "TX_COMMITTED"], c.wal)

    def test_recovery_uses_the_configured_retry_count(self):
        broken = Scripted("a", [], commit=(False,))
        c = TwoPhaseCommitCoordinator([broken], max_commit_retries=0)
        self.assertEqual("INCONSISTENT", c.recover(["COMMIT_START"]))
        self.assertEqual(1, broken.calls["commit"])
        self.assertEqual(["COMMIT_START", "COMMIT_ERR", "TX_INCONSISTENT"], c.wal)

    def test_an_aborted_log_is_not_aborted_again(self):
        log = []
        c = TwoPhaseCommitCoordinator([Scripted("a", log)])
        self.assertEqual("ABORTED", c.recover(["TX_START", "ABORT_START", "TX_ABORTED"]))
        self.assertEqual([], log)

    def test_committed_wins_over_aborted_in_either_order(self):
        for tail in (["TX_COMMITTED", "TX_ABORTED"], ["TX_ABORTED", "TX_COMMITTED"]):
            with self.subTest(tail=tail):
                log = []
                c = self._coordinator(log)
                self.assertEqual("COMMITTED", c.recover(["TX_START"] + tail))
                self.assertEqual([], log)

    def test_an_inconsistent_tail_after_commit_start_is_retried_and_can_commit(self):
        log = []
        c = self._coordinator(log)
        done = ["TX_START", "COMMIT_START", "COMMIT_OK", "COMMIT_ERR", "TX_INCONSISTENT"]
        self.assertEqual("COMMITTED", c.recover(done))
        self.assertEqual(["a.commit", "b.commit"], log)
        self.assertEqual(done + ["COMMIT_OK", "COMMIT_OK", "TX_COMMITTED"], c.wal)

    def test_presumed_abort_aborts_every_participant_not_only_prepared_ones(self):
        log = []
        c = TwoPhaseCommitCoordinator([Scripted("a", log), Scripted("b", log), Scripted("c", log)])
        self.assertEqual("ABORTED", c.recover(["TX_START", "PREPARE_OK", "PREPARE_NO"]))
        self.assertEqual(["a.abort", "b.abort", "c.abort"], log)


if __name__ == "__main__":
    unittest.main()
