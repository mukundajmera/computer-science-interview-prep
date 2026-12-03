import os
import sys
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


it_v1 = load_module("it_v1", "python/v1-basic/iterator_demo.py")


def test_book_iteration():
    collection = it_v1.BookCollection()
    collection.add_book("Book A")
    collection.add_book("Book B")

    items = list(collection)
    assert items == ["Book A", "Book B"]


def test_reverse_iterator():
    collection = it_v1.BookCollection()
    collection.add_book("Alpha")
    collection.add_book("Beta")
    collection.add_book("Gamma")

    reverse_items = list(collection.reverse_iterator())
    assert reverse_items == ["Gamma", "Beta", "Alpha"]


def test_filtered_books_generator():
    collection = it_v1.BookCollection()
    collection.add_book("Design Patterns in Java")
    collection.add_book("Clean Architecture")
    collection.add_book("Patterns of Enterprise Software")

    filtered = list(it_v1.filtered_books(collection, "patterns"))
    assert len(filtered) == 2
    assert "Design Patterns in Java" in filtered
    assert "Patterns of Enterprise Software" in filtered
