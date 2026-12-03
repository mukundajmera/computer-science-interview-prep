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


tw = load_module("two_way_adapter_v3", "python/v3-advanced/two_way_adapter.py")


def test_xml_backed_adapter_converts_xml_to_typed_json():
    adapter = tw.TwoWayDataAdapter(xml_source=tw.LegacyXMLDatabase())
    assert adapter.fetch_as_json("user_1") == {"id": 1, "name": "Alice", "email": "alice@test.com"}


def test_json_backed_adapter_converts_json_to_xml():
    adapter = tw.TwoWayDataAdapter(json_source=tw.ModernJSONAPI())
    xml = adapter.fetch_as_xml("product_1")
    assert xml.startswith("<item>") and xml.endswith("</item>")
    assert "<id>1</id>" in xml and "<price>999.99</price>" in xml


def test_xml_to_json_parses_decimals_as_float():
    adapter = tw.TwoWayDataAdapter(xml_source=tw.LegacyXMLDatabase())
    assert adapter._xml_to_json("<x><id>7</id><price>2.5</price></x>") == {"id": 7, "price": 2.5}


def test_missing_records_become_empty_values():
    xml_adapter = tw.TwoWayDataAdapter(xml_source=tw.LegacyXMLDatabase())
    json_adapter = tw.TwoWayDataAdapter(json_source=tw.ModernJSONAPI())
    assert xml_adapter.fetch_as_json("nope") == {}
    assert json_adapter.fetch_as_xml("nope") == "<empty/>"


def test_save_from_json_into_xml_system_is_stored_under_user_key():
    db = tw.LegacyXMLDatabase()
    tw.TwoWayDataAdapter(xml_source=db).save_from_json({"id": 99, "name": "Test"})
    assert "<id>99</id>" in db.fetch_as_xml("user_99")


def test_save_from_xml_into_json_system_parses_fields():
    api = tw.ModernJSONAPI()
    tw.TwoWayDataAdapter(json_source=api).save_from_xml("<u><id>5</id><name>Eve</name></u>")
    assert api.fetch_as_json("item_5") == {"id": 5, "name": "Eve"}


def test_source_of_matching_format_is_used_directly():
    db = tw.LegacyXMLDatabase()
    adapter = tw.TwoWayDataAdapter(xml_source=db)
    assert adapter.fetch_as_xml("user_2") == db.fetch_as_xml("user_2")


def test_context_manager_resets_log_on_entry_and_counts_operations():
    adapter = tw.TwoWayDataAdapter(xml_source=tw.LegacyXMLDatabase())
    adapter.fetch_as_json("user_1")
    assert adapter.transaction_count == 1
    with adapter as inside:
        assert inside is adapter
        assert adapter.transaction_count == 0
        adapter.fetch_as_json("user_1")
        adapter.fetch_as_xml("user_2")
        assert adapter.transaction_count == 2


def test_context_manager_does_not_swallow_exceptions():
    adapter = tw.TwoWayDataAdapter(xml_source=tw.LegacyXMLDatabase())
    with pytest.raises(KeyError):
        with adapter:
            raise KeyError("boom")


def test_adapter_without_any_source_fails_on_fetch():
    with pytest.raises(AttributeError):
        tw.TwoWayDataAdapter().fetch_as_json("x")
