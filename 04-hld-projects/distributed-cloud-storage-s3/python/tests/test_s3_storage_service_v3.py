import unittest
import time
import os
import sys

# Load v1 (parity checks), v2 (the base the v3 modules import) and v3
# modules; distinctive _v3 module names avoid same-process import
# collisions with the v1/v2 flat imports.
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "v1-basic")))
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "v2-extended")))
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "v3-optimized")))

from s3_storage_service import S3StorageService as V1StorageService
from multipart_upload_manager import MultipartUploadManager as V1MultipartManager
from s3_storage_service_v3 import (
    S3StorageService, ChunkStore, ChunkIntegrityError, InjectedWriteError,
    PartitionedMetadataStore, ErasureCodedChunkStore, ReplicationWorker,
)
from multipart_upload_manager_v3 import MultipartUploadManager, CompletedPart


class FakeClock:
    def __init__(self, start: float = 1_000_000.0):
        self.now = start

    def __call__(self) -> float:
        return self.now

    def advance(self, seconds: float):
        self.now += seconds


class TestV1Parity(unittest.TestCase):
    """v1 behavior must keep working on the v1 classes (regression guard)."""

    def setUp(self):
        self.s3_service = V1StorageService()
        self.mp_manager = V1MultipartManager(self.s3_service)

    def test_v1_bucket_and_object_roundtrip(self):
        self.s3_service.create_bucket("parity-bucket")
        version_id = self.s3_service.put_object("parity-bucket", "a.txt", b"hello")
        self.assertEqual(self.s3_service.get_object("parity-bucket", "a.txt", version_id), b"hello")


class TestS3StorageServiceV3Parity(unittest.TestCase):
    """Every v2 guarantee must hold on the v3 service. The plain
    replica-based ChunkStore is injected here so these tests pin v2
    behavior exactly; the erasure-coded store has its own test class."""

    def setUp(self):
        self.chunk_store = ChunkStore()
        self.s3_service = S3StorageService(self.chunk_store)
        self.mp_manager = MultipartUploadManager(self.s3_service)

    # --- Parity tests: v3 must keep every v1/v2 guarantee ---

    def test_bucket_operations(self):
        bucket = "test-bucket"
        self.s3_service.create_bucket(bucket)

        key = "test.txt"
        data = b"Hello, S3!"

        version_id = self.s3_service.put_object(bucket, key, data)
        self.assertIsNotNone(version_id)

        retrieved = self.s3_service.get_object(bucket, key, version_id)
        self.assertEqual(retrieved, data)

        self.s3_service.delete_bucket(bucket)
        with self.assertRaises(ValueError):
            self.s3_service.get_object(bucket, key, version_id)

    def test_byte_range_request(self):
        bucket = "range-bucket"
        self.s3_service.create_bucket(bucket)

        key = "data.bin"
        data = bytes([0, 1, 2, 3, 4, 5, 6, 7, 8, 9])

        version_id = self.s3_service.put_object(bucket, key, data)

        retrieved = self.s3_service.get_object_with_range(bucket, key, version_id, 2, 5)
        self.assertEqual(retrieved, bytes([2, 3, 4, 5]))

        retrieved_end = self.s3_service.get_object_with_range(bucket, key, version_id, 7, -1)
        self.assertEqual(retrieved_end, bytes([7, 8, 9]))

        with self.assertRaises(ValueError):
            self.s3_service.get_object_with_range(bucket, key, version_id, 10, 12)

        with self.assertRaises(ValueError):
            self.s3_service.get_object_with_range(bucket, key, version_id, 5, 2)

    def test_soft_delete_and_versions(self):
        bucket = "version-bucket"
        self.s3_service.create_bucket(bucket)

        key = "doc.txt"
        data1 = b"V1"
        data2 = b"V2"

        v1 = self.s3_service.put_object(bucket, key, data1)
        v2 = self.s3_service.put_object(bucket, key, data2)

        self.assertEqual(self.s3_service.get_object(bucket, key, v1), data1)
        self.assertEqual(self.s3_service.get_object(bucket, key, v2), data2)
        self.assertEqual(self.s3_service.get_object(bucket, key, None), data2)

        self.s3_service.delete_object(bucket, key)

        with self.assertRaises(ValueError):
            self.s3_service.get_object(bucket, key, None)

        self.assertEqual(self.s3_service.get_object(bucket, key, v1), data1)

    def test_versioned_deletes(self):
        bucket = "delete-version-bucket"
        self.s3_service.create_bucket(bucket)

        key = "file.txt"
        data1 = b"V1"
        data2 = b"V2"

        v1 = self.s3_service.put_object(bucket, key, data1)
        v2 = self.s3_service.put_object(bucket, key, data2)

        self.s3_service.delete_object(bucket, key, v1)

        with self.assertRaises(ValueError):
            self.s3_service.get_object(bucket, key, v1)

        self.assertEqual(self.s3_service.get_object(bucket, key, v2), data2)

    def test_multipart_upload(self):
        bucket = "mp-bucket"
        self.s3_service.create_bucket(bucket)
        key = "large.bin"

        upload_id = self.mp_manager.initiate_multipart_upload(bucket, key)

        part1 = b"Part 1 Data "
        part2 = b"Part 2 Data"

        etag1 = self.mp_manager.upload_part(upload_id, 1, part1)
        etag2 = self.mp_manager.upload_part(upload_id, 2, part2)

        composite_etag = self.mp_manager.complete_multipart_upload(upload_id, [
            CompletedPart(1, etag1),
            CompletedPart(2, etag2)
        ])
        self.assertTrue(composite_etag.endswith("-2"))

        with self.assertRaises(ValueError):
            self.mp_manager.complete_multipart_upload(upload_id, [
                CompletedPart(1, etag1),
                CompletedPart(2, etag2)
            ])

        combined = self.s3_service.get_object(bucket, key, None)
        self.assertEqual(combined, b"Part 1 Data Part 2 Data")

        upload_id2 = self.mp_manager.initiate_multipart_upload(bucket, "other.bin")
        etag2_1 = self.mp_manager.upload_part(upload_id2, 1, part1)
        etag2_2 = self.mp_manager.upload_part(upload_id2, 2, part2)

        with self.assertRaises(ValueError):
            self.mp_manager.complete_multipart_upload(upload_id2, [
                CompletedPart(2, etag2_2),
                CompletedPart(1, etag2_1)
            ])

        with self.assertRaises(ValueError):
            self.mp_manager.complete_multipart_upload(upload_id2, [
                CompletedPart(1, etag2_1),
                CompletedPart(1, etag2_1)
            ])

        with self.assertRaises(ValueError):
            self.mp_manager.complete_multipart_upload(upload_id2, [
                CompletedPart(3, "fake-etag")
            ])

        with self.assertRaises(ValueError):
            self.mp_manager.complete_multipart_upload(upload_id2, [
                CompletedPart(1, "bad-etag")
            ])

        self.mp_manager.abort_multipart_upload(upload_id2)

        with self.assertRaises(ValueError):
            self.mp_manager.abort_multipart_upload(upload_id2)

        with self.assertRaises(ValueError):
            self.s3_service.get_object(bucket, "other.bin", None)

    def test_presigned_url(self):
        bucket = "auth-bucket"
        key = "private.png"

        now = int(time.time() * 1000)
        expiry = now + 3600_000

        url = self.s3_service.generate_presigned_url(bucket, key, "GET", expiry)
        self.assertIn(f"expires={expiry}", url)

        self.assertFalse(self.s3_service.verify_presigned_url(url, "GET", expiry + 1000))
        self.assertFalse(self.s3_service.verify_presigned_url(url, "PUT", now))

        tampered_url = url.replace(f"expires={expiry}", f"expires={expiry + 10000}")
        self.assertFalse(self.s3_service.verify_presigned_url(tampered_url, "GET", now))

        tampered_path_url = url.replace("private.png", "public.png")
        self.assertFalse(self.s3_service.verify_presigned_url(tampered_path_url, "GET", now))

        self.assertTrue(self.s3_service.verify_presigned_url(url, "GET", now))
        self.assertFalse(self.s3_service.verify_presigned_url(url, "GET", now))  # Replay attack

    # --- v2 item 1: data chunks before metadata, with failure injection ---

    def test_failed_chunk_write_commits_no_metadata(self):
        bucket = "fail-bucket"
        self.s3_service.create_bucket(bucket)
        data = b"0123456789ABCDEF0123456789ABCDEF"  # 2 chunks at 16-byte chunk size

        self.chunk_store.inject_write_failures(1)  # second chunk write fails
        with self.assertRaises(InjectedWriteError):
            self.s3_service.put_object(bucket, "obj.bin", data)

        # No dangling pointer: the object is invisible through every read path.
        with self.assertRaises(ValueError):
            self.s3_service.get_object(bucket, "obj.bin", None)

    def test_failed_chunk_write_leaves_tracked_orphans(self):
        bucket = "orphan-bucket"
        self.s3_service.create_bucket(bucket)
        data = b"0123456789ABCDEF0123456789ABCDEF"  # 2 chunks

        self.chunk_store.inject_write_failures(1, skip=1)  # first chunk lands, second fails
        with self.assertRaises(InjectedWriteError):
            self.s3_service.put_object(bucket, "obj.bin", data)

        # One chunk landed before the failure; it is tracked for GC.
        self.assertEqual(len(self.s3_service.orphan_chunk_ids), 1)
        freed = self.s3_service.collect_orphan_chunks()
        self.assertEqual(freed, 16)
        self.assertEqual(len(self.chunk_store.chunks), 0)

    def test_successful_put_creates_no_orphans(self):
        bucket = "clean-bucket"
        self.s3_service.create_bucket(bucket)
        self.s3_service.put_object(bucket, "obj.bin", b"0123456789ABCDEF0123456789ABCDEF")
        self.assertEqual(self.s3_service.orphan_chunk_ids, [])
        self.assertEqual(self.s3_service.collect_orphan_chunks(), 0)

    def test_object_spans_multiple_chunks(self):
        bucket = "multi-chunk-bucket"
        self.s3_service.create_bucket(bucket)
        data = bytes(range(64))  # 4 chunks at 16 bytes
        version_id = self.s3_service.put_object(bucket, "wide.bin", data)
        self.assertEqual(len(self.s3_service.chunk_ids_for(bucket, "wide.bin", version_id)), 4)
        # Range read across a chunk boundary reassembles correctly.
        self.assertEqual(
            self.s3_service.get_object_with_range(bucket, "wide.bin", version_id, 14, 18),
            bytes([14, 15, 16, 17, 18]))

    # --- v2 item 2: integrity checking and scrubber ---

    def test_corrupted_chunk_raises_integrity_error(self):
        bucket = "bitrot-bucket"
        self.s3_service.create_bucket(bucket)
        self.s3_service.put_object(bucket, "obj.bin", b"0123456789ABCDEF")
        chunk_id = self.s3_service.chunk_ids_for(bucket, "obj.bin")[0]

        self.chunk_store.corrupt(chunk_id)
        with self.assertRaises(ChunkIntegrityError):
            self.s3_service.get_object(bucket, "obj.bin", None)

    def test_scrub_repairs_corrupted_chunk(self):
        bucket = "scrub-bucket"
        self.s3_service.create_bucket(bucket)
        data = b"0123456789ABCDEF"
        self.s3_service.put_object(bucket, "obj.bin", data)
        chunk_id = self.s3_service.chunk_ids_for(bucket, "obj.bin")[0]

        self.chunk_store.corrupt(chunk_id)
        repaired = self.s3_service.scrub()
        self.assertEqual(repaired, 1)
        self.assertEqual(self.s3_service.get_object(bucket, "obj.bin", None), data)

    def test_scrub_on_clean_store_repairs_nothing(self):
        bucket = "healthy-bucket"
        self.s3_service.create_bucket(bucket)
        self.s3_service.put_object(bucket, "obj.bin", b"0123456789ABCDEF0123456789ABCDEF")
        self.assertEqual(self.s3_service.scrub(), 0)

    # --- v2 item 3: multipart lifecycle expiry ---

    def test_expired_upload_is_rejected_and_swept(self):
        clock = FakeClock()
        service = S3StorageService()
        manager = MultipartUploadManager(service, upload_ttl_seconds=60.0, clock=clock)
        service.create_bucket("ttl-bucket")

        upload_id = manager.initiate_multipart_upload("ttl-bucket", "big.bin")
        manager.upload_part(upload_id, 1, b"0123456789ABCDEF")

        clock.advance(61)
        with self.assertRaises(ValueError):
            manager.upload_part(upload_id, 2, b"more data")

        expired_ids, freed = manager.sweep_expired_uploads()
        self.assertEqual(expired_ids, [upload_id])
        self.assertEqual(freed, 16)
        self.assertEqual(manager.uploads, {})

    def test_fresh_upload_survives_sweep(self):
        clock = FakeClock()
        service = S3StorageService()
        manager = MultipartUploadManager(service, upload_ttl_seconds=60.0, clock=clock)
        service.create_bucket("fresh-bucket")

        upload_id = manager.initiate_multipart_upload("fresh-bucket", "big.bin")
        etag = manager.upload_part(upload_id, 1, b"0123456789ABCDEF")

        clock.advance(30)
        expired_ids, freed = manager.sweep_expired_uploads()
        self.assertEqual(expired_ids, [])
        self.assertEqual(freed, 0)
        self.assertIn(upload_id, manager.uploads)

        # And it still completes normally.
        composite = manager.complete_multipart_upload(upload_id, [CompletedPart(1, etag)])
        self.assertTrue(composite.endswith("-1"))

    def test_no_ttl_means_no_expiry(self):
        clock = FakeClock()
        service = S3StorageService()
        manager = MultipartUploadManager(service, clock=clock)  # v1 parity default
        service.create_bucket("no-ttl-bucket")

        upload_id = manager.initiate_multipart_upload("no-ttl-bucket", "big.bin")
        manager.upload_part(upload_id, 1, b"data")
        clock.advance(10_000)
        expired_ids, freed = manager.sweep_expired_uploads()
        self.assertEqual(expired_ids, [])
        self.assertEqual(freed, 0)
        self.assertIn(upload_id, manager.uploads)

    def test_completed_upload_is_not_swept(self):
        clock = FakeClock()
        service = S3StorageService()
        manager = MultipartUploadManager(service, upload_ttl_seconds=60.0, clock=clock)
        service.create_bucket("done-bucket")

        upload_id = manager.initiate_multipart_upload("done-bucket", "big.bin")
        etag = manager.upload_part(upload_id, 1, b"0123456789ABCDEF")
        manager.complete_multipart_upload(upload_id, [CompletedPart(1, etag)])

        clock.advance(3600)
        expired_ids, _ = manager.sweep_expired_uploads()
        self.assertEqual(expired_ids, [])
        # The completed object is still fully readable.
        self.assertEqual(service.get_object("done-bucket", "big.bin", None), b"0123456789ABCDEF")


class TestPartitionedMetadataStore(unittest.TestCase):
    """v3 item 1: hot-partition key salting (FOLLOW-UPS #1)."""

    def test_sequential_keys_spread_across_partitions(self):
        # The FOLLOW-UPS scenario: sequential log keys must not hot-spot
        # a single partition.
        store = PartitionedMetadataStore(8)
        for i in range(64):
            store["logs/2023-10-24/%04d" % i] = []

        stats = store.partition_stats()
        self.assertEqual(len(stats), 8)
        self.assertEqual(sum(s["writes"] for s in stats), 64)
        used = [s for s in stats if s["writes"] > 0]
        self.assertGreaterEqual(len(used), 4)

    def test_same_key_always_routes_to_the_same_partition(self):
        store = PartitionedMetadataStore(8)
        store["k"] = [1]
        store["k"] = [1, 2]  # a metadata rewrite of the same key
        stats = store.partition_stats()
        self.assertEqual(sum(s["writes"] for s in stats), 2)
        used = [s for s in stats if s["writes"] > 0]
        self.assertEqual(len(used), 1)  # both writes hit one partition
        self.assertEqual(store["k"], [1, 2])

    def test_internal_keys_are_salted_but_callers_see_logical_keys(self):
        store = PartitionedMetadataStore(4)
        store["a-b-c"] = ["v"]
        # The stored key carries a 6-hex-char salt prefix.
        internal = next(iter(store._partitions[store._partition("a-b-c")].keys()))
        self.assertTrue(internal.endswith("-a-b-c"))
        self.assertEqual(len(internal) - len("a-b-c"), 7)  # 6 hex + "-"
        # Iteration hands back the logical key, never the salted one.
        self.assertEqual(list(store), ["a-b-c"])
        self.assertEqual(len(store), 1)
        del store["a-b-c"]
        self.assertEqual(len(store), 0)

    def test_service_routes_metadata_through_partitions(self):
        service = S3StorageService(metadata_partitions=8)
        service.create_bucket("p-bucket")
        for i in range(32):
            service.put_object("p-bucket", "seq/%02d" % i, b"x")
        stats = service.partition_stats("p-bucket")
        self.assertEqual(sum(s["writes"] for s in stats), 32)
        self.assertGreaterEqual(len([s for s in stats if s["writes"] > 0]), 4)
        # And every object is still readable through the salted store.
        for i in range(32):
            self.assertEqual(service.get_object("p-bucket", "seq/%02d" % i, None), b"x")

    def test_invalid_partition_count_rejected(self):
        with self.assertRaises(ValueError):
            PartitionedMetadataStore(0)
        with self.assertRaises(ValueError):
            S3StorageService(metadata_partitions=0)


class TestCrossRegionReplication(unittest.TestCase):
    """v3 item 2: write events + replication worker (FOLLOW-UPS #4)."""

    def setUp(self):
        self.source = S3StorageService()
        self.replica = S3StorageService(emit_replication_events=False)
        self.worker = ReplicationWorker(self.source, self.replica)
        self.source.create_bucket("b")

    def test_put_emits_replication_event(self):
        version_id = self.source.put_object("b", "k", b"data")
        self.assertEqual(len(self.source.replication_log), 1)
        event = self.source.replication_log[0]
        self.assertEqual(event.bucket_name, "b")
        self.assertEqual(event.key, "k")
        self.assertEqual(event.version_id, version_id)
        self.assertEqual(event.data, b"data")

    def test_worker_replicates_object_to_replica(self):
        self.source.put_object("b", "k", b"replicated!")
        self.assertEqual(self.worker.drain(), 1)
        self.assertEqual(self.worker.events_applied, 1)
        self.assertEqual(self.source.replication_log, [])
        self.assertEqual(self.replica.get_object("b", "k", None), b"replicated!")

    def test_failed_event_stays_queued_and_retries(self):
        self.source.put_object("b", "k", b"v1")
        self.replica.chunk_store.inject_write_failures(1)
        self.assertEqual(self.worker.drain(), 0)
        self.assertEqual(len(self.source.replication_log), 1)  # not lost

        self.assertEqual(self.worker.drain(), 1)  # retry succeeds
        self.assertEqual(self.replica.get_object("b", "k", None), b"v1")

    def test_replica_does_not_re_emit_events(self):
        self.source.put_object("b", "k", b"no-cascade")
        self.worker.drain()
        self.assertEqual(self.replica.replication_log, [])

    def test_worker_creates_missing_bucket_on_replica(self):
        self.source.create_bucket("new-bucket")
        self.source.put_object("new-bucket", "k", b"x")
        self.assertNotIn("new-bucket", self.replica.buckets)
        self.worker.drain()
        self.assertEqual(self.replica.get_object("new-bucket", "k", None), b"x")

    def test_multipart_completion_replicates(self):
        manager = MultipartUploadManager(self.source)
        upload_id = manager.initiate_multipart_upload("b", "big.bin")
        etag1 = manager.upload_part(upload_id, 1, b"Part 1 Data ")
        etag2 = manager.upload_part(upload_id, 2, b"Part 2 Data")
        manager.complete_multipart_upload(upload_id, [
            CompletedPart(1, etag1),
            CompletedPart(2, etag2),
        ])
        self.assertEqual(self.worker.drain(), 1)
        self.assertEqual(
            self.replica.get_object("b", "big.bin", None), b"Part 1 Data Part 2 Data")

    def test_failing_event_does_not_block_healthy_events(self):
        # No head-of-line blocking: the healthy event behind a failing one
        # still applies in the same drain.
        self.source.put_object("b", "k1", b"0123456789ABCDEF0123456789ABCDEF")
        self.source.put_object("b", "k2", b"ok")
        # k1's SECOND chunk write fails on the replica; k2 is fine.
        self.replica.chunk_store.inject_write_failures(1, skip=1)
        applied = self.worker.drain()
        self.assertEqual(applied, 1)
        self.assertEqual(self.replica.get_object("b", "k2", None), b"ok")
        self.assertEqual(len(self.source.replication_log), 1)  # k1 queued for retry
        self.assertEqual(self.source.replication_log[0].key, "k1")
        self.assertEqual(self.source.replication_log[0].attempts, 1)

    def test_permanent_failure_dead_letters_after_max_attempts(self):
        self.source.put_object("b", "bad", b"0123456789ABCDEF0123456789ABCDEF")
        self.replica.chunk_store.inject_write_failures(99, skip=1)
        self.assertEqual(self.worker.drain(), 0)  # attempt 1
        self.assertEqual(self.worker.drain(), 0)  # attempt 2
        self.assertEqual(self.worker.drain(), 0)  # attempt 3 -> dead letter
        self.assertEqual(self.worker.events_dead_lettered, 1)
        self.assertEqual(len(self.worker.dead_letters), 1)
        self.assertEqual(self.worker.dead_letters[0].key, "bad")
        self.assertEqual(self.source.replication_log, [])
        # The region is not stalled: the next healthy event still applies.
        self.replica.chunk_store.inject_write_failures(0)
        self.source.put_object("b", "good", b"x")
        self.assertEqual(self.worker.drain(), 1)

    def test_delete_replicates_to_replica(self):
        self.source.put_object("b", "k", b"v1")
        self.worker.drain()
        self.assertEqual(self.replica.get_object("b", "k", None), b"v1")

        self.source.delete_object("b", "k")
        self.assertEqual(len(self.source.replication_log), 1)
        self.assertEqual(self.source.replication_log[0].op, "delete")
        self.assertEqual(self.worker.drain(), 1)
        with self.assertRaises(ValueError):
            self.replica.get_object("b", "k", None)

    def test_versioned_delete_is_not_replicated(self):
        # Documented scope: versioned deletes do not replicate, because
        # the replica assigns its own version ids.
        v1 = self.source.put_object("b", "k", b"v1")
        self.source.put_object("b", "k", b"v2")
        self.worker.drain()
        self.source.delete_object("b", "k", v1)
        self.assertEqual(self.source.replication_log, [])  # no event emitted
        # The replica still serves the latest version.
        self.assertEqual(self.replica.get_object("b", "k", None), b"v2")


class TestErasureCodedChunkStore(unittest.TestCase):
    """v3 item 3: k=4 + m=2 pairwise-XOR erasure coding (PITFALLS #3)."""

    def setUp(self):
        self.store = ErasureCodedChunkStore()
        self.service = S3StorageService(self.store)
        self.service.create_bucket("ec-bucket")

    def _put(self, data, key="obj.bin"):
        self.service.put_object("ec-bucket", key, data)
        return self.service.chunk_ids_for("ec-bucket", key)

    def test_full_group_stores_two_parity_chunks_at_1_5x_overhead(self):
        data = bytes(range(64))  # 4 chunks = one full parity group
        self._put(data)
        self.assertEqual(len(self.store.chunks), 6)  # 4 data + 2 parity
        self.assertEqual(self.store.storage_overhead(), 1.5)
        # No per-chunk replicas are kept.
        self.assertTrue(all(r.replica is None for r in self.store.chunks.values()))

    def test_get_roundtrip_reads_through_ec_store(self):
        data = bytes(range(64))
        self._put(data)
        self.assertEqual(self.service.get_object("ec-bucket", "obj.bin", None), data)

    def test_single_chunk_loss_is_reconstructed_on_get(self):
        data = bytes(range(64))
        chunk_ids = self._put(data)
        self.store.lose(chunk_ids[2])  # total loss, not just bitrot
        self.assertNotIn(chunk_ids[2], self.store.chunks)

        # The read self-heals from pair-mate + parity.
        self.assertEqual(self.service.get_object("ec-bucket", "obj.bin", None), data)
        self.assertIn(chunk_ids[2], self.store.chunks)  # re-stored

    def test_scrub_repairs_corrupted_chunk_via_parity(self):
        data = bytes(range(64))
        chunk_ids = self._put(data)
        self.store.corrupt(chunk_ids[0])

        self.assertEqual(self.service.scrub(), 1)
        self.assertEqual(self.store.scrub_unrecoverable, 0)
        self.assertEqual(self.service.get_object("ec-bucket", "obj.bin", None), data)

    def test_scrub_on_clean_store_repairs_nothing(self):
        self._put(bytes(range(64)))
        self.assertEqual(self.service.scrub(), 0)

    def test_same_pair_double_loss_is_unrecoverable(self):
        # Documented limitation: the pairwise parity covers exactly one
        # loss per pair; losing BOTH chunks of a pair loses the data.
        data = bytes(range(64))
        chunk_ids = self._put(data)
        self.store.lose(chunk_ids[0])
        self.store.lose(chunk_ids[1])  # same parity pair

        with self.assertRaises(ChunkIntegrityError):
            self.service.get_object("ec-bucket", "obj.bin", None)
        self.service.scrub()
        self.assertGreaterEqual(self.store.scrub_unrecoverable, 1)

        # The OTHER pair is still fully intact and readable on its own.
        self.assertEqual(self.store.get(chunk_ids[2]), data[32:48])

    def test_different_pair_double_loss_still_recovers(self):
        data = bytes(range(64))
        chunk_ids = self._put(data)
        self.store.lose(chunk_ids[0])  # pair 0
        self.store.lose(chunk_ids[2])  # pair 1
        self.assertEqual(self.service.get_object("ec-bucket", "obj.bin", None), data)

    def test_orphan_gc_frees_parity_chunks_too(self):
        data = b"0123456789ABCDEF0123456789ABCDEF"  # 2 chunks
        self.store.inject_write_failures(1, skip=1)  # first lands, second fails
        with self.assertRaises(InjectedWriteError):
            self.service.put_object("ec-bucket", "obj.bin", data)

        # The orphan chunk is a trailing singleton pair: parity is a copy.
        self.assertEqual(len(self.store.chunks), 2)
        freed = self.service.collect_orphan_chunks()
        self.assertEqual(freed, 32)  # 16 data + 16 parity
        self.assertEqual(len(self.store.chunks), 0)

    def test_invalid_group_size_rejected(self):
        with self.assertRaises(ValueError):
            ErasureCodedChunkStore(3)

    def test_freed_chunk_is_never_resurrected(self):
        # Retention-safe delete: a freed chunk must stay gone through GET
        # and scrub, and its bytes must no longer feed any parity.
        data = bytes(range(64))
        chunk_ids = self._put(data)
        self.store.free([chunk_ids[0]])

        with self.assertRaises(ValueError):
            self.store.get(chunk_ids[0])
        self.assertEqual(self.service.scrub(), 0)  # no "repair" resurrection
        self.assertNotIn(chunk_ids[0], self.store.chunks)
        with self.assertRaises(ValueError):
            self.store.get(chunk_ids[0])

    def test_surviving_pair_member_still_protected_after_free(self):
        data = bytes(range(64))
        chunk_ids = self._put(data)
        self.store.free([chunk_ids[0]])  # pair 0 reduced to chunk 1
        self.store.lose(chunk_ids[1])  # then the survivor is LOST

        # The parity was rewritten as a copy of the survivor at free time,
        # so chunk 1 still reconstructs.
        self.assertEqual(self.store.get(chunk_ids[1]), data[16:32])
        # And the freed chunk is still gone.
        with self.assertRaises(ValueError):
            self.store.get(chunk_ids[0])

    def test_freed_group_drops_all_bookkeeping(self):
        self._put(b"0123456789ABCDEF0123456789ABCDEF")  # 2 chunks, 1 group
        chunk_ids = self.service.chunk_ids_for("ec-bucket", "obj.bin")
        self.store.free(chunk_ids)
        self.assertEqual(len(self.store.chunks), 0)
        self.assertEqual(self.store._group_members, {})
        self.assertEqual(self.store._group_of, {})


if __name__ == '__main__':
    unittest.main()
