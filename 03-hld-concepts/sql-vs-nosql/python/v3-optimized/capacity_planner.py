"""Size a relational deployment from numbers: replicas for reads, shards for writes and data."""

from dataclasses import dataclass


@dataclass(frozen=True)
class NodeLimits:
    reads_per_sec: int = 10000
    writes_per_sec: int = 2000
    storage_gb: int = 2000


@dataclass(frozen=True)
class Load:
    reads_per_sec: int
    writes_per_sec: int
    data_gb: int


@dataclass(frozen=True)
class Plan:
    shards: int
    read_replicas_per_shard: int
    strategy: str


def _ceil_div(a: int, b: int) -> int:
    return -(-a // b)


def plan_relational(load: Load, limits: NodeLimits = NodeLimits(), headroom_percent: int = 70) -> Plan:
    """Usable capacity is limit * headroom_percent / 100, rounded down. Writes and data need shards, because replicas
    only copy data. Reads are served by replicas, so they never force a shard on their own."""
    if not 0 < headroom_percent <= 100:
        raise ValueError("headroom_percent must be in 1..100")
    for value in (load.reads_per_sec, load.writes_per_sec, load.data_gb):
        if value < 0:
            raise ValueError("load values must not be negative")
    usable_reads = limits.reads_per_sec * headroom_percent // 100
    usable_writes = limits.writes_per_sec * headroom_percent // 100
    usable_gb = limits.storage_gb * headroom_percent // 100
    if min(usable_reads, usable_writes, usable_gb) < 1:
        raise ValueError("node limits leave no usable capacity")
    shards = max(1, _ceil_div(load.writes_per_sec, usable_writes), _ceil_div(load.data_gb, usable_gb))
    reads_per_shard = _ceil_div(load.reads_per_sec, shards)
    replicas = max(0, _ceil_div(reads_per_shard, usable_reads) - 1)
    if shards > 1:
        strategy = "sharded relational or move to a partitioned NoSQL store"
    elif replicas > 0:
        strategy = "single primary with read replicas"
    else:
        strategy = "single relational node"
    return Plan(shards, replicas, strategy)


if __name__ == "__main__":
    print(plan_relational(Load(reads_per_sec=50000, writes_per_sec=500, data_gb=300)))
