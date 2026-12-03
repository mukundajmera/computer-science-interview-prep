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


_load_package("v3-optimized", "dcounter_v3_pkg")
DistributedCounter = importlib.import_module("dcounter_v3_pkg.distributed_counter").DistributedCounter


def test_v3_starts_at_zero_with_no_cells():
    c = DistributedCounter()
    assert c.get() == 0
    assert c.cells is None
    assert c.base == 0


def test_v3_single_thread_uses_the_base_only():
    c = DistributedCounter()
    for _ in range(100):
        c.increment(5)
    assert c.get() == 500
    assert c.base == 500
    assert c.cells is None


def test_v3_contended_base_creates_cells_and_total_is_kept():
    c = DistributedCounter()
    c.base_lock.acquire()
    try:
        c.increment(4)
    finally:
        c.base_lock.release()
    assert c.cells is not None
    assert len(c.cells) == 2
    assert c.base == 0
    assert c.get() == 4


def test_v3_get_adds_base_and_cells():
    c = DistributedCounter()
    c.increment(10)
    c.base_lock.acquire()
    try:
        c.increment(5)
    finally:
        c.base_lock.release()
    assert c.get() == 15


def test_v3_exact_total_after_threads_finish():
    c = DistributedCounter()
    run_threads(16, lambda: [c.increment() for _ in range(3000)])
    assert c.get() == 48000


def test_v3_exact_total_with_amounts():
    c = DistributedCounter()
    run_threads(8, lambda: [c.increment(7) for _ in range(2000)])
    assert c.get() == 8 * 2000 * 7


def test_v3_cell_array_size_stays_a_power_of_two():
    c = DistributedCounter()
    run_threads(16, lambda: [c.increment() for _ in range(3000)])
    if c.cells is not None:
        n = len(c.cells)
        assert n & (n - 1) == 0
    assert c.get() == 48000


def test_v3_negative_amounts_are_accepted():
    # Pinned as current behavior: v3 has no negative check (v2 raises ValueError).
    c = DistributedCounter()
    c.increment(3)
    c.increment(-5)
    assert c.get() == -2


def test_v3_zero_increment_changes_nothing():
    c = DistributedCounter()
    c.increment(0)
    assert c.get() == 0
