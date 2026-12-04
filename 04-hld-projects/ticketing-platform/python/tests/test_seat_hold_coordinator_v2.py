"""Tests for the v2-scaled SeatHoldCoordinator with in-test fakes for the lock
store and the hold ledger. The existing multi-version test_ticketing_platform.py
is left as is."""
import importlib.util
import os
import sys
from datetime import datetime, timedelta, timezone

import pytest

_PATH = os.path.join(os.path.dirname(__file__), '..', 'v2-scaled', 'seat_hold_coordinator.py')
_spec = importlib.util.spec_from_file_location('seat_hold_coordinator_v2', _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
SeatHoldCoordinator = _module.SeatHoldCoordinator
HoldToken = _module.HoldToken


class FakeLockStore:
    def __init__(self):
        self.owners = {}
        self.unlocks = []
        self.expiries = {}

    def try_lock(self, event_id, seat_id, hold_id, expires_at):
        key = (event_id, seat_id)
        if key in self.owners:
            return False
        self.owners[key] = hold_id
        self.expiries[key] = expires_at
        return True

    def unlock(self, event_id, seat_id, hold_id):
        key = (event_id, seat_id)
        self.unlocks.append(key)
        if self.owners.get(key) == hold_id:
            del self.owners[key]


class FakeLedger:
    def __init__(self):
        self.tokens = {}
        self.expired = []
        self.fail_on_save = False
        self.save_error = RuntimeError('ledger down')
        self.replacement = None

    def save(self, token):
        if self.fail_on_save:
            raise self.save_error
        self.tokens[token.hold_id] = token
        return self.replacement if self.replacement is not None else token

    def find(self, hold_id):
        return self.tokens.get(hold_id)

    def mark_expired(self, hold_id):
        self.expired.append(hold_id)


def test_reserve_locks_every_seat_and_saves_token_with_ttl():
    locks, ledger = FakeLockStore(), FakeLedger()
    coordinator = SeatHoldCoordinator(locks, ledger)

    before = datetime.now(timezone.utc)
    token = coordinator.reserve('u1', 'evt1', ['A1', 'A2'], 300)
    after = datetime.now(timezone.utc)

    assert isinstance(token, HoldToken)
    assert (token.user_id, token.event_id, token.seat_ids) == ('u1', 'evt1', ['A1', 'A2'])
    assert token.hold_id
    assert locks.owners == {('evt1', 'A1'): token.hold_id, ('evt1', 'A2'): token.hold_id}
    assert ledger.tokens[token.hold_id] is token
    assert locks.expiries == {('evt1', 'A1'): token.expires_at, ('evt1', 'A2'): token.expires_at}
    assert before + timedelta(seconds=300) <= token.expires_at <= after + timedelta(seconds=300)
    assert token.expires_at.tzinfo is not None


def test_reserve_returns_whatever_the_ledger_save_returns():
    ledger = FakeLedger()
    ledger.replacement = HoldToken(hold_id='ledger-id', event_id='evt1', user_id='u1',
                                   seat_ids=['A1'], expires_at=datetime.now(timezone.utc))
    coordinator = SeatHoldCoordinator(FakeLockStore(), ledger)

    returned = coordinator.reserve('u1', 'evt1', ['A1'], 60)

    assert returned is ledger.replacement


def test_each_reservation_gets_its_own_hold_id():
    coordinator = SeatHoldCoordinator(FakeLockStore(), FakeLedger())

    first = coordinator.reserve('u1', 'evt1', ['A1'], 60)
    second = coordinator.reserve('u2', 'evt1', ['A2'], 60)

    assert first.hold_id != second.hold_id


def test_contested_seat_raises_and_rolls_back_seats_already_locked():
    locks, ledger = FakeLockStore(), FakeLedger()
    locks.owners[('evt1', 'B2')] = 'someone-else'
    coordinator = SeatHoldCoordinator(locks, ledger)

    with pytest.raises(RuntimeError, match='Seat B2 is already held or booked'):
        coordinator.reserve('u1', 'evt1', ['B1', 'B2', 'B3'], 60)

    # B1 was locked first and must be released; B3 was never tried.
    assert locks.unlocks == [('evt1', 'B1')]
    assert locks.owners == {('evt1', 'B2'): 'someone-else'}
    assert ledger.tokens == {}


def test_duplicate_seat_in_request_fails_on_second_lock_and_rolls_back():
    locks = FakeLockStore()
    coordinator = SeatHoldCoordinator(locks, FakeLedger())

    with pytest.raises(RuntimeError, match='Seat A1 is already held or booked'):
        coordinator.reserve('u1', 'evt1', ['A1', 'A1'], 60)

    assert locks.owners == {}


def test_ledger_failure_releases_all_locks_and_reraises():
    locks, ledger = FakeLockStore(), FakeLedger()
    ledger.fail_on_save = True
    coordinator = SeatHoldCoordinator(locks, ledger)

    with pytest.raises(RuntimeError, match='ledger down'):
        coordinator.reserve('u1', 'evt1', ['A1', 'A2'], 60)

    assert locks.owners == {}
    assert locks.unlocks == [('evt1', 'A1'), ('evt1', 'A2')]


def test_non_runtime_error_from_ledger_also_releases_locks_and_propagates():
    locks, ledger = FakeLockStore(), FakeLedger()
    ledger.fail_on_save = True
    ledger.save_error = KeyError('ledger-key')
    coordinator = SeatHoldCoordinator(locks, ledger)

    with pytest.raises(KeyError):
        coordinator.reserve('u1', 'evt1', ['A1', 'A2'], 60)

    assert locks.owners == {}
    assert locks.unlocks == [('evt1', 'A1'), ('evt1', 'A2')]


def test_release_unlocks_seats_marks_expired_and_frees_seats_for_others():
    locks, ledger = FakeLockStore(), FakeLedger()
    coordinator = SeatHoldCoordinator(locks, ledger)
    token = coordinator.reserve('u1', 'evt1', ['A1', 'A2'], 60)

    assert coordinator.release(token.hold_id, 'user cancelled') is True

    assert locks.owners == {}
    assert ledger.expired == [token.hold_id]
    nxt = coordinator.reserve('u2', 'evt1', ['A1'], 60)
    assert locks.owners == {('evt1', 'A1'): nxt.hold_id}


def test_release_of_unknown_hold_returns_false_and_touches_nothing():
    locks, ledger = FakeLockStore(), FakeLedger()
    coordinator = SeatHoldCoordinator(locks, ledger)

    assert coordinator.release('no-such-hold', 'x') is False

    assert locks.unlocks == []
    assert ledger.expired == []


def test_expire_stale_is_currently_a_stub_returning_zero():
    coordinator = SeatHoldCoordinator(FakeLockStore(), FakeLedger())

    # Pinned as current behavior: expiry is left to the lock store TTL.
    assert coordinator.expire_stale(datetime.now(timezone.utc)) == 0


def test_protocols_keep_their_operations_and_are_plain_methods():
    import inspect
    expected = {
        'LockStore': ['try_lock', 'unlock'],
        'HoldLedger': ['find', 'mark_expired', 'save'],
    }
    for name, methods in expected.items():
        protocol = getattr(_module, name)
        assert getattr(protocol, '_is_protocol', False) is True, name
        names = sorted(n for n, v in vars(protocol).items() if callable(v) and not n.startswith('_'))
        assert names == methods, name
        for method_name in methods:
            assert not isinstance(inspect.getattr_static(protocol, method_name), staticmethod), (name, method_name)
            assert not inspect.iscoroutinefunction(getattr(protocol, method_name)), (name, method_name)

