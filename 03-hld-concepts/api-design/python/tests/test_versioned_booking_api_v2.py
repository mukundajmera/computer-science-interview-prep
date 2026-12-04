"""Tests for the v2-extended booking API (idempotency conflict detection).
The module is loaded under its own name so these tests never exercise v1."""
import importlib.util
import os
import sys
from concurrent.futures import ThreadPoolExecutor

import pytest

_PATH = os.path.join(os.path.dirname(__file__), '..', 'v2-extended', 'versioned_booking_api.py')
_spec = importlib.util.spec_from_file_location('versioned_booking_api_v2', _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
VersionedBookingApi = _module.VersionedBookingApi
IdempotencyConflictError = _module.IdempotencyConflictError


@pytest.fixture
def api():
    return VersionedBookingApi()


def test_same_key_and_same_request_returns_the_first_booking(api):
    first = api.post_v1_events_event_id_bookings("e-1", "u-1", "k-1")
    retry = api.post_v1_events_event_id_bookings("e-1", "u-1", "k-1")
    assert retry is first
    assert api.get_v1_bookings_offset(0, 10) == [first]


def test_same_key_with_a_different_event_is_rejected(api):
    first = api.post_v1_events_event_id_bookings("e-1", "u-1", "k-1")
    with pytest.raises(IdempotencyConflictError):
        api.post_v1_events_event_id_bookings("e-2", "u-1", "k-1")
    assert api.get_v1_bookings_offset(0, 10) == [first]


def test_same_key_with_a_different_user_is_rejected(api):
    api.post_v1_events_event_id_bookings("e-1", "u-1", "k-1")
    with pytest.raises(IdempotencyConflictError):
        api.post_v1_events_event_id_bookings("e-1", "u-2", "k-1")


def test_the_conflict_error_is_a_value_error_naming_the_key(api):
    api.post_v1_events_event_id_bookings("e-1", "u-1", "k-1")
    with pytest.raises(ValueError) as info:
        api.post_v1_events_event_id_bookings("e-9", "u-1", "k-1")
    assert "k-1" in str(info.value)


def test_a_rejected_retry_does_not_use_up_a_booking_id(api):
    api.post_v1_events_event_id_bookings("e-1", "u-1", "k-1")
    with pytest.raises(IdempotencyConflictError):
        api.post_v1_events_event_id_bookings("e-2", "u-1", "k-1")
    second = api.post_v1_events_event_id_bookings("e-2", "u-2", "k-2")
    assert second.booking_id == "b-2"


@pytest.mark.parametrize("key", ["", "   ", "\u00a0 \t", None])
def test_blank_key_is_rejected(api, key):
    with pytest.raises(ValueError):
        api.post_v1_events_event_id_bookings("e-1", "u-1", key)
    assert api.get_v1_bookings_offset(0, 10) == []


def test_concurrent_first_requests_with_one_key_create_one_booking(api):
    with ThreadPoolExecutor(max_workers=8) as pool:
        results = list(pool.map(
            lambda _: api.post_v1_events_event_id_bookings("e-1", "u-1", "k-1"), range(32)))
    assert len(set(id(item) for item in results)) == 1
    assert len(api.get_v1_bookings_offset(0, 100)) == 1


def test_offset_and_cursor_pages_still_work(api):
    for i in range(5):
        api.post_v1_events_event_id_bookings("e-%d" % i, "u-%d" % i, "k-%d" % i)
    assert [b.booking_id for b in api.get_v1_bookings_offset(1, 2)] == ["b-2", "b-3"]
    items, next_cursor, has_more = api.get_v1_bookings_cursor(None, 2)
    assert [b.booking_id for b in items] == ["b-1", "b-2"]
    assert (next_cursor, has_more) == ("2", True)
    items, next_cursor, has_more = api.get_v1_bookings_cursor("4", 2)
    assert [b.booking_id for b in items] == ["b-5"]
    assert (next_cursor, has_more) == (None, False)


def test_offset_pages_clamp_a_negative_offset_and_a_negative_limit(api):
    for i in range(3):
        api.post_v1_events_event_id_bookings("e-%d" % i, "u-%d" % i, "k-%d" % i)
    assert [b.booking_id for b in api.get_v1_bookings_offset(-5, 2)] == ["b-1", "b-2"]
    assert api.get_v1_bookings_offset(0, -1) == []
    assert api.get_v1_bookings_offset(9, 2) == []


def test_an_empty_cursor_string_is_not_the_first_page(api):
    api.post_v1_events_event_id_bookings("e-1", "u-1", "k-1")
    with pytest.raises(ValueError):
        api.get_v1_bookings_cursor("", 2)


def test_a_retry_with_none_event_and_user_returns_the_first_booking(api):
    first = api.post_v1_events_event_id_bookings(None, None, "k-1")
    assert api.post_v1_events_event_id_bookings(None, None, "k-1") is first
    with pytest.raises(IdempotencyConflictError):
        api.post_v1_events_event_id_bookings("e-1", None, "k-1")
    with pytest.raises(IdempotencyConflictError):
        api.post_v1_events_event_id_bookings(None, "u-1", "k-1")


class SpyLock(object):
    """Counts how often the API takes its lock."""
    def __init__(self):
        self.entered = 0

    def __enter__(self):
        self.entered += 1
        return self

    def __exit__(self, *exc_info):
        return False


def test_every_public_method_takes_the_lock(api):
    for call in (
        lambda: api.post_v1_events_event_id_bookings("e-1", "u-1", "k-1"),
        lambda: api.get_v1_bookings_offset(0, 1),
        lambda: api.get_v1_bookings_cursor(None, 1),
    ):
        api._lock = SpyLock()
        call()
        assert api._lock.entered == 1
