"""Tests for the v3-advanced paged cursor iterator."""
import pytest
from pathlib import Path
import importlib.util

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


cursor_v3 = load_module("cursor_v3", "python/v3-advanced/paged_cursor_iterator.py")


def make_fetcher(data, calls):
    def fetcher(cursor, page_size):
        calls.append(cursor)
        start = int(cursor) if cursor else 0
        if start >= len(data):
            return cursor_v3.Page([], None)
        end = min(start + page_size, len(data))
        next_c = str(end) if end < len(data) else None
        return cursor_v3.Page(data[start:end], next_c)
    return fetcher


def test_streams_all_items_across_pages():
    data = ["Item-%d" % i for i in range(7)]
    calls = []
    stream = cursor_v3.PagedCursorIterator(make_fetcher(data, calls), page_size=3)
    assert list(stream) == data
    # 7 items at page size 3 means 3 fetches: 3 + 3 + 1.
    assert calls == [None, "3", "6"]


def test_fetching_is_lazy():
    data = ["a", "b", "c", "d"]
    calls = []
    stream = cursor_v3.PagedCursorIterator(make_fetcher(data, calls), page_size=2)
    assert calls == []
    assert next(stream) == "a"
    assert next(stream) == "b"
    assert len(calls) == 1
    assert next(stream) == "c"
    assert len(calls) == 2


def test_empty_source_yields_nothing():
    calls = []
    stream = cursor_v3.PagedCursorIterator(make_fetcher([], calls), page_size=5)
    assert list(stream) == []
    assert len(calls) == 1


def test_non_positive_page_size_rejected():
    with pytest.raises(ValueError):
        cursor_v3.PagedCursorIterator(make_fetcher([], []), page_size=0)
