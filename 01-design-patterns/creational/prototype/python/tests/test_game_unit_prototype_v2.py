import importlib.util
from pathlib import Path

import pytest

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


units = load_module("game_unit_prototype_v2", "python/v2-variant/game_unit_prototype.py")


def test_clone_is_a_separate_object_of_the_same_class():
    mage = units.Mage("Wizard", 70, ["Fireball"])
    clone = mage.clone_unit()
    assert clone is not mage
    assert type(clone) is units.Mage
    assert clone.get_name() == "Wizard" and clone.get_health() == 70


def test_clone_abilities_do_not_share_state_with_the_original():
    warrior = units.Warrior("Knight", 100, ["Cleave"])
    clone = warrior.clone_unit()
    clone.add_ability("Rally")
    assert clone.get_abilities() == ["Cleave", "Rally"]
    assert warrior.get_abilities() == ["Cleave"]


def test_get_abilities_returns_a_copy():
    warrior = units.Warrior("Knight", 100, ["Cleave"])
    warrior.get_abilities().append("Hack")
    assert warrior.get_abilities() == ["Cleave"]


def test_constructor_copies_the_ability_list():
    source = ["Cleave"]
    warrior = units.Warrior("Knight", 100, source)
    source.append("Other")
    assert warrior.get_abilities() == ["Cleave"]


def test_damage_clamps_health_at_zero():
    warrior = units.Warrior("Knight", 30, [])
    warrior.take_damage(10)
    assert warrior.get_health() == 20
    warrior.take_damage(500)
    assert warrior.get_health() == 0


def test_registry_spawns_independent_units_and_tracks_keys():
    registry = units.UnitSpawnerRegistry()
    assert registry.has_prototype("mage") is False
    registry.register("mage", units.Mage("Wizard", 70, ["Fireball"]))
    assert registry.has_prototype("mage") is True
    first = registry.spawn("mage")
    second = registry.spawn("mage")
    first.take_damage(20)
    assert first.get_health() == 50
    assert second.get_health() == 70


def test_spawning_an_unknown_key_raises():
    registry = units.UnitSpawnerRegistry()
    with pytest.raises(ValueError, match="Unknown prototype: ghost"):
        registry.spawn("ghost")
