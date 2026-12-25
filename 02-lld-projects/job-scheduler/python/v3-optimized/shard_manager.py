"""ShardManager for job-scheduler (v3-optimized)."""

from typing import Dict, List, Sequence
import zlib


class ShardManager:
    """Partitions job IDs deterministically across virtual shards and worker nodes."""

    def __init__(self, num_shards: int = 16) -> None:
        if num_shards <= 0:
            raise ValueError("num_shards must be positive")
        self.num_shards = num_shards

    def shard_for(self, job_id: str) -> int:
        if not job_id:
            raise ValueError("job_id must be non-empty")
        digest = zlib.crc32(job_id.encode("utf-8")) & 0xFFFFFFFF
        return digest % self.num_shards

    def assign_shards(self, nodes: Sequence[str]) -> Dict[str, List[int]]:
        if not nodes:
            raise ValueError("nodes must be non-empty")
        sorted_nodes = sorted(nodes)
        assignments: Dict[str, List[int]] = {node: [] for node in sorted_nodes}
        for shard_id in range(self.num_shards):
            node = sorted_nodes[shard_id % len(sorted_nodes)]
            assignments[node].append(shard_id)
        return assignments

    def owner_for(self, job_id: str, nodes: Sequence[str]) -> str:
        if not nodes:
            raise ValueError("nodes must be non-empty")
        sorted_nodes = sorted(nodes)
        shard_id = self.shard_for(job_id)
        return sorted_nodes[shard_id % len(sorted_nodes)]

    def describe(self) -> str:
        return f"ShardManager:num_shards={self.num_shards}"
