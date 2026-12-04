"""Tests for the v3-optimized booking API (opaque keyset cursor).
The module is loaded under its own name so these tests never exercise v1."""
import importlib.util
import os
import sys

import pytest

_PATH = os.path.join(os.path.dirname(__file__), '..', 'v3-optimized', 'versioned_booking_api.py')
_spec = importlib.util.spec_from_file_location('versioned_booking_api_v3', _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
VersionedBookingApi = _module.VersionedBookingApi
IdempotencyConflictError = _module.IdempotencyConflictError
InvalidCursorError = _module.InvalidCursorError
encode_cursor = _module.encode_cursor
decode_cursor = _module.decode_cursor


def make_api(count):
    api = VersionedBookingApi()
    for i in range(1, count + 1):
        api.post_v1_events_event_id_bookings("e-%d" % i, "u-%d" % i, "k-%d" % i)
    return api


def ids(items):
    return [b.booking_id for b in items]


def test_pages_follow_the_cursor_to_the_end():
    api = make_api(5)
    items, cursor, has_more = api.get_v1_bookings_cursor(None, 2)
    assert ids(items) == ["b-1", "b-2"] and has_more is True
    items, cursor, has_more = api.get_v1_bookings_cursor(cursor, 2)
    assert ids(items) == ["b-3", "b-4"] and has_more is True
    items, cursor, has_more = api.get_v1_bookings_cursor(cursor, 2)
    assert ids(items) == ["b-5"]
    assert cursor is None and has_more is False


def test_the_cursor_is_an_opaque_token_not_a_position():
    api = make_api(4)
    _, cursor, _ = api.get_v1_bookings_cursor(None, 2)
    assert cursor == "YWZ0ZXI6Mg"
    assert cursor != "2"
    assert decode_cursor(cursor) == 2
    assert encode_cursor(2) == cursor
    assert encode_cursor(0) == "YWZ0ZXI6MA"


@pytest.mark.parametrize("cursor", [
    "2",                # a v2 style position
    "",                 # empty
    "!!!!",             # not base64
    "bm9wZTo1",         # decodes to "nope:5", wrong prefix
    "YWZ0ZXI6",         # "after:" with no number
    "YWZ0ZXI6LTE",      # "after:-1"
    "YWZ0ZXI6MDE",      # "after:01", not the canonical form
    "YWZ0ZXI6Mg==",     # padded, not the form the server issues
    "YWZ0ZXI6MQ+/",     # characters outside the url-safe alphabet
])
def test_a_cursor_the_server_did_not_issue_is_rejected(cursor):
    api = make_api(3)
    with pytest.raises(InvalidCursorError):
        api.get_v1_bookings_cursor(cursor, 2)


def test_the_invalid_cursor_error_is_a_value_error():
    assert issubclass(InvalidCursorError, ValueError)
    with pytest.raises(ValueError):
        decode_cursor("2")


def test_a_cursor_past_the_last_booking_returns_an_empty_final_page():
    api = make_api(3)
    items, cursor, has_more = api.get_v1_bookings_cursor(encode_cursor(3), 2)
    assert items == [] and cursor is None and has_more is False
    items, cursor, has_more = api.get_v1_bookings_cursor(encode_cursor(99), 2)
    assert items == [] and cursor is None and has_more is False


def test_a_full_last_page_reports_no_more():
    api = make_api(4)
    _, cursor, _ = api.get_v1_bookings_cursor(None, 2)
    items, cursor, has_more = api.get_v1_bookings_cursor(cursor, 2)
    assert ids(items) == ["b-3", "b-4"]
    assert cursor is None and has_more is False


@pytest.mark.parametrize("limit", [0, -1])
def test_limit_below_one_is_rejected(limit):
    with pytest.raises(ValueError):
        make_api(2).get_v1_bookings_cursor(None, limit)


def test_the_next_cursor_continues_after_a_new_booking_is_added():
    api = make_api(3)
    _, cursor, _ = api.get_v1_bookings_cursor(None, 2)
    api.post_v1_events_event_id_bookings("e-4", "u-4", "k-4")
    items, cursor, has_more = api.get_v1_bookings_cursor(cursor, 5)
    assert ids(items) == ["b-3", "b-4"] and has_more is False


def test_bookings_carry_their_sequence_number():
    api = make_api(2)
    items, _, _ = api.get_v1_bookings_cursor(None, 5)
    assert [b.sequence for b in items] == [1, 2]


def test_the_v2_idempotency_checks_are_kept():
    api = VersionedBookingApi()
    first = api.post_v1_events_event_id_bookings("e-1", "u-1", "k-1")
    assert api.post_v1_events_event_id_bookings("e-1", "u-1", "k-1") is first
    with pytest.raises(IdempotencyConflictError):
        api.post_v1_events_event_id_bookings("e-2", "u-1", "k-1")
    with pytest.raises(IdempotencyConflictError):
        api.post_v1_events_event_id_bookings("e-1", "u-2", "k-1")
    for key in ("", " ", "\u00a0 \t", None):
        with pytest.raises(ValueError):
            api.post_v1_events_event_id_bookings("e-1", "u-1", key)


def test_cursor_numbers_up_to_eighteen_digits_are_accepted_and_nineteen_are_not():
    api = make_api(2)
    items, cursor, has_more = api.get_v1_bookings_cursor(encode_cursor(10 ** 17), 2)
    assert items == [] and cursor is None and has_more is False
    assert decode_cursor(encode_cursor(10 ** 18 - 1)) == 10 ** 18 - 1
    with pytest.raises(InvalidCursorError):
        api.get_v1_bookings_cursor(encode_cursor(10 ** 18), 2)


def test_a_limit_of_one_returns_one_booking_per_page():
    api = make_api(3)
    items, cursor, has_more = api.get_v1_bookings_cursor(None, 1)
    assert ids(items) == ["b-1"] and has_more is True
    items, cursor, has_more = api.get_v1_bookings_cursor(cursor, 1)
    assert ids(items) == ["b-2"]
    items, cursor, has_more = api.get_v1_bookings_cursor(cursor, 1)
    assert ids(items) == ["b-3"] and cursor is None and has_more is False


def test_a_huge_limit_returns_the_rest():
    api = make_api(3)
    items, cursor, has_more = api.get_v1_bookings_cursor(encode_cursor(1), 2 ** 31 - 1)
    assert ids(items) == ["b-2", "b-3"] and cursor is None and has_more is False


def test_the_conflict_error_is_a_value_error():
    assert issubclass(IdempotencyConflictError, ValueError)
    api = make_api(1)
    with pytest.raises(ValueError):
        api.post_v1_events_event_id_bookings("e-9", "u-1", "k-1")


def test_a_retry_with_none_event_and_user_returns_the_first_booking():
    api = VersionedBookingApi()
    first = api.post_v1_events_event_id_bookings(None, None, "k-1")
    assert api.post_v1_events_event_id_bookings(None, None, "k-1") is first
    with pytest.raises(IdempotencyConflictError):
        api.post_v1_events_event_id_bookings("e-1", None, "k-1")


class SpyLock(object):
    """Counts how often the API takes its lock."""
    def __init__(self):
        self.entered = 0

    def __enter__(self):
        self.entered += 1
        return self

    def __exit__(self, *exc_info):
        return False


def test_every_public_method_takes_the_lock():
    api = VersionedBookingApi()
    for call in (
        lambda: api.post_v1_events_event_id_bookings("e-1", "u-1", "k-1"),
        lambda: api.get_v1_bookings_cursor(None, 1),
    ):
        api._lock = SpyLock()
        call()
        assert api._lock.entered == 1


@pytest.mark.parametrize("cursor", [5, b"YWZ0ZXI6Mg", 1.5, ["YWZ0ZXI6Mg"]])
def test_a_cursor_that_is_not_a_string_is_rejected_as_invalid(cursor):
    with pytest.raises(InvalidCursorError):
        decode_cursor(cursor)
    with pytest.raises(InvalidCursorError):
        make_api(2).get_v1_bookings_cursor(cursor, 1)


def test_the_error_messages_are_set():
    with pytest.raises(InvalidCursorError) as bad_cursor:
        decode_cursor("2")
    assert str(bad_cursor.value) == "cursor is not valid"
    api = make_api(1)
    with pytest.raises(IdempotencyConflictError) as conflict:
        api.post_v1_events_event_id_bookings("e-9", "u-1", "k-1")
    assert "k-1" in str(conflict.value)
