import importlib.util
import os

import pytest

_HERE = os.path.dirname(os.path.abspath(__file__))
_PATH = os.path.join(_HERE, "..", "v3-optimized", "backpressure_buffer.py")
_SPEC = importlib.util.spec_from_file_location("backpressure_buffer_v3", _PATH)
v3 = importlib.util.module_from_spec(_SPEC)
_SPEC.loader.exec_module(v3)
Buffer = v3.BackpressureBuffer


def test_signals_follow_the_size():
    b = Buffer(capacity=4, high_mark=3, low_mark=1)
    assert [b.offer(i) for i in range(6)] == ["accepted", "accepted", "slow_down", "slow_down", "rejected", "rejected"]
    assert b.size() == 4
    assert b.rejected == 2
    assert b.is_slow() is True


def test_slow_mode_ends_only_at_the_low_mark():
    b = Buffer(capacity=4, high_mark=3, low_mark=1)
    for i in range(4):
        b.offer(i)
    assert b.take_batch(1) == [0]  # size 3, still above the low mark
    assert b.is_slow() is True
    assert b.offer(9) == "slow_down"  # size 4
    assert b.take_batch(3) == [1, 2, 3]  # size 1, at the low mark
    assert b.is_slow() is False
    assert b.offer(10) == "accepted"


def test_hysteresis_keeps_slow_mode_between_the_marks():
    b = Buffer(capacity=10, high_mark=6, low_mark=2)
    for i in range(6):
        b.offer(i)
    assert b.is_slow() is True
    b.take_batch(3)  # size 3, between the marks
    assert b.is_slow() is True
    assert b.offer(7) == "slow_down"
    b.take_batch(3)  # size 1
    assert b.is_slow() is False


def test_take_batch_is_fifo_and_bounded():
    b = Buffer(capacity=5, high_mark=5, low_mark=0)
    for i in range(5):
        b.offer(i)
    assert b.take_batch(2) == [0, 1]
    assert b.take_batch(10) == [2, 3, 4]
    assert b.take_batch(1) == []
    assert b.size() == 0


def test_a_rejected_item_is_not_stored_and_drain_accepts_again():
    b = Buffer(capacity=2, high_mark=2, low_mark=0)
    b.offer("a")
    assert b.offer("b") == "slow_down"
    assert b.offer("c") == "rejected"
    assert b.take_batch(5) == ["a", "b"]
    assert b.is_slow() is False
    assert b.offer("d") == "accepted"


def test_high_mark_equal_to_capacity_signals_on_the_last_free_slot():
    b = Buffer(capacity=3, high_mark=3, low_mark=0)
    assert b.offer(1) == "accepted"
    assert b.offer(2) == "accepted"
    assert b.offer(3) == "slow_down"
    assert b.offer(4) == "rejected"


def test_empty_take_clears_slow_mode_only_when_size_is_at_or_below_low():
    b = Buffer(capacity=4, high_mark=2, low_mark=0)
    b.offer(1)
    b.offer(2)
    assert b.is_slow() is True
    assert b.take_batch(1) == [1]  # size 1 > low mark 0
    assert b.is_slow() is True


def test_validation():
    for args in ((4, 3, 3), (4, 5, 1), (4, 3, -1), (2, 3, 1)):
        with pytest.raises(ValueError, match="marks must satisfy 0 <= low_mark < high_mark <= capacity"):
            Buffer(*args)
    b = Buffer(4, 3, 1)
    for bad in (0, -1):
        with pytest.raises(ValueError, match="max_items must be positive"):
            b.take_batch(bad)
