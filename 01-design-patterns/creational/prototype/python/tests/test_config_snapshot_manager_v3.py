import importlib.util
from pathlib import Path

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


cfg = load_module("config_snapshot_manager_v3", "python/v3-advanced/config_snapshot_manager.py")


def make_manager():
    return cfg.ConfigurationManager({"env": "staging"}, {"pool": 10})


def test_initial_snapshot_is_version_one_with_empty_history():
    manager = make_manager()
    assert manager.current.version == 1
    assert manager.current.get_property("env") == "staging"
    assert manager.current.get_limit("pool") == 10
    assert manager.history_depth == 0


def test_missing_keys_return_none():
    manager = make_manager()
    assert manager.current.get_property("nope") is None
    assert manager.current.get_limit("nope") is None


def test_commit_bumps_version_and_records_history():
    manager = make_manager()
    result = manager.commit_update(lambda d: d.set_property("env", "prod"))
    assert result is manager.current
    assert manager.current.version == 2
    assert manager.current.get_property("env") == "prod"
    assert manager.history_depth == 1


def test_draft_does_not_mutate_its_source_snapshot():
    snap = cfg.ConfigSnapshot(1, {"a": "1"}, {"n": 1})
    draft = snap.create_draft(2)
    draft.set_property("a", "2")
    draft.set_limit("n", 9)
    assert snap.get_property("a") == "1" and snap.get_limit("n") == 1
    assert draft.version == 2


def test_snapshot_copies_the_input_dicts():
    props = {"a": "1"}
    snap = cfg.ConfigSnapshot(1, props, {})
    props["a"] = "changed"
    assert snap.get_property("a") == "1"


def test_rollback_restores_previous_values_and_runs_out_of_history():
    manager = make_manager()
    manager.commit_update(lambda d: d.set_limit("pool", 99))
    manager.commit_update(lambda d: d.set_limit("pool", 200))
    assert manager.history_depth == 2
    assert manager.rollback() is True
    assert manager.current.get_limit("pool") == 99
    assert manager.rollback() is True
    assert manager.current.get_limit("pool") == 10
    assert manager.current.version == 1
    assert manager.rollback() is False


def test_rollback_with_no_commits_leaves_state_unchanged():
    manager = make_manager()
    before = manager.current
    assert manager.rollback() is False
    assert manager.current is before
