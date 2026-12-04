import sys
import os
import pytest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-compression')))

from gorilla import GorillaCompressor, GorillaDecompressor, CompressedSeries

def test_gorilla_roundtrip():
    c = GorillaCompressor()
    timestamps = [1600000000, 1600000015, 1600000030, 1600000046, 1600000060, 1600000075]
    for t in timestamps:
        c.add_timestamp(t)

    d = GorillaDecompressor(c.writer.bits)
    res = d.read_timestamp(len(timestamps))
    
    assert res == timestamps
    
def test_compressed_series_range_query():
    series = CompressedSeries()
    timestamps = [100, 115, 130, 145, 160]
    for t in timestamps:
        series.add(t)
        
    res = series.range_query(120, 150)
    assert res == [130, 145]

def test_range_query_includes_both_endpoints():
    # Pinned as current behavior: range_query is inclusive on both ends.
    series = CompressedSeries()
    for t in [100, 115, 130, 145, 160]:
        series.add(t)
    assert series.range_query(115, 145) == [115, 130, 145]


def test_range_query_outside_the_data_is_empty():
    # Edge: nothing in range returns an empty list (also empty series).
    series = CompressedSeries()
    for t in [100, 115, 130]:
        series.add(t)
    assert series.range_query(200, 300) == []
    assert CompressedSeries().range_query(0, 1000) == []
