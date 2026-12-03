"""Tests for the atm-system v3-optimized track (real code, loaded under unique names)."""
import contextlib
import importlib.util
import io
import os
import sys
import unittest

_HERE = os.path.dirname(os.path.abspath(__file__))
_FOLDER = os.path.join(_HERE, "..", "v3-optimized")
_TOP = ("enums", "models", "states")


def _load():
    """Import atm.py with this folder's enums/models/states, then restore sys.modules."""
    saved = {k: sys.modules.pop(k) for k in list(sys.modules) if k.split(".")[0] in _TOP}
    sys.path.insert(0, _FOLDER)
    try:
        spec = importlib.util.spec_from_file_location("atm_v3_under_test", os.path.join(_FOLDER, "atm.py"))
        atm = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(atm)
        mine = {k: v for k, v in sys.modules.items() if k.split(".")[0] in _TOP}
    finally:
        sys.path.remove(_FOLDER)
        for k in [k for k in sys.modules if k.split(".")[0] in _TOP]:
            del sys.modules[k]
        sys.modules.update(saved)
    return atm, mine


ATM_MOD, _MODULES = _load()


class Base(unittest.TestCase):
    def setUp(self):
        # States import enums/models lazily inside methods, so keep this track's modules active.
        self._saved = {k: sys.modules.get(k) for k in _MODULES}
        sys.modules.update(_MODULES)
        self.models = _MODULES["models"]
        self.enums = _MODULES["enums"]
        self.states = _MODULES["states"]
        self.account = self.models.Account("A1", self.enums.AccountType.CHECKING, 100.0, "1234")
        self.card = self.models.Card("1111222233334444", "Ann", self.account)
        self.atm = ATM_MOD.ATM("ATM-1", "Lobby")

    def tearDown(self):
        for k, v in self._saved.items():
            if v is None:
                sys.modules.pop(k, None)
            else:
                sys.modules[k] = v

    def quiet(self, fn, *args):
        with contextlib.redirect_stdout(io.StringIO()):
            return fn(*args)

    def login(self):
        self.quiet(self.atm.insert_card, self.card)
        self.assertTrue(self.quiet(self.atm.authenticate_pin, "1234"))

    @property
    def T(self):
        return self.states.ATMStateType


class TestAtmThreadSafeV3(Base):
    def test_state_flow_matches_v2(self):
        self.assertEqual(self.atm.state_type, self.T.IDLE)
        self.login()
        self.assertEqual(self.atm.state_type, self.T.AUTHENTICATED)
        self.quiet(self.atm.eject_card)
        self.assertEqual(self.atm.state_type, self.T.IDLE)

    def test_atm_owns_a_lock(self):
        self.assertTrue(hasattr(self.atm, "_lock"))
        self.assertFalse(self.atm._lock.locked())

    def test_concurrent_withdrawals_never_overdraw(self):
        import threading

        self.login()
        results = []

        def worker():
            results.append(self.atm.withdraw(10))

        with contextlib.redirect_stdout(io.StringIO()):
            threads = [threading.Thread(target=worker) for _ in range(30)]
            for t in threads:
                t.start()
            for t in threads:
                t.join()
        self.assertEqual(results.count(True), 10)
        self.assertEqual(results.count(False), 20)
        self.assertEqual(self.account.balance, 0.0)
        self.assertEqual(len(self.atm._transactions), 30)

    def test_lock_is_released_after_a_failed_withdraw(self):
        self.login()
        self.assertFalse(self.quiet(self.atm.withdraw, 1000))
        self.assertFalse(self.atm._lock.locked())
        self.assertTrue(self.quiet(self.atm.withdraw, 10))

    def test_operations_before_login_rejected(self):
        self.assertFalse(self.quiet(self.atm.withdraw, 10))
        self.assertFalse(self.quiet(self.atm.deposit, 10))
        self.assertEqual(self.account.balance, 100.0)

    def test_balance_inquiry_is_logged_without_changing_balance(self):
        self.login()
        self.quiet(self.atm.check_balance)
        self.assertEqual(len(self.atm._transactions), 1)
        self.assertEqual(self.atm._transactions[0].tx_type, self.enums.TransactionType.BALANCE_INQUIRY)
        self.assertEqual(self.account.balance, 100.0)

    def test_deposit_rejects_non_positive_amount(self):
        self.login()
        self.assertFalse(self.quiet(self.atm.deposit, 0))
        self.assertFalse(self.quiet(self.atm.deposit, -5))
        self.assertEqual(self.account.balance, 100.0)


if __name__ == "__main__":
    unittest.main()
