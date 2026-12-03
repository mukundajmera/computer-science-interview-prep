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


single_v2 = load_module("singleton_module_v2", "python/v2-variant/singleton.py")


@pytest.fixture(autouse=True)
def reset_thread_safe_singleton():
    single_v2.ThreadSafeSingleton._instance = None
    yield
    single_v2.ThreadSafeSingleton._instance = None


def test_module_level_config_is_one_shared_object():
    cfg = single_v2.config
    assert isinstance(cfg, single_v2._Configuration)
    cfg.set("v2-test-key", 42)
    assert single_v2.config.get("v2-test-key") == 42


def test_config_get_returns_default_for_missing_key():
    assert single_v2.config.get("v2-missing-key") is None
    assert single_v2.config.get("v2-missing-key", "fallback") == "fallback"


def test_config_debug_flag_toggles():
    cfg = single_v2.config
    original = cfg.is_debug()
    cfg.set_debug(not original)
    assert cfg.is_debug() is (not original)
    cfg.set_debug(original)
    assert cfg.is_debug() is original


def test_load_from_file_records_the_path_without_reading_it():
    single_v2.config.load_from_file("/no/such/file.cfg")
    assert single_v2.config.get("loaded_from") == "/no/such/file.cfg"


def test_each_module_load_creates_its_own_config():
    other = load_module("singleton_module_v2_other", "python/v2-variant/singleton.py")
    assert other.config is not single_v2.config


def test_thread_safe_singleton_returns_same_instance():
    a = single_v2.ThreadSafeSingleton()
    b = single_v2.ThreadSafeSingleton()
    assert a is b
    assert a.data == {}


def test_init_does_not_reset_state_on_later_calls():
    a = single_v2.ThreadSafeSingleton()
    a.data["k"] = "v"
    b = single_v2.ThreadSafeSingleton()
    assert b.data == {"k": "v"}


def test_threads_all_receive_one_instance():
    results = []

    def grab():
        results.append(single_v2.ThreadSafeSingleton())

    threads = [threading.Thread(target=grab) for _ in range(8)]
    for t in threads:
        t.start()
    for t in threads:
        t.join()
    assert len(results) == 8
    assert all(r is results[0] for r in results)
