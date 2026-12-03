import importlib.util
import threading
from pathlib import Path

import pytest

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


single_v3 = load_module("singleton_metaclass_v3", "python/v3-advanced/singleton.py")


class _Probe(metaclass=single_v3.SingletonMeta):
    def __init__(self, value: int = 0) -> None:
        self.value = value


class _OtherProbe(metaclass=single_v3.SingletonMeta):
    pass


class _ChildProbe(_Probe):
    pass


@pytest.fixture(autouse=True)
def clean_registry():
    saved = dict(single_v3.SingletonMeta._instances)
    for cls in (_Probe, _OtherProbe, _ChildProbe):
        single_v3.SingletonMeta._instances.pop(cls, None)
    yield
    single_v3.SingletonMeta._instances.clear()
    single_v3.SingletonMeta._instances.update(saved)


def test_metaclass_returns_same_instance_and_ignores_later_arguments():
    first = _Probe(5)
    second = _Probe(99)
    assert first is second
    assert second.value == 5


def test_each_class_gets_its_own_instance():
    assert _Probe() is not _OtherProbe()
    assert type(_OtherProbe()) is _OtherProbe


def test_subclass_is_a_separate_singleton():
    parent = _Probe(1)
    child = _ChildProbe(2)
    assert child is not parent
    assert child.value == 2
    assert _ChildProbe() is child


def test_threads_all_receive_one_metaclass_instance():
    results = []

    def grab():
        results.append(_Probe(7))

    threads = [threading.Thread(target=grab) for _ in range(8)]
    for t in threads:
        t.start()
    for t in threads:
        t.join()
    assert all(r is results[0] for r in results)


def test_logger_level_filters_messages(capsys):
    logger = single_v3.Logger("tests")
    logger.set_level("warning")
    logger.info("hidden")
    logger.warning("shown")
    out = capsys.readouterr().out
    assert "hidden" not in out
    assert "[WARNING]" in out and "shown" in out


def test_database_pool_reuses_released_connection_and_enforces_limit():
    pool = single_v3.DatabasePool(2)
    c1 = pool.get_connection()
    c2 = pool.get_connection()
    assert c1 != c2
    with pytest.raises(RuntimeError, match="No connections available"):
        pool.get_connection()
    pool.release_connection(c1)
    assert pool.get_connection() == c1


def test_decorator_singleton_returns_same_cache_and_supports_ops():
    cache_a = single_v3.CacheManager()
    cache_b = single_v3.CacheManager()
    assert cache_a is cache_b
    cache_a.set("k", "v")
    assert cache_b.get("k") == "v"
    cache_b.delete("k")
    assert cache_a.get("k", "gone") == "gone"
    cache_a.set("x", 1)
    cache_a.clear()
    assert cache_a.get("x") is None
