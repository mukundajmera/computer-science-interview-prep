import os
import shutil
import pytest
import importlib.util
import sys

def load_module():
    module_name = f"key_value_store_lsm"
    file_path = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "v2-extended", "key_value_store_lsm.py"))
    
    spec = importlib.util.spec_from_file_location(module_name, file_path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[module_name] = module
    spec.loader.exec_module(module)
    return module

@pytest.fixture
def store_class():
    module = load_module()
    return module.KeyValueStoreLsm

@pytest.fixture
def test_dir():
    d = "test_lsm_data_py_2"
    if os.path.exists(d):
        shutil.rmtree(d)
    os.makedirs(d)
    yield d
    if os.path.exists(d):
        shutil.rmtree(d)

def test_basic_put_get(store_class, test_dir):
    store = store_class(test_dir, 2)
    store.put("key1", "val1")
    assert store.get("key1") == "val1"

def test_update_key(store_class, test_dir):
    store = store_class(test_dir, 2)
    store.put("key1", "val1")
    store.put("key1", "val2")
    assert store.get("key1") == "val2"

def test_flush(store_class, test_dir):
    store = store_class(test_dir, 2)
    store.put("key1", "val1")
    store.put("key2", "val2") # Flush
    store.put("key3", "val3")
    
    assert store.get("key1") == "val1"
    assert store.get("key2") == "val2"
    assert store.get("key3") == "val3"

def test_delete(store_class, test_dir):
    store = store_class(test_dir, 2)
    store.put("key1", "val1")
    store.delete("key1")
    assert store.get("key1") is None

def test_alias_module_persists_flushed_and_unflushed_keys_across_a_reopen(store_class, test_dir):
    # key_value_store_lsm.py is the v2 store under the class name KeyValueStoreLsm (the code of lsm_store.py).
    store = store_class(test_dir, 2)
    store.put("a", "1")
    store.put("b", "2")  # flush
    store.put("c", "3")  # stays in the WAL
    reopened = store_class(test_dir, 2)
    assert (reopened.get("a"), reopened.get("b"), reopened.get("c")) == ("1", "2", "3")
    assert reopened.get("missing") is None


def test_alias_module_delete_hides_a_flushed_value_after_a_reopen(store_class, test_dir):
    store = store_class(test_dir, 2)
    store.put("a", "1")
    store.put("b", "2")  # flush
    store.delete("a")
    reopened = store_class(test_dir, 2)
    assert reopened.get("a") is None
    assert reopened.get("b") == "2"


def test_alias_module_has_no_compaction_and_no_crash_hooks(store_class, test_dir):
    store = store_class(test_dir, 2)
    for i in range(6):
        store.put("k%d" % i, "v")
    assert len([f for f in os.listdir(test_dir) if f.endswith(".sst")]) == 3
    assert not hasattr(store, "flush_crash_point")
