import importlib.util
import os

import pytest

_HERE = os.path.dirname(os.path.abspath(__file__))
_PATH = os.path.join(_HERE, "..", "v2-extended", "salted_router.py")
_SPEC = importlib.util.spec_from_file_location("salted_router_v2", _PATH)
v2 = importlib.util.module_from_spec(_SPEC)
_SPEC.loader.exec_module(v2)
SaltedRouter, fnv1a = v2.SaltedRouter, v2.fnv1a


def test_fnv1a_matches_known_values_and_uses_utf8_bytes():
    assert fnv1a("") == 2166136261
    assert fnv1a("a") == 3826002220
    assert fnv1a("b") == 3876335077
    assert fnv1a("\u00e9") == 513665217  # two UTF-8 bytes, c3 a9


def test_cold_key_always_goes_to_its_base_partition():
    r = SaltedRouter(partitions=8, hot_threshold=2, salt_count=3)
    assert [r.route("k") for _ in range(2)] == [2, 2]  # fnv1a("k") % 8 == 2
    assert r.is_hot("k") is False
    assert r.read_partitions("k") == [2]


def test_key_turns_hot_after_the_threshold_and_salts_rotate():
    r = SaltedRouter(partitions=8, hot_threshold=2, salt_count=3)
    # k#0 -> 1, k#1 -> 6, k#2 -> 3, then the rotation repeats.
    assert [r.route("k") for _ in range(6)] == [2, 2, 1, 6, 3, 1]
    assert r.is_hot("k") is True


def test_hot_key_reads_visit_the_base_and_every_salted_partition_sorted():
    r = SaltedRouter(partitions=8, hot_threshold=2, salt_count=3)
    for _ in range(3):
        r.route("k")
    assert r.read_partitions("k") == [1, 2, 3, 6]


def test_read_partitions_have_no_duplicates_when_salts_collide():
    r = SaltedRouter(partitions=3, hot_threshold=2, salt_count=2)
    assert [r.route("k") for _ in range(6)] == [0, 0, 2, 0, 2, 0]
    assert r.read_partitions("k") == [0, 2]


def test_other_keys_are_counted_separately():
    r = SaltedRouter(partitions=8, hot_threshold=2, salt_count=3)
    for _ in range(5):
        r.route("k")
    assert r.is_hot("k") is True
    assert r.is_hot("a") is False
    assert r.route("a") == 4  # fnv1a("a") % 8 == 4
    assert r.read_partitions("a") == [4]


def test_read_partitions_for_an_unseen_key_is_its_base_partition_and_does_not_count_as_a_write():
    r = SaltedRouter(partitions=8, hot_threshold=1, salt_count=2)
    assert r.read_partitions("b") == [5]
    assert r.is_hot("b") is False
    assert r.route("b") == 5
    assert r.is_hot("b") is False


def test_threshold_of_one_makes_the_second_write_salted():
    r = SaltedRouter(partitions=8, hot_threshold=1, salt_count=2)
    assert r.route("k") == 2
    assert r.route("k") == 1  # k#0
    assert r.route("k") == 6  # k#1


def test_validation():
    with pytest.raises(ValueError, match="partitions must be positive"):
        SaltedRouter(0, 1, 2)
    with pytest.raises(ValueError, match="hot_threshold must be positive"):
        SaltedRouter(1, 0, 2)
    with pytest.raises(ValueError, match="salt_count must be at least 2"):
        SaltedRouter(1, 1, 1)
    assert SaltedRouter(1, 1, 2).route("x") == 0


def test_read_partitions_are_sorted_when_set_order_is_not():
    r = SaltedRouter(partitions=100, hot_threshold=1, salt_count=2)
    r.route("k")
    r.route("k")
    assert r.read_partitions("k") == [10, 74, 93]
    r = SaltedRouter(partitions=32, hot_threshold=1, salt_count=3)
    r.route("k")
    r.route("k")
    assert r.read_partitions("k") == [1, 10, 14, 27]
