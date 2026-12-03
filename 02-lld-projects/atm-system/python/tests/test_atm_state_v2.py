"""Tests for the atm-system v2-extended track (real code, loaded under unique names)."""
import contextlib
import importlib.util
import io
import os
import sys
import unittest

_HERE = os.path.dirname(os.path.abspath(__file__))
_FOLDER = os.path.join(_HERE, "..", "v2-extended")
_TOP = ("enums", "models", "states")


def _load():
    """Import atm.py with this folder's enums/models/states, then restore sys.modules."""
    saved = {k: sys.modules.pop(k) for k in list(sys.modules) if k.split(".")[0] in _TOP}
    sys.path.insert(0, _FOLDER)
    try:
        spec = importlib.util.spec_from_file_location("atm_v2_under_test", os.path.join(_FOLDER, "atm.py"))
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


class TestAtmStatesV2(Base):
    def test_happy_path_walks_through_states(self):
        self.assertEqual(self.atm.state_type, self.T.IDLE)
        self.quiet(self.atm.insert_card, self.card)
        self.assertEqual(self.atm.state_type, self.T.HAS_CARD)
        self.assertTrue(self.quiet(self.atm.authenticate_pin, "1234"))
        self.assertEqual(self.atm.state_type, self.T.AUTHENTICATED)
        self.quiet(self.atm.eject_card)
        self.assertEqual(self.atm.state_type, self.T.IDLE)

    def test_cash_operations_rejected_before_authentication(self):
        self.assertFalse(self.quiet(self.atm.withdraw, 10))
        self.quiet(self.atm.insert_card, self.card)
        self.assertFalse(self.quiet(self.atm.withdraw, 10))
        self.assertFalse(self.quiet(self.atm.deposit, 10))
        self.assertEqual(self.account.balance, 100.0)

    def test_wrong_pin_keeps_has_card_state(self):
        self.quiet(self.atm.insert_card, self.card)
        self.assertFalse(self.quiet(self.atm.authenticate_pin, "0000"))
        self.assertEqual(self.atm.state_type, self.T.HAS_CARD)

    def test_withdraw_and_deposit_update_balance_and_log(self):
        self.login()
        self.assertTrue(self.quiet(self.atm.withdraw, 30))
        self.assertTrue(self.quiet(self.atm.deposit, 5))
        self.assertEqual(self.account.balance, 75.0)
        self.assertEqual(len(self.atm._transactions), 2)

    def test_failed_withdraw_is_logged_as_failed(self):
        self.login()
        self.assertFalse(self.quiet(self.atm.withdraw, 500))
        self.assertEqual(self.account.balance, 100.0)
        self.assertEqual(self.atm._transactions[-1].status, self.enums.TransactionStatus.FAILED)

    def test_second_card_is_ignored_while_a_card_is_inserted(self):
        other = self.models.Card("9999888877776666", "Bob", self.account)
        self.quiet(self.atm.insert_card, self.card)
        self.quiet(self.atm.insert_card, other)
        self.assertIs(self.atm._current_card, self.card)

    def test_third_wrong_pin_locks_but_ejects_only_on_next_attempt(self):
        # Pinned as current behavior: v1 ejects the card on the locking attempt; v2 ejects on the next one.
        self.quiet(self.atm.insert_card, self.card)
        for _ in range(3):
            self.assertFalse(self.quiet(self.atm.authenticate_pin, "0000"))
        self.assertTrue(self.account.is_locked)
        self.assertEqual(self.atm.state_type, self.T.HAS_CARD)
        self.assertFalse(self.quiet(self.atm.authenticate_pin, "1234"))
        self.assertEqual(self.atm.state_type, self.T.IDLE)

    def test_eject_clears_session(self):
        self.login()
        self.quiet(self.atm.eject_card)
        self.assertIsNone(self.atm._current_card)
        self.assertIsNone(self.atm._current_account)
        self.assertFalse(self.quiet(self.atm.withdraw, 10))

    def test_track_has_no_lock_on_the_atm(self):
        # Pinned as current behavior: thread safety is the v3 change.
        self.assertFalse(hasattr(self.atm, "_lock"))


if __name__ == "__main__":
    unittest.main()
