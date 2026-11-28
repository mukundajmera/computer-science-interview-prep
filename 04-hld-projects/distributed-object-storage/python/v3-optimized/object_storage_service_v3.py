"""v3-optimized distributed object storage simulator.

Builds on v2-extended (throttled repair, self-describing container frames,
version retention GC - all preserved) with the three optimizations the
project docs name:

1. Erasure-coded storage class EC(2+1) (PITFALLS #3, cost of 3x
   replication at 100PB scale): each object is striped into two data
   fragments plus one XOR parity fragment, one fragment per chunk server,
   giving single-fragment-loss tolerance at 1.5x storage overhead instead
   of 3x. New puts default to EC(2+1); REPLICATION stays available and
   multipart parts keep v2's replicated path (each part is small and
   short-lived). Parity is private to one object version, so retention GC
   never leaves deleted bytes reconstructable from another object's
   parity. Fragment placement uses md5 (stable across processes), never
   Python's salted hash().
2. Data-path write/read quorum (FOLLOW-UPS #2, strict consistency): a put
   fails closed unless at least 2 of 3 fragment writes acknowledge, and
   the metadata record commits only after that quorum, so a client
   reading immediately after overwriting always sees the latest version.
   A read reconstructs the object from any 2 checksum-verified fragments
   and read-repairs the missing third. A put that commits with only 2 of 3
   fragments acknowledged (a server down or a write error) is a degraded
   stripe: it increments service.degraded_writes, is reported by
   repair_pass, and heals to full redundancy on the next repair_pass.
3. Trie prefix index (FOLLOW-UPS #1, rapid bucket listings): a per-bucket
   trie serves list_objects(prefix=...) without scanning the whole
   metadata map. EVERY metadata-creating or hiding path feeds it -
   put_object, complete_multipart_upload (add) and delete_object
   (discard) - so the result set is exactly v2's metadata scan, in
   lexicographic order (deterministic). rebuild_prefix_index() re-derives
   it from the metadata store if it is ever suspected stale.
"""
import hashlib
import uuid
from typing import Any, Dict, List, Optional, Tuple

from chunk_server_v3 import ChunkServerV3
from object_storage_service_v2 import (
    ObjectMetadata,
    ObjectStorageServiceV2,
)

EC_2_1 = "EC_2_1"
REPLICATION = "REPLICATION"
WRITE_QUORUM = 2  # of 3 fragments


def _xor_padded(a: bytes, b: bytes) -> bytes:
    """XOR two byte strings, zero-padding the shorter one."""
    if len(a) < len(b):
        a = a + b"\x00" * (len(b) - len(a))
    elif len(b) < len(a):
        b = b + b"\x00" * (len(a) - len(b))
    return bytes(x ^ y for x, y in zip(a, b))


class ObjectMetadataV3(ObjectMetadata):
    """v2 metadata plus the storage class that wrote this version."""

    def __init__(self, obj_key: str, version_id: str, is_delete_marker: bool = False,
                 storage_class: str = REPLICATION):
        super().__init__(obj_key, version_id, is_delete_marker)
        self.storage_class = storage_class


class _TrieNode:
    __slots__ = ("children", "terminal")

    def __init__(self):
        self.children: Dict[str, "_TrieNode"] = {}
        self.terminal = False


class PrefixIndex:
    """Per-bucket trie of object keys (FOLLOW-UPS #1): prefix listings
    walk only the matching subtree instead of scanning every key."""

    def __init__(self):
        self._roots: Dict[str, _TrieNode] = {}

    def add(self, bucket: str, key: str) -> None:
        node = self._roots.setdefault(bucket, _TrieNode())
        for ch in key:
            node = node.children.setdefault(ch, _TrieNode())
        node.terminal = True

    def discard(self, bucket: str, key: str) -> None:
        root = self._roots.get(bucket)
        if root is None:
            return
        node = root
        for ch in key:
            node = node.children.get(ch)
            if node is None:
                return
        node.terminal = False

    def keys_with_prefix(self, bucket: str, prefix: str) -> List[str]:
        node = self._roots.get(bucket)
        if node is None:
            return []
        for ch in prefix:
            node = node.children.get(ch)
            if node is None:
                return []
        out: List[str] = []
        self._collect(node, prefix, out)
        return out

    def _collect(self, node: _TrieNode, path: str, out: List[str]) -> None:
        if node.terminal:
            out.append(path)
        for ch in sorted(node.children):
            self._collect(node.children[ch], path + ch, out)


class ObjectStorageServiceV3(ObjectStorageServiceV2):
    """v3-optimized object storage (see module header). Same public API as
    v2, plus storage_class on put_object and the prefix_index collaborator."""

    def __init__(self, data_dir: str, retention_keep_latest: Optional[int] = None,
                 default_storage_class: str = EC_2_1):
        super().__init__(data_dir, retention_keep_latest)
        # Same data dirs and container files as the v2 servers super()
        # created; v3 servers rebuild the same index from disk.
        self.chunk_servers: List[ChunkServerV3] = [
            ChunkServerV3(data_dir, "server_0"),
            ChunkServerV3(data_dir, "server_1"),
            ChunkServerV3(data_dir, "server_2"),
        ]
        self.default_storage_class = default_storage_class
        self.prefix_index = PrefixIndex()
        # Stripes committed without full 3-of-3 acknowledgment (server down
        # or write error). Reported by repair_pass; never silent.
        self.degraded_writes = 0

    # --- v3 item 1+2: erasure-coded write/read with data-path quorum ---

    @staticmethod
    def _placement_base(family_id: str, server_count: int) -> int:
        """Stable routing: md5, never Python's process-salted hash()."""
        digest = hashlib.md5(family_id.encode("utf-8")).digest()
        return int.from_bytes(digest[:4], "big") % server_count

    def _ec_family_id(self, bucket_name: str, obj_key: str, version_id: str) -> str:
        return f"{bucket_name}_{obj_key}_{version_id}"

    def _ec_fragment_ids(self, family_id: str) -> List[str]:
        return [family_id + "#d0", family_id + "#d1", family_id + "#p0"]

    def _ec_fragment_servers(self, family_id: str) -> List[ChunkServerV3]:
        base = self._placement_base(family_id, len(self.chunk_servers))
        return [self.chunk_servers[(base + i) % len(self.chunk_servers)] for i in range(3)]

    def _write_ec_object(self, bucket_name: str, obj_key: str, version_id: str,
                         data: bytes) -> List[str]:
        family_id = self._ec_family_id(bucket_name, obj_key, version_id)
        half = (len(data) + 1) // 2
        fragments = [data[:half], data[half:], _xor_padded(data[:half], data[half:])]
        fragment_ids = self._ec_fragment_ids(family_id)
        servers = self._ec_fragment_servers(family_id)
        acks = 0
        for i, fragment_id in enumerate(fragment_ids):
            server = servers[i]
            if server.is_down:
                continue
            try:
                server.write_chunk(fragment_id, fragments[i])
                acks += 1
            except ValueError as e:
                if "already exists" in str(e):
                    acks += 1
        if WRITE_QUORUM <= acks < len(fragment_ids):
            # Degraded stripe: committed without full acknowledgment. The
            # missing fragment heals on the next repair_pass.
            self.degraded_writes += 1
        if acks < WRITE_QUORUM:
            # Fail closed: no metadata commit, so no version ever points at
            # an unreadable stripe. Any orphaned fragment is not active and
            # the next compaction reclaims it.
            raise RuntimeError(
                f"Write quorum not reached for {obj_key}: {acks}/{WRITE_QUORUM} fragments acknowledged")
        return fragment_ids

    def _read_ec_object(self, metadata: ObjectMetadataV3) -> bytes:
        fragment_ids = metadata.chunks
        family_id = fragment_ids[0][:-3]  # strip "#d0"
        servers = self._ec_fragment_servers(family_id)
        size = metadata.size
        half = (size + 1) // 2

        fragments: Dict[int, bytes] = {}
        for i, fragment_id in enumerate(fragment_ids):
            server = servers[i]
            if server.is_down:
                continue
            try:
                fragments[i] = server.read_chunk(fragment_id)
            except (KeyError, ValueError):
                continue
        if len(fragments) < WRITE_QUORUM:
            raise RuntimeError(
                f"Data loss: only {len(fragments)}/3 fragments of {metadata.obj_key} readable")

        if 0 in fragments and 1 in fragments:
            data = fragments[0] + fragments[1]
        elif 0 not in fragments:
            data = _xor_padded(fragments[1], fragments[2])[:half] + fragments[1]
        else:  # 1 not in fragments
            data = fragments[0] + _xor_padded(fragments[0], fragments[2])[:size - half]

        # Read repair: restore the missing fragment on its home server.
        if len(fragments) == 2:
            missing = ({0, 1, 2} - set(fragments)).pop()
            server = servers[missing]
            if not server.is_down:
                if missing == 0:
                    payload = _xor_padded(fragments[1], fragments[2])[:half]
                elif missing == 1:
                    payload = _xor_padded(fragments[0], fragments[2])[:size - half]
                else:
                    payload = _xor_padded(fragments[0], fragments[1])
                server.repair_chunk(fragment_ids[missing], payload)
        return data

    # --- public API (v2 protocol + storage class + prefix index) ---

    def put_object(self, bucket_name: str, obj_key: str, data: bytes,
                   storage_class: Optional[str] = None) -> str:
        sc = storage_class or self.default_storage_class
        version_id = str(uuid.uuid4())
        if sc == EC_2_1:
            chunks = self._write_ec_object(bucket_name, obj_key, version_id, data)
        else:
            chunk_id = f"{bucket_name}_{obj_key}_{version_id}_0"
            self._write_chunk_replicas(chunk_id, data)
            chunks = [chunk_id]
        metadata = ObjectMetadataV3(obj_key, version_id, storage_class=sc)
        metadata.chunks = chunks
        metadata.size = len(data)
        # Metadata commits only after the data-path quorum: strict
        # read-after-overwrite (FOLLOW-UPS #2).
        self.metadata_store.put_object_metadata(bucket_name, obj_key, metadata)
        self.prefix_index.add(bucket_name, obj_key)
        return version_id

    def get_object(self, bucket_name: str, obj_key: str,
                   version_id: Optional[str] = None) -> Optional[bytes]:
        metadata = self.metadata_store.get_object_metadata(bucket_name, obj_key, version_id)
        if not metadata or metadata.is_delete_marker:
            return None
        if getattr(metadata, "storage_class", REPLICATION) == EC_2_1:
            return self._read_ec_object(metadata)
        return self._read_replicated_object(metadata)

    def _read_replicated_object(self, metadata: ObjectMetadata) -> bytes:
        """v2's read loop, unchanged, for replicated versions and parts."""
        data = bytearray()
        for chunk_id in metadata.chunks:
            replicas = self._get_replicas(chunk_id)
            chunk_data = None
            for replica in replicas:
                if replica.is_down:
                    continue
                try:
                    chunk_data = replica.read_chunk(chunk_id)
                    break
                except (KeyError, ValueError):
                    continue
            if chunk_data is None:
                raise RuntimeError(f"Data loss: Chunk {chunk_id} unavailable or corrupt on all replicas")
            data.extend(chunk_data)
            for replica in replicas:
                if replica.is_down:
                    continue
                try:
                    replica.read_chunk(chunk_id)
                except (KeyError, ValueError):
                    replica.repair_chunk(chunk_id, chunk_data)
        return bytes(data)

    def delete_object(self, bucket_name: str, obj_key: str) -> str:
        version_id = super().delete_object(bucket_name, obj_key)
        # The trailing delete marker hides the key from listings.
        self.prefix_index.discard(bucket_name, obj_key)
        return version_id

    def complete_multipart_upload(self, upload_id: str) -> str:
        # v2 writes the final metadata directly, bypassing put_object, so
        # the trie must be fed here too or the object never lists.
        with self.lock:
            upload_info = self.multipart_uploads.get(upload_id)
            if upload_info is None:
                raise ValueError("Invalid upload ID")
            bucket_name = upload_info["bucket"]
            obj_key = upload_info["key"]
        version_id = super().complete_multipart_upload(upload_id)
        self.prefix_index.add(bucket_name, obj_key)
        return version_id

    def rebuild_prefix_index(self) -> None:
        """Re-derives the trie from the metadata store (it is a derived
        structure, never a second source of truth)."""
        self.prefix_index = PrefixIndex()
        for bucket_name in self.metadata_store.list_buckets():
            for obj_key in self.metadata_store.list_objects(bucket_name):
                self.prefix_index.add(bucket_name, obj_key)

    def list_objects(self, bucket_name: str, prefix: str = "") -> List[str]:
        """Served from the trie prefix index (FOLLOW-UPS #1). Same result
        set as v2, in lexicographic order."""
        if bucket_name not in self.metadata_store.list_buckets():
            raise ValueError(f"Bucket {bucket_name} does not exist")
        return self.prefix_index.keys_with_prefix(bucket_name, prefix)

    # --- repair (v2 sweep, dispatching per storage class) ---

    def _active_versions(self) -> List[ObjectMetadata]:
        with self.metadata_store.lock:
            return [v for bucket_objs in self.metadata_store.objects.values()
                    for versions in bucket_objs.values()
                    for v in versions if not v.is_delete_marker]

    def repair_pass(self, byte_budget: Optional[int] = None) -> Dict[str, Any]:
        """One throttled rebuild sweep. Replicated chunks follow v2's
        re-replication; EC fragments are reconstructed from their two
        siblings onto the fragment's home server. A stripe missing two
        fragments is unrecoverable and reported, never half-repaired."""
        repaired: List[str] = []
        unrecoverable: List[str] = []
        spent = 0

        def over_budget(nbytes: int) -> bool:
            return byte_budget is not None and spent + nbytes > byte_budget

        stop = False
        for version in self._active_versions():
            if stop:
                break
            if getattr(version, "storage_class", REPLICATION) == EC_2_1:
                family_id = version.chunks[0][:-3]
                servers = self._ec_fragment_servers(family_id)
                for i, fragment_id in enumerate(version.chunks):
                    server = servers[i]
                    if server.is_down or server.has_chunk(fragment_id):
                        continue
                    siblings = {}
                    for j, other_id in enumerate(version.chunks):
                        if j == i:
                            continue
                        try:
                            siblings[j] = servers[j].read_chunk(other_id)
                        except (KeyError, ValueError, RuntimeError):
                            pass
                    if len(siblings) < 2:
                        unrecoverable.append(fragment_id)
                        continue
                    half = (version.size + 1) // 2
                    if i == 0:
                        payload = _xor_padded(siblings[1], siblings[2])[:half]
                    elif i == 1:
                        payload = _xor_padded(siblings[0], siblings[2])[:version.size - half]
                    else:
                        payload = _xor_padded(siblings[0], siblings[1])
                    if over_budget(len(payload)):
                        stop = True
                        break
                    server.repair_chunk(fragment_id, payload)
                    spent += len(payload)
                    repaired.append(fragment_id)
            else:
                for chunk_id in version.chunks:
                    replicas = self._get_replicas(chunk_id)
                    holders = [r for r in replicas if not r.is_down and r.has_chunk(chunk_id)]
                    missing = [r for r in replicas if not r.is_down and not r.has_chunk(chunk_id)]
                    if not holders or not missing:
                        continue
                    data = holders[0].read_chunk(chunk_id)
                    if over_budget(len(data)):
                        stop = True
                        break
                    missing[0].repair_chunk(chunk_id, data)
                    spent += len(data)
                    repaired.append(chunk_id)
                if stop:
                    break
        return {"repaired": repaired, "bytes_written": spent,
                "unrecoverable": unrecoverable,
                "degraded_writes": self.degraded_writes}
