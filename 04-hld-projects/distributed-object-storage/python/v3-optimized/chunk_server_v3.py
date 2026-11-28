"""v3 ChunkServer: no chunk-server changes over v2.

v2's self-describing container frames, checksum-verified reads and index
rebuild already answer the storage-node concerns the docs name, so v3
reuses the implementation as-is. The v3 optimizations live in
object_storage_service_v3.py (erasure coding, data-path quorum, prefix
index).
"""

from chunk_server_v2 import ChunkServerV2


class ChunkServerV3(ChunkServerV2):
    """v3: identical behavior to v2 (inherited)."""

    pass
