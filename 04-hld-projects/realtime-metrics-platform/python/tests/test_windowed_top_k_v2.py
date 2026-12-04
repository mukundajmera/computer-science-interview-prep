from __future__ import annotations

import sys
import os
import pytest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-scaled')))

from windowed_top_k_service import WindowedTopKService

class InMemoryWindowedTopKService:
    def __init__(self):
        self.view_counts = {}

    def ingest_view(self, video_id: str, timestamp_ms: int) -> None:
        self.view_counts[video_id] = self.view_counts.get(video_id, 0) + 1

    def top_k(self, window_key: str, k: int) -> list[str]:
        sorted_items = sorted(self.view_counts.items(), key=lambda x: x[1], reverse=True)
        return [item[0] for item in sorted_items][:k]

def test_ingest_and_top_k():
    service = InMemoryWindowedTopKService()
    service.ingest_view("vid1", 1000)
    service.ingest_view("vid1", 1001)
    service.ingest_view("vid2", 1002)
    
    top = service.top_k("window1", 10)
    assert len(top) == 2
    assert top[0] == "vid1"
    assert top[1] == "vid2"

def test_top_k_limit():
    service = InMemoryWindowedTopKService()
    service.ingest_view("vid1", 1000)
    service.ingest_view("vid2", 1001)
    service.ingest_view("vid2", 1002)
    service.ingest_view("vid3", 1003)
    service.ingest_view("vid3", 1004)
    service.ingest_view("vid3", 1005)
    
    top = service.top_k("window1", 2)
    assert len(top) == 2
    assert top[0] == "vid3"
    assert top[1] == "vid2"

def test_empty_top_k():
    service = InMemoryWindowedTopKService()
    top = service.top_k("window1", 5)
    assert len(top) == 0


# --- Contract pins for the real Protocol in v2-scaled -----------------------
# The tests above exercise a fake defined in this file. The tests below pin the
# Protocol that the module actually declares, and check that the fake matches it.

import inspect
from typing import List, get_type_hints


def _protocol_methods(proto):
    return sorted(
        name for name, member in vars(proto).items()
        if callable(member) and not name.startswith("_")
    )


def _param_names(func):
    return list(inspect.signature(func).parameters)


def test_protocol_declares_exactly_ingest_view_and_top_k():
    assert _protocol_methods(WindowedTopKService) == ["ingest_view", "top_k"]


def test_protocol_signatures_pin_parameter_names_types_and_returns():
    ingest = WindowedTopKService.ingest_view
    top_k = WindowedTopKService.top_k
    assert _param_names(ingest) == ["self", "video_id", "timestamp_ms"]
    assert _param_names(top_k) == ["self", "window_key", "k"]
    ingest_hints = get_type_hints(ingest)
    assert ingest_hints == {"video_id": str, "timestamp_ms": int, "return": type(None)}
    assert get_type_hints(top_k) == {"window_key": str, "k": int, "return": List[str]}


def test_fake_in_this_file_matches_the_protocol_parameter_names():
    for name in ("ingest_view", "top_k"):
        assert _param_names(getattr(InMemoryWindowedTopKService, name)) == \
            _param_names(getattr(WindowedTopKService, name)), name


def test_v2_protocol_has_no_region_or_replay_operations():
    # v3 adds partition_key, region and replay_window; v2 must not have them.
    assert not hasattr(WindowedTopKService, "replay_window")
    assert "region" not in _param_names(WindowedTopKService.top_k)


def test_protocol_base_is_kept():
    # Dropping the (Protocol) base would turn this into a plain class.
    assert getattr(WindowedTopKService, "_is_protocol", False) is True


def test_protocol_methods_are_plain_sync_methods_with_no_defaults():
    for name in ['ingest_view', 'top_k']:
        func = getattr(WindowedTopKService, name)
        assert not inspect.iscoroutinefunction(func), name
        for pname, param in inspect.signature(func).parameters.items():
            assert param.kind == inspect.Parameter.POSITIONAL_OR_KEYWORD, (name, pname)
            assert param.default is inspect.Parameter.empty, (name, pname)
        # The in-file fake follows the same shape.
        fake_sig = inspect.signature(getattr(InMemoryWindowedTopKService, name))
        for pname, param in fake_sig.parameters.items():
            assert param.kind == inspect.Parameter.POSITIONAL_OR_KEYWORD, (name, pname)
            assert param.default is inspect.Parameter.empty, (name, pname)
