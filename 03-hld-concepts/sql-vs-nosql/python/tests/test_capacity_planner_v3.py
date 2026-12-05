import importlib.util
import os

import pytest

_HERE = os.path.dirname(os.path.abspath(__file__))
_PATH = os.path.join(_HERE, "..", "v3-optimized", "capacity_planner.py")
_SPEC = importlib.util.spec_from_file_location("capacity_planner_v3", _PATH)
v3 = importlib.util.module_from_spec(_SPEC)
_SPEC.loader.exec_module(v3)
Load, NodeLimits, Plan, plan_relational = v3.Load, v3.NodeLimits, v3.Plan, v3.plan_relational

# Defaults at 70 percent headroom: usable reads 7000, writes 1400, storage 1400 GB.


def test_defaults():
    limits = NodeLimits()
    assert (limits.reads_per_sec, limits.writes_per_sec, limits.storage_gb) == (10000, 2000, 2000)


def test_small_load_fits_one_node():
    assert plan_relational(Load(10, 10, 10)) == Plan(1, 0, "single relational node")
    assert plan_relational(Load(0, 0, 0)) == Plan(1, 0, "single relational node")


def test_reads_boundary_is_usable_reads_not_raw_limit():
    assert plan_relational(Load(7000, 0, 0)).read_replicas_per_shard == 0
    assert plan_relational(Load(7001, 0, 0)).read_replicas_per_shard == 1
    assert plan_relational(Load(14000, 0, 0)).read_replicas_per_shard == 1
    assert plan_relational(Load(14001, 0, 0)).read_replicas_per_shard == 2
    p = plan_relational(Load(7001, 0, 0))
    assert p == Plan(1, 1, "single primary with read replicas")


def test_reads_alone_never_force_a_shard():
    p = plan_relational(Load(50000, 500, 300))
    assert p == Plan(1, 7, "single primary with read replicas")


def test_writes_boundary_sets_shards():
    assert plan_relational(Load(0, 1400, 0)).shards == 1
    assert plan_relational(Load(0, 1401, 0)).shards == 2
    assert plan_relational(Load(0, 2800, 0)).shards == 2
    assert plan_relational(Load(0, 2801, 0)).shards == 3
    p = plan_relational(Load(1000, 5000, 100))
    assert p == Plan(4, 0, "sharded relational or move to a partitioned NoSQL store")


def test_data_boundary_sets_shards():
    assert plan_relational(Load(0, 0, 1400)).shards == 1
    assert plan_relational(Load(0, 0, 1401)).shards == 2
    assert plan_relational(Load(0, 0, 4200)).shards == 3


def test_shards_is_the_larger_of_writes_and_data():
    assert plan_relational(Load(0, 2801, 1401)).shards == 3
    assert plan_relational(Load(0, 1401, 4201)).shards == 4


def test_reads_are_split_across_shards_before_sizing_replicas():
    # 2 shards (writes 2000 > 1400), 20000 reads: 10000 per shard, usable 7000 -> 2 nodes -> 1 replica.
    assert plan_relational(Load(20000, 2000, 0)) == Plan(
        2, 1, "sharded relational or move to a partitioned NoSQL store")
    # 28000 reads over 2 shards is 14000 each -> 2 nodes -> 1 replica; 28002 -> 14001 each -> 3 nodes -> 2.
    assert plan_relational(Load(28000, 2000, 0)).read_replicas_per_shard == 1
    assert plan_relational(Load(28002, 2000, 0)).read_replicas_per_shard == 2


def test_headroom_and_custom_limits():
    p = plan_relational(Load(100, 100, 100), NodeLimits(100, 100, 100), headroom_percent=50)
    assert p == Plan(2, 0, "sharded relational or move to a partitioned NoSQL store")
    p = plan_relational(Load(100, 50, 50), NodeLimits(100, 100, 100), headroom_percent=100)
    assert p == Plan(1, 0, "single relational node")
    # Integer percent math rounds down: 100 * 29 // 100 is 29, never 28 from float noise.
    assert plan_relational(Load(0, 29, 0), NodeLimits(100, 100, 100), headroom_percent=29).shards == 1
    assert plan_relational(Load(0, 30, 0), NodeLimits(100, 100, 100), headroom_percent=29).shards == 2


def test_validation():
    with pytest.raises(ValueError, match="headroom_percent must be in 1..100"):
        plan_relational(Load(1, 1, 1), headroom_percent=0)
    with pytest.raises(ValueError, match="headroom_percent must be in 1..100"):
        plan_relational(Load(1, 1, 1), headroom_percent=101)
    with pytest.raises(ValueError, match="load values must not be negative"):
        plan_relational(Load(-1, 0, 0))
    with pytest.raises(ValueError, match="load values must not be negative"):
        plan_relational(Load(0, -1, 0))
    with pytest.raises(ValueError, match="load values must not be negative"):
        plan_relational(Load(0, 0, -1))
    with pytest.raises(ValueError, match="no usable capacity"):
        plan_relational(Load(1, 1, 1), NodeLimits(1, 1, 1), headroom_percent=50)


def test_usable_capacity_of_exactly_one_is_allowed():
    p = plan_relational(Load(3, 1, 1), NodeLimits(1, 1, 1), headroom_percent=100)
    assert p == Plan(1, 2, "single primary with read replicas")
    p = plan_relational(Load(1, 2, 1), NodeLimits(1, 1, 1), headroom_percent=100)
    assert p.shards == 2


def test_headroom_of_one_percent_is_allowed():
    p = plan_relational(Load(0, 1, 1), NodeLimits(100, 100, 100), headroom_percent=1)
    assert p == Plan(1, 0, "single relational node")
    assert plan_relational(Load(0, 2, 0), NodeLimits(100, 100, 100), headroom_percent=1).shards == 2


def test_write_and_storage_limits_are_not_swapped():
    limits = NodeLimits(10000, 100, 1000)
    assert plan_relational(Load(0, 0, 500), limits, headroom_percent=100).shards == 1
    assert plan_relational(Load(0, 500, 0), limits, headroom_percent=100).shards == 5


@pytest.mark.parametrize("limits", [(1, 100, 100), (100, 1, 100), (100, 100, 1)])
def test_any_single_zero_usable_limit_is_rejected(limits):
    with pytest.raises(ValueError, match="node limits leave no usable capacity"):
        plan_relational(Load(1, 1, 1), NodeLimits(*limits), headroom_percent=50)
