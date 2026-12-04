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


menu = load_module("menu_v3", "python/v3-advanced/menu.py")


def build_dinner():
    dinner = menu.Menu("Dinner")
    mains = menu.Menu("Mains")
    desserts = menu.Menu("Desserts")
    mains.add(menu.MenuItem("Paneer Bowl", 12.50, vegetarian=True))
    mains.add(menu.MenuItem("Chicken Bowl", 13.75))
    desserts.add(menu.MenuItem("Kulfi", 5.25, vegetarian=True))
    dinner.add(mains)
    dinner.add(desserts)
    return dinner


def test_menu_counts_and_prices_items_across_nested_sections():
    dinner = build_dinner()
    assert dinner.item_count() == 3
    # 12.50 + 13.75 + 5.25
    assert dinner.total_price() == pytest.approx(31.50)


def test_available_items_excludes_sold_out_leaves_in_nested_sections():
    cafe = menu.Menu("Cafe")
    sub = menu.Menu("Bakery")
    cafe.add(menu.MenuItem("Coffee", 3.50, vegetarian=True))
    sub.add(menu.MenuItem("Croissant", 4.25, vegetarian=True, available=False))
    sub.add(menu.MenuItem("Bagel", 2.0))
    cafe.add(sub)
    assert [i.name for i in cafe.available_items()] == ["Coffee", "Bagel"]


def test_sold_out_items_still_count_and_price():
    cafe = menu.Menu("Cafe")
    cafe.add(menu.MenuItem("Croissant", 4.25, available=False))
    assert cafe.item_count() == 1
    assert cafe.total_price() == pytest.approx(4.25)
    assert cafe.available_items() == []


def test_empty_menu_totals_are_zero():
    empty = menu.Menu("Empty")
    assert empty.item_count() == 0
    assert empty.total_price() == 0
    assert empty.available_items() == []


def test_remove_drops_a_section_from_the_totals():
    dinner = build_dinner()
    desserts = menu.Menu("Extra")
    dinner.add(desserts)
    dinner.remove(desserts)
    assert dinner.item_count() == 3


def test_removing_an_unknown_child_raises():
    with pytest.raises(ValueError):
        menu.Menu("m").remove(menu.MenuItem("x", 1.0))


def test_render_shows_nested_counts_and_item_flags():
    cafe = menu.Menu("Cafe")
    cafe.add(menu.MenuItem("Coffee", 3.5, vegetarian=True))
    cafe.add(menu.MenuItem("Pie", 4.0, available=False))
    assert cafe.render().split("\n") == [
        "Cafe (2 items)",
        "  Coffee - $3.50 (vegetarian, available)",
        "  Pie - $4.00 (regular, sold out)",
    ]
