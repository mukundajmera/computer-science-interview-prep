from pathlib import Path
import importlib.util
import pytest

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


tm_v1 = load_module("tm_v1", "python/v1-basic/template_method_demo.py")


def test_csv_processor_execution():
    processor = tm_v1.CSVProcessor()
    assert isinstance(processor, tm_v1.DataProcessor)
    processor.process_data()


def test_json_processor_execution():
    processor = tm_v1.JSONProcessor()
    assert isinstance(processor, tm_v1.DataProcessor)
    processor.process_data()


def test_xml_processor_execution():
    processor = tm_v1.XMLProcessor()
    assert isinstance(processor, tm_v1.DataProcessor)
    processor.process_data()
