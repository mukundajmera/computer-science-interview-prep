import importlib
import os
import sys
import threading
import types

import pytest

_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))


def _load_package(folder, alias):
    """Load a version folder as a uniquely named package so its relative imports work."""
    pkg = types.ModuleType(alias)
    pkg.__path__ = [os.path.join(_ROOT, folder)]
    sys.modules[alias] = pkg
    return pkg


def run_threads(count, body):
    threads = [threading.Thread(target=body) for _ in range(count)]
    for t in threads:
        t.start()
    for t in threads:
        t.join()


_load_package("v2-extended", "dcounter_v2_pkg")
DistributedCounter = importlib.import_module("dcounter_v2_pkg.distributed_counter").DistributedCounter
Counter = importlib.import_module("dcounter_v2_pkg.counter").Counter


def test_v2_starts_at_zero():
    assert DistributedCounter().get() == 0
    assert Counter(1).get() == 0


def test_v2_increment_by_one_and_by_amount():
    c = DistributedCounter()
    c.increment()
    c.increment(41)
    assert c.get() == 42


def test_v2_zero_increment_changes_nothing():
    c = DistributedCounter()
    c.increment(0)
    assert c.get() == 0


def test_v2_negative_increment_is_rejected_and_value_unchanged():
    c = DistributedCounter()
    c.increment(5)
    with pytest.raises(ValueError):
        c.increment(-1)
    assert c.get() == 5


def test_v2_exact_total_after_threads_finish():
    c = DistributedCounter(8)
    run_threads(10, lambda: [c.increment(3) for _ in range(1000)])
    assert c.get() == 30000


def test_v2_single_cell_counter_is_exact_under_threads():
    c = Counter(1)
    run_threads(8, lambda: [c.increment() for _ in range(2000)])
    assert c.get() == 16000


def test_v2_cell_count_is_respected():
    assert len(Counter(7).cells) == 7
    assert len(DistributedCounter().counter.cells) == 4


def test_v2_increment_lands_in_the_cell_of_the_calling_thread():
    c = Counter(4)
    c.increment(6)
    index = threading.get_ident() % 4
    assert c.cells[index].value == 6
    assert sum(cell.value for cell in c.cells) == 6


def test_v2_zero_cells_fails_on_first_increment():
    # Pinned as current behavior: Counter(0) builds, then increment divides by zero.
    c = Counter(0)
    assert c.get() == 0
    with pytest.raises(ZeroDivisionError):
        c.increment()


def test_v2_large_values_do_not_overflow():
    # Pinned as current behavior: Python ints do not wrap, unlike the Java v2 Counter which throws ArithmeticException.
    c = Counter(1)
    c.increment(2 ** 63 - 1)
    c.increment(1)
    assert c.get() == 2 ** 63
