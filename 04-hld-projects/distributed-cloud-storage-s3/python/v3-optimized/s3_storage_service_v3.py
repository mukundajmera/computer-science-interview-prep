"""v3-optimized S3 storage service.

Builds on v2-extended (chunks-before-metadata, integrity + scrubber,
multipart TTL) with the three optimizations the project docs name:

1. Hot-partition key salting (FOLLOW-UPS #1): object metadata lives in a
   PartitionedMetadataStore. Every logical key is salted with a short md5
   prefix and routed to one of N partitions by the md5 digest, so
   sequential keys (logs/2023-10-24/0001, 0002, ...) spread across
   partitions instead of hot-spotting one. Per-partition write counters
   make the distribution observable via partition_stats().
2. Cross-region replication (FOLLOW-UPS #4): every committed object write
   or whole-object delete appends a ReplicationEvent to the service's
   replication log (the message-queue stand-in). A ReplicationWorker drains
   the log and applies each event to a replica service asynchronously. A
   failed event is retried on the next drain (requeued at the back, so a
   bad event never blocks healthy ones) and dead-lettered after
   max_attempts, with a dead-letter list and counter on the worker. The
   replica service is created with emit_replication_events=False so
   replication does not cascade. Scope: writes and whole-object delete
   markers replicate; VERSIONED deletes (delete_object with a version_id)
   do not, because the replica assigns its own version ids. The worker is
   a single-consumer contract: one worker per source log; producers may
   append from any thread (the log is lock-guarded).
3. Erasure-coded chunk store (PITFALLS #3): ErasureCodedChunkStore groups
   every k=4 data chunks into a parity group and stores m=2 pairwise-XOR
   parity chunks (one per pair), 1.5x storage overhead instead of the
   replica scheme's 2x. Any single lost or corrupted chunk per pair is
   reconstructed from its pair-mate and parity, both on GET (self-heal)
   and in scrub(). Documented limitation: losing BOTH chunks of the same
   pair is unrecoverable (the parity covers exactly one loss per pair).
   Freed chunks are tombstoned: they are never reconstructed by GET or
   scrub, and their pair's parity is rewritten from the surviving member
   so deleted bytes are unrecoverable (retention-safe delete).
"""

import hashlib
import uuid
from collections.abc import MutableMapping
from threading import Lock
from typing import Dict, List, Optional

from s3_storage_service_v2 import (  # noqa: F401  (re-exported)
    DEFAULT_CHUNK_SIZE,
    Bucket,
    ChunkIntegrityError,
    ChunkRecord,
    ChunkStore,
    InjectedWriteError,
    ObjectMetadata,
    S3StorageService as S3StorageServiceV2,
)


class PartitionedMetadataStore(MutableMapping):
    """Dict-like metadata store that salts keys and routes them to one of
    N partitions by md5 digest. Presents the exact mapping interface the
    service's Bucket.objects expects (logical key -> list of versions);
    callers never see the salted internal keys.

    Per-partition write counters count metadata writes (each __setitem__),
    the signal FOLLOW-UPS #1 asks about: sequential keys must spread their
    writes across partitions instead of hammering one tablet.
    """

    def __init__(self, num_partitions: int = 8):
        if num_partitions < 1:
            raise ValueError("num_partitions must be positive")
        self.num_partitions = num_partitions
        self._partitions: List[Dict[str, List[ObjectMetadata]]] = [
            {} for _ in range(num_partitions)
        ]
        self._write_counts = [0] * num_partitions
        self._len = 0

    @staticmethod
    def _digest(key: str) -> str:
        return hashlib.md5(key.encode("utf-8")).hexdigest()

    def _partition(self, key: str) -> int:
        # First 4 bytes of the md5 digest as an unsigned big-endian int,
        # mod N; identical to the Java implementation's routing.
        return int(self._digest(key)[:8], 16) % self.num_partitions

    def _salted(self, key: str) -> str:
        # 6-hex-char salt prefix + "-" + the logical key; stable and
        # reversible via split("-", 1).
        return self._digest(key)[:6] + "-" + key

    def __getitem__(self, key: str) -> List[ObjectMetadata]:
        return self._partitions[self._partition(key)][self._salted(key)]

    def __setitem__(self, key: str, value: List[ObjectMetadata]) -> None:
        partition = self._partition(key)
        salted = self._salted(key)
        if salted not in self._partitions[partition]:
            self._len += 1
        self._partitions[partition][salted] = value
        self._write_counts[partition] += 1

    def __delitem__(self, key: str) -> None:
        partition = self._partition(key)
        del self._partitions[partition][self._salted(key)]
        self._len -= 1

    def __iter__(self):
        for partition in self._partitions:
            for salted in partition:
                yield salted.split("-", 1)[1]

    def __len__(self) -> int:
        return self._len

    def partition_stats(self) -> List[dict]:
        """Per-partition write counts and live key counts."""
        return [
            {
                "partition": i,
                "writes": self._write_counts[i],
                "keys": len(self._partitions[i]),
            }
            for i in range(self.num_partitions)
        ]


class ReplicationEvent:
    """One committed mutation, queued for cross-region replication.
    op is "put" (object write) or "delete" (whole-object delete marker)."""

    def __init__(self, bucket_name: str, key: str, version_id: Optional[str],
                 data: bytes, etag: Optional[str], op: str = "put"):
        if op not in ("put", "delete"):
            raise ValueError("op must be 'put' or 'delete'")
        self.bucket_name = bucket_name
        self.key = key
        self.version_id = version_id
        self.data = data
        self.etag = etag
        self.op = op
        self.attempts = 0  # worker-side retry counter


class ReplicationWorker:
    """Drains a source service's replication log into a replica service.

    Each event is independent: a failing event is requeued at the back of
    the log (no head-of-line blocking of healthy events) and retried on
    later drains; after max_attempts it moves to the worker's dead_letters
    list (counted on events_dead_lettered) instead of stalling the region
    forever. Events pop under the source's replication lock, so events
    appended concurrently during a drain are never lost. Single-consumer
    contract: run ONE worker per source log.
    """

    def __init__(self, source: "S3StorageService", replica: "S3StorageService",
                 max_attempts: int = 3):
        if max_attempts < 1:
            raise ValueError("max_attempts must be positive")
        self.source = source
        self.replica = replica
        self.max_attempts = max_attempts
        self.events_applied = 0
        self.events_dead_lettered = 0
        self.dead_letters: List[ReplicationEvent] = []

    def drain(self) -> int:
        """One pass over the log: each event queued at pass start is tried
        at most once (events appended during the pass wait for the next
        one); returns how many applied."""
        applied = 0
        with self.source._replication_lock:
            pending = len(self.source.replication_log)
        for _ in range(pending):
            with self.source._replication_lock:
                if not self.source.replication_log:
                    break
                event = self.source.replication_log.pop(0)
            try:
                self._apply(event)
                applied += 1
            except Exception:
                event.attempts += 1
                if event.attempts >= self.max_attempts:
                    self.dead_letters.append(event)
                    self.events_dead_lettered += 1
                else:
                    with self.source._replication_lock:
                        self.source.replication_log.append(event)
        self.events_applied += applied
        return applied

    def _apply(self, event: ReplicationEvent) -> None:
        if event.bucket_name not in self.replica.buckets:
            self.replica.create_bucket(event.bucket_name)
        if event.op == "delete":
            self.replica.delete_object(event.bucket_name, event.key)
        else:
            self.replica.put_object_internal(
                event.bucket_name, event.key, event.data, event.etag)


class ErasureCodedChunkStore(ChunkStore):
    """Chunk store with k=4 data chunks per parity group and m=2
    pairwise-XOR parity chunks: parity chunk P0 covers data chunks 0-1 of
    a group, P1 covers chunks 2-3. Storage overhead is (k+m)/k = 1.5x
    versus the v2 replica scheme's 2x, and per-chunk replicas are NOT
    kept (record.replica is None).

    Reconstruction: any single lost or corrupted chunk is rebuilt from
    its pair-mate and the pair's parity chunk, on GET (self-healing read)
    and in scrub(). Limitation (documented in the module header): losing
    BOTH chunks of the same pair is unrecoverable - the parity covers
    exactly one loss per pair.
    """

    def __init__(self, group_size: int = 4):
        super().__init__()
        if group_size < 2 or group_size % 2 != 0:
            raise ValueError("group_size must be an even number >= 2")
        self.group_size = group_size
        self.parities_per_group = 2
        # group index -> ordered data chunk ids
        self._group_members: Dict[int, List[str]] = {}
        # data chunk id -> group index
        self._group_of: Dict[str, int] = {}
        # (group, pair) -> parity chunk id
        self._parity_ids: Dict[tuple, str] = {}
        # parity chunk id -> (group, pair, len_of_first, len_of_second)
        self._parity_info: Dict[str, tuple] = {}
        self._data_write_index = 0
        # Freed (deleted) chunk ids: never reconstructed, and their pair's
        # parity is rewritten from the survivor so the deleted bytes are
        # unrecoverable (retention-safe delete).
        self._freed: set = set()
        self.scrub_unrecoverable = 0

    def put(self, data: bytes) -> str:
        chunk_id = super().put(data)
        # Erasure coding replaces the per-chunk replica with parity.
        self.chunks[chunk_id].replica = None

        index = self._data_write_index
        self._data_write_index += 1
        group = index // self.group_size
        position = index % self.group_size
        self._group_of[chunk_id] = group
        self._group_members.setdefault(group, []).append(chunk_id)

        # The pair's parity is (re)written eagerly as each chunk arrives:
        # a lone first member gets a full copy as its parity, replaced by
        # the real XOR when its pair-mate lands, so every chunk is always
        # covered. (A permanently unpaired trailing chunk therefore costs
        # 2x; full groups converge to 1.5x.)
        pair = position // 2
        members = self._group_members[group]
        pair_members = members[pair * 2:pair * 2 + 2]
        old_parity_id = self._parity_ids.pop((group, pair), None)
        if old_parity_id is not None:
            self.chunks.pop(old_parity_id, None)
            self._parity_info.pop(old_parity_id, None)
        self._write_pair_parity(group, pair, pair_members)
        return chunk_id

    def _write_pair_parity(self, group: int, pair: int, pair_members: List[str]) -> None:
        first = self.chunks[pair_members[0]].data
        second = self.chunks[pair_members[1]].data if len(pair_members) == 2 else b""
        parity_data = _xor_padded(first, second)
        parity_id = str(uuid.uuid4())
        record = ChunkRecord(parity_id, parity_data)
        record.replica = None
        self.chunks[parity_id] = record
        self._parity_ids[(group, pair)] = parity_id
        self._parity_info[parity_id] = (group, pair, len(first), len(second))

    def get(self, chunk_id: str) -> bytes:
        if chunk_id in self._freed:
            raise ValueError("Chunk not found: " + chunk_id)
        record = self.chunks.get(chunk_id)
        if record is not None and record.primary_ok():
            return record.data
        if chunk_id not in self._group_of:
            # Parity chunk or unknown id: no read path should hit this.
            if record is None:
                raise ValueError("Chunk not found: " + chunk_id)
            raise ChunkIntegrityError("checksum mismatch on chunk " + chunk_id)
        return self._reconstruct(chunk_id)

    def _reconstruct(self, chunk_id: str) -> bytes:
        """Rebuild one lost/corrupted data chunk from its pair-mate and
        the pair's parity chunk, then re-store it (self-heal)."""
        group = self._group_of[chunk_id]
        members = self._group_members[group]
        position = members.index(chunk_id)
        pair = position // 2
        pair_members = members[pair * 2:pair * 2 + 2]
        parity_id = self._parity_ids.get((group, pair))
        parity = self.chunks.get(parity_id) if parity_id else None

        if parity is None or not parity.primary_ok():
            raise ChunkIntegrityError(
                "unrecoverable: chunk " + chunk_id +
                " lost together with its parity (documented 2-loss limitation)")

        _, _, len_first, len_second = self._parity_info[parity_id]
        if len(pair_members) == 1:
            # Trailing singleton: the parity IS a copy of the chunk.
            data = parity.data[:len_first]
        else:
            sibling_id = pair_members[1] if position % 2 == 0 else pair_members[0]
            sibling = self.chunks.get(sibling_id) if sibling_id != chunk_id else None
            sibling_slot_len = len_second if position % 2 == 0 else len_first
            target_len = len_first if position % 2 == 0 else len_second
            if sibling is not None and sibling.primary_ok():
                data = _xor_padded(sibling.data, parity.data)[:target_len]
            elif sibling_slot_len == 0:
                # The sibling was FREED: its slot contributes nothing and
                # the parity was rewritten as a straight copy of the
                # survivor, so the surviving chunk still reconstructs.
                data = parity.data[:target_len]
            else:
                raise ChunkIntegrityError(
                    "unrecoverable: chunk " + chunk_id +
                    " lost together with its parity pair-mate (documented 2-loss limitation)")

        record = ChunkRecord(chunk_id, data)
        record.replica = None
        self.chunks[chunk_id] = record
        return record.data

    def lose(self, chunk_id: str) -> None:
        """Test hook: total loss of a chunk (node gone, not just bitrot)."""
        self.chunks.pop(chunk_id, None)

    def corrupt(self, chunk_id: str) -> None:
        # Bitrot hits the primary; there is no replica to fall back on,
        # only parity reconstruction.
        super().corrupt(chunk_id)

    def scrub(self) -> int:
        """Repair every corrupted or lost data chunk via parity.
        Returns repairs made; unrecoverable chunks (both of a pair lost)
        are counted on scrub_unrecoverable and left alone."""
        repaired = 0
        self.scrub_unrecoverable = 0
        for chunk_id, group in list(self._group_of.items()):
            record = self.chunks.get(chunk_id)
            if record is not None and record.primary_ok():
                continue
            try:
                self._reconstruct(chunk_id)
                repaired += 1
            except ChunkIntegrityError:
                self.scrub_unrecoverable += 1
        # Regenerate parities whose source data is healthy (surviving
        # members only, never freed bytes).
        for (group, pair), parity_id in list(self._parity_ids.items()):
            parity = self.chunks.get(parity_id)
            if parity is not None and parity.primary_ok():
                continue
            members = self._group_members[group][pair * 2:pair * 2 + 2]
            alive = [m for m in members if m not in self._freed]
            if not alive or not all(
                self.chunks.get(m) is not None and self.chunks[m].primary_ok()
                for m in alive
            ):
                continue
            self.chunks.pop(parity_id, None)
            if len(alive) == 2:
                self._write_pair_parity(group, pair, members)
            else:
                self._rewrite_singleton_parity(group, pair, members, alive[0])
        return repaired

    def _rewrite_singleton_parity(self, group: int, pair: int,
                                  members: List[str], survivor_id: str) -> None:
        """Parity for a pair reduced to one member: a straight copy of the
        survivor, with the freed slot's length zeroed."""
        survivor = self.chunks[survivor_id].data
        parity_id = str(uuid.uuid4())
        record = ChunkRecord(parity_id, bytes(survivor))
        record.replica = None
        self.chunks[parity_id] = record
        self._parity_ids[(group, pair)] = parity_id
        survivor_first = members.index(survivor_id) % 2 == 0
        self._parity_info[parity_id] = (
            group, pair,
            len(survivor) if survivor_first else 0,
            0 if survivor_first else len(survivor))

    def free(self, chunk_ids: List[str]) -> int:
        freed = 0
        affected_pairs = set()
        for chunk_id in chunk_ids:
            record = self.chunks.pop(chunk_id, None)
            if record is not None:
                freed += len(record.data)
            group = self._group_of.pop(chunk_id, None)
            if group is not None:
                # Tombstone: scrub/get must never resurrect a freed chunk.
                self._freed.add(chunk_id)
                members = self._group_members[group]
                affected_pairs.add((group, members.index(chunk_id) // 2))

        # Rewrite each affected pair's parity from its surviving member
        # only, so the freed bytes no longer feed any parity (retention);
        # drop the parity entirely when no member survives.
        for group, pair in affected_pairs:
            members = self._group_members[group][pair * 2:pair * 2 + 2]
            alive = [m for m in members
                     if m not in self._freed and m in self.chunks]
            parity_id = self._parity_ids.pop((group, pair), None)
            if parity_id is not None:
                record = self.chunks.pop(parity_id, None)
                self._parity_info.pop(parity_id, None)
                if record is not None:
                    freed += len(record.data)
            if len(alive) == 1:
                self._rewrite_singleton_parity(group, pair, members, alive[0])

        # A group whose members are all freed drops its bookkeeping.
        for group in list(self._group_members.keys()):
            if all(m in self._freed for m in self._group_members[group]):
                del self._group_members[group]
        return freed

    def storage_overhead(self) -> float:
        """Total stored bytes (data + parity) over data bytes: 1.5 for a
        full group, versus 2.0 for the replica scheme."""
        data_bytes = sum(
            len(self.chunks[cid].data)
            for cid in self._group_of
            if cid in self.chunks
        )
        total_bytes = sum(len(record.data) for record in self.chunks.values())
        if data_bytes == 0:
            return 0.0
        return total_bytes / data_bytes


def _xor_padded(a: bytes, b: bytes) -> bytes:
    """XOR two byte strings, zero-padding the shorter to the longer."""
    length = max(len(a), len(b))
    a = a.ljust(length, b"\x00")
    b = b.ljust(length, b"\x00")
    return bytes(x ^ y for x, y in zip(a, b))


class S3StorageService(S3StorageServiceV2):
    """v3-optimized S3 storage service (see module header).

    Same public API as v2; metadata lives in a PartitionedMetadataStore,
    committed writes append ReplicationEvents, and the default chunk
    store is erasure-coded. A replica service is constructed with
    emit_replication_events=False so replication does not cascade.
    """

    def __init__(self, chunk_store: Optional[ChunkStore] = None,
                 chunk_size: int = DEFAULT_CHUNK_SIZE,
                 metadata_partitions: int = 8,
                 emit_replication_events: bool = True):
        if metadata_partitions < 1:
            raise ValueError("metadata_partitions must be positive")
        super().__init__(
            chunk_store=chunk_store if chunk_store is not None else ErasureCodedChunkStore(),
            chunk_size=chunk_size,
        )
        self.metadata_partitions = metadata_partitions
        self.replication_log: List[ReplicationEvent] = []
        self._replication_lock = Lock()
        self.emit_replication_events = emit_replication_events

    def create_bucket(self, bucket_name: str) -> None:
        if bucket_name not in self.buckets:
            bucket = Bucket(bucket_name)
            bucket.objects = PartitionedMetadataStore(self.metadata_partitions)
            self.buckets[bucket_name] = bucket

    def _commit_object(self, bucket_name: str, key: str, data: bytes,
                       etag: Optional[str]) -> str:
        version_id = super()._commit_object(bucket_name, key, data, etag)
        # CRR: the event is emitted only after metadata commits, so a
        # failed PUT (no metadata) never reaches the replica either.
        self._emit_replication_event(
            ReplicationEvent(bucket_name, key, version_id, bytes(data), etag))
        return version_id

    def delete_object(self, bucket_name: str, key: str, version_id: Optional[str] = None) -> str:
        result = super().delete_object(bucket_name, key, version_id)
        if version_id is None:
            # Whole-object delete markers replicate. VERSIONED deletes do
            # not: the replica assigns its own version ids, so a source
            # version id means nothing there (documented scope).
            self._emit_replication_event(
                ReplicationEvent(bucket_name, key, result, b"", None, op="delete"))
        return result

    def _emit_replication_event(self, event: ReplicationEvent) -> None:
        if self.emit_replication_events:
            with self._replication_lock:
                self.replication_log.append(event)

    def partition_stats(self, bucket_name: str) -> List[dict]:
        """Per-partition write/key distribution for a bucket's metadata."""
        return self.buckets[bucket_name].objects.partition_stats()
