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

def test_every_delta_of_delta_tier_round_trips():
    # Tier mapping (encoder windows): 9-bit (100, -100, 200),
    # 12-bit (-300, 500, -500), 32-bit (3000, -3000, 100000, -100000).
    # No nonzero dod lands in the 7-bit window (-63..64); dod 0 uses the
    # 1-bit fast path and is covered by test_equal_deltas_round_trip.
    for d in (100, -100, 200, -300, 500, -500, 3000, -3000, 100000, -100000):
        c = GorillaCompressor()
        for t in (1000, 1015, 1030 + d):
            c.add_timestamp(t)
        res = GorillaDecompressor(c.writer.bits).read_timestamp(3)
        assert res == [1000, 1015, 1030 + d], "dod %d" % d
