import os
import shutil
import sys
import tempfile

import pytest

# Dynamic path resolution for python tests (mirrors the v1/v2 test files)
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-extended')))
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-optimized')))
from object_storage_service_v3 import (
    EC_2_1,
    REPLICATION,
    ObjectStorageServiceV3,
    PrefixIndex,
    _xor_padded,
)
from chunk_server_v3 import ChunkServerV3


class TestObjectStorageServiceV3Parity:
    """The v1/v2 scenarios re-run against v3 to lock in prior behavior.

    Tests that assume one chunk replicated 3x use the REPLICATION storage
    class explicitly; everything else runs on the EC(2+1) default.
    """

    def setup_method(self):
        self.temp_dir = tempfile.mkdtemp()
        self.service = ObjectStorageServiceV3(self.temp_dir)
        self.bucket = "test-bucket"
        self.service.create_bucket(self.bucket)

    def teardown_method(self):
        shutil.rmtree(self.temp_dir)

    def test_bucket_and_object_crud(self):
        data = b"Hello, Distributed World!"
        self.service.put_object(self.bucket, "test_file.txt", data)
        assert self.service.get_object(self.bucket, "test_file.txt") == data

        self.service.put_object(self.bucket, "test_file2.txt", b"Another file")
        self.service.put_object(self.bucket, "other_file.txt", b"Different prefix")
        files = self.service.list_objects(self.bucket, prefix="test_")
        assert len(files) == 2
        assert "test_file.txt" in files
        assert "test_file2.txt" in files

    def test_object_versioning_and_rollback(self):
        v1_id = self.service.put_object(self.bucket, "versioned.txt", b"Version 1")
        v2_id = self.service.put_object(self.bucket, "versioned.txt", b"Version 2")

        assert self.service.get_object(self.bucket, "versioned.txt") == b"Version 2"
        assert self.service.get_object(self.bucket, "versioned.txt", version_id=v1_id) == b"Version 1"

        self.service.delete_object(self.bucket, "versioned.txt")
        assert self.service.get_object(self.bucket, "versioned.txt") is None
        assert self.service.get_object(self.bucket, "versioned.txt", version_id=v2_id) == b"Version 2"

    def test_multipart_upload_workflow(self):
        upload_id = self.service.initiate_multipart_upload(self.bucket, "large_file.txt")
        part1, part2, part3 = b"Part 1 ", b"Part 2 ", b"Part 3"
        self.service.upload_part(upload_id, 1, part1)
        self.service.upload_part(upload_id, 2, part2)
        self.service.upload_part(upload_id, 3, part3)
        version_id = self.service.complete_multipart_upload(upload_id)
        assert self.service.get_object(self.bucket, "large_file.txt") == part1 + part2 + part3
        # Multipart parts keep v2's replicated path.
        metadata = self.service.metadata_store.get_object_metadata(self.bucket, "large_file.txt")
        assert getattr(metadata, "storage_class", REPLICATION) == REPLICATION

    def test_checksum_validation_and_tamper_detection(self):
        data = b"Important Data"
        self.service.put_object(self.bucket, "secure.txt", data, storage_class=REPLICATION)

        metadata = self.service.metadata_store.get_object_metadata(self.bucket, "secure.txt")
        chunk_id = metadata.chunks[0]
        target_replica = self.service._get_replicas(chunk_id)[0]

        offset, size, _ = target_replica.get_chunk_info(chunk_id)
        with open(target_replica.container_file, "r+b") as f:
            f.seek(offset)
            f.write(b"Corrupted Data")  # same length, corrupt payload

        assert self.service.get_object(self.bucket, "secure.txt") == data
        # Read repair rewrote the corrupted replica.
        assert target_replica.read_chunk(chunk_id) == data

    def test_block_compaction_and_tombstone_clean(self):
        self.service.put_object(self.bucket, "file1.txt", b"File 1")
        self.service.put_object(self.bucket, "file2.txt", b"File 2 V1")
        self.service.put_object(self.bucket, "file2.txt", b"File 2 V2")
        self.service.delete_object(self.bucket, "file1.txt")

        sizes_before = [os.path.getsize(s.container_file) for s in self.service.chunk_servers]

        active_chunks = set()
        metadata = self.service.metadata_store.get_object_metadata(self.bucket, "file2.txt")
        active_chunks.update(metadata.chunks)
        for server in self.service.chunk_servers:
            server.compact(active_chunks)

        sizes_after = [os.path.getsize(s.container_file) for s in self.service.chunk_servers]
        assert sum(sizes_after) < sum(sizes_before)

    # --- v2 improvement #2: self-describing frames + index rebuild ---

    def test_index_rebuild_restores_reads(self):
        self.service.put_object(self.bucket, "a.txt", b"data a")
        self.service.put_object(self.bucket, "b.txt", b"data b")
        server = self.service.chunk_servers[0]
        index_before = dict(server.index)

        server.index.clear()
        recovered = server.rebuild_index_from_container()

        assert recovered == len(index_before)
        assert server.index == index_before
        assert self.service.get_object(self.bucket, "a.txt") == b"data a"

    def test_rebuild_tolerates_truncated_tail(self):
        # REPLICATION: one full-payload chunk per put, matching the v2 scenario.
        self.service.put_object(self.bucket, "a.txt", b"data a", storage_class=REPLICATION)
        server = self.service.chunk_servers[0]
        chunk_id = next(iter(server.index))
        # A torn write leaves trailing garbage after the last full frame.
        with open(server.container_file, "ab") as f:
            f.write(b"CHK1\x00\x00")

        server.index.clear()
        assert server.rebuild_index_from_container() == 1
        assert server.read_chunk(chunk_id) == b"data a"

    # --- v2 improvement #1: throttled repair + failure injection ---

    def test_repair_pass_restores_replicas_after_chunk_loss(self):
        self.service.put_object(self.bucket, "a.txt", b"replicate me", storage_class=REPLICATION)
        chunk_id = self.service.metadata_store.get_object_metadata(self.bucket, "a.txt").chunks[0]
        victim = self.service._get_replicas(chunk_id)[0]
        victim.simulate_chunk_loss(chunk_id)
        assert not victim.has_chunk(chunk_id)

        result = self.service.repair_pass()

        assert result["repaired"] == [chunk_id]
        assert result["bytes_written"] == len(b"replicate me")
        assert victim.has_chunk(chunk_id)
        assert victim.read_chunk(chunk_id) == b"replicate me"

    def test_repair_pass_respects_byte_budget(self):
        self.service.put_object(self.bucket, "a.txt", b"x" * 30, storage_class=REPLICATION)
        chunk_id = self.service.metadata_store.get_object_metadata(self.bucket, "a.txt").chunks[0]
        victim = self.service._get_replicas(chunk_id)[0]
        victim.simulate_chunk_loss(chunk_id)

        result = self.service.repair_pass(byte_budget=29)
        assert result["repaired"] == []
        assert result["bytes_written"] == 0
        assert not victim.has_chunk(chunk_id)

        result = self.service.repair_pass(byte_budget=30)
        assert result["repaired"] == [chunk_id]
        assert victim.has_chunk(chunk_id)

    def test_reads_skip_down_server(self):
        data = b"still readable"
        self.service.put_object(self.bucket, "a.txt", data, storage_class=REPLICATION)
        chunk_id = self.service.metadata_store.get_object_metadata(self.bucket, "a.txt").chunks[0]
        down_server = self.service._get_replicas(chunk_id)[0]
        down_server.set_down(True)

        assert self.service.get_object(self.bucket, "a.txt") == data
        with pytest.raises(RuntimeError):
            down_server.read_chunk(chunk_id)
        down_server.set_down(False)
        assert self.service.get_object(self.bucket, "a.txt") == data

    def test_writes_succeed_with_one_replica_down(self):
        self.service.chunk_servers[0].set_down(True)
        self.service.put_object(self.bucket, "a.txt", b"written during outage",
                                storage_class=REPLICATION)
        self.service.chunk_servers[0].set_down(False)

        assert self.service.get_object(self.bucket, "a.txt") == b"written during outage"
        # The read repaired the replica that missed the write.
        chunk_id = self.service.metadata_store.get_object_metadata(self.bucket, "a.txt").chunks[0]
        assert self.service.chunk_servers[0].has_chunk(chunk_id)

    # --- v2 improvement #3: version retention + garbage collection ---

    def test_version_retention_gc_drops_old_versions(self):
        v1_id = self.service.put_object(self.bucket, "doc.txt", b"draft 1", storage_class=REPLICATION)
        v2_id = self.service.put_object(self.bucket, "doc.txt", b"draft 2", storage_class=REPLICATION)
        self.service.put_object(self.bucket, "doc.txt", b"final", storage_class=REPLICATION)

        sizes_before = sum(os.path.getsize(s.container_file) for s in self.service.chunk_servers)
        pruned = self.service.collect_garbage(keep_latest=1)
        sizes_after = sum(os.path.getsize(s.container_file) for s in self.service.chunk_servers)

        assert len(pruned) == 2  # one chunk per pruned version
        assert self.service.get_object(self.bucket, "doc.txt") == b"final"
        assert self.service.get_object(self.bucket, "doc.txt", version_id=v1_id) is None
        assert self.service.get_object(self.bucket, "doc.txt", version_id=v2_id) is None
        assert sizes_after < sizes_before

    def test_retention_preserves_latest_delete_marker(self):
        self.service.put_object(self.bucket, "doc.txt", b"gone soon")
        self.service.delete_object(self.bucket, "doc.txt")

        self.service.collect_garbage(keep_latest=1)

        assert self.service.get_object(self.bucket, "doc.txt") is None
        assert self.service.list_objects(self.bucket) == []

    def test_versions_kept_without_policy(self):
        v1_id = self.service.put_object(self.bucket, "doc.txt", b"one")
        self.service.put_object(self.bucket, "doc.txt", b"two")

        with pytest.raises(ValueError):
            self.service.collect_garbage()

        assert self.service.get_object(self.bucket, "doc.txt", version_id=v1_id) == b"one"
        assert self.service.get_object(self.bucket, "doc.txt") == b"two"

    def test_configured_retention_policy_applies_by_default(self):
        service = ObjectStorageServiceV3(self.temp_dir, retention_keep_latest=2)
        service.create_bucket("b2")
        first = service.put_object("b2", "k", b"v1")
        second = service.put_object("b2", "k", b"v2")
        service.put_object("b2", "k", b"v3")

        service.collect_garbage()

        assert service.get_object("b2", "k", version_id=first) is None
        assert service.get_object("b2", "k", version_id=second) == b"v2"
        assert service.get_object("b2", "k") == b"v3"


class TestObjectStorageServiceV3:
    """Tests for the three named v3 optimizations."""

    def setup_method(self):
        self.temp_dir = tempfile.mkdtemp()
        self.service = ObjectStorageServiceV3(self.temp_dir)
        self.bucket = "test-bucket"
        self.service.create_bucket(self.bucket)

    def teardown_method(self):
        shutil.rmtree(self.temp_dir)

    def _fragment_ids(self, key):
        metadata = self.service.metadata_store.get_object_metadata(self.bucket, key)
        assert metadata.storage_class == EC_2_1
        assert len(metadata.chunks) == 3
        return metadata, metadata.chunks

    def _fragment_server(self, fragment_id):
        family_id = fragment_id[:-3]
        servers = self.service._ec_fragment_servers(family_id)
        idx = {"#d0": 0, "#d1": 1, "#p0": 2}[fragment_id[-3:]]
        return servers[idx]

    # --- v3 item 1: erasure coding EC(2+1) ---

    def test_ec_roundtrip_odd_even_and_empty(self):
        for payload in (b"", b"a", b"ab", b"abc", b"hello world", bytes(range(256))):
            self.service.put_object(self.bucket, "k.bin", payload)
            assert self.service.get_object(self.bucket, "k.bin") == payload

    def test_ec_storage_overhead_is_1_5x(self):
        data = b"x" * 100
        self.service.put_object(self.bucket, "k", data)
        _, fragment_ids = self._fragment_ids("k")
        total = 0
        for fid in fragment_ids:
            server = self._fragment_server(fid)
            _, size, _ = server.get_chunk_info(fid)
            total += size
        # 2 data fragments (100) + 1 parity (50) = 1.5x, not 3x.
        assert total == 150

    def test_ec_parity_is_xor_of_data_fragments(self):
        data = b"abcdefghij"  # 10 bytes -> d0=5, d1=5
        self.service.put_object(self.bucket, "k", data)
        _, fragment_ids = self._fragment_ids("k")
        d0 = self._fragment_server(fragment_ids[0]).read_chunk(fragment_ids[0])
        d1 = self._fragment_server(fragment_ids[1]).read_chunk(fragment_ids[1])
        p = self._fragment_server(fragment_ids[2]).read_chunk(fragment_ids[2])
        assert d0 == b"abcde"
        assert d1 == b"fghij"
        assert p == _xor_padded(d0, d1)

    def test_ec_fragments_on_three_distinct_servers(self):
        self.service.put_object(self.bucket, "k", b"spread me")
        _, fragment_ids = self._fragment_ids("k")
        servers = {self._fragment_server(fid).server_id for fid in fragment_ids}
        assert len(servers) == 3

    def test_ec_tolerates_any_single_fragment_loss(self):
        data = b"reconstruct me please"
        for lost in range(3):
            temp_dir = tempfile.mkdtemp()
            service = ObjectStorageServiceV3(temp_dir)
            service.create_bucket(self.bucket)
            service.put_object(self.bucket, "k", data)
            metadata = service.metadata_store.get_object_metadata(self.bucket, "k")
            fid = metadata.chunks[lost]
            family_id = fid[:-3]
            server = service._ec_fragment_servers(family_id)[lost]
            server.simulate_chunk_loss(fid)

            assert service.get_object(self.bucket, "k") == data
            # Read repair restored the lost fragment on its home server.
            assert server.has_chunk(fid)
            assert server.read_chunk(fid) in (data[:11], data[11:], _xor_padded(data[:11], data[11:]))
            shutil.rmtree(temp_dir)

    def test_ec_two_fragment_loss_raises_no_silent_data(self):
        data = b"two gone"
        self.service.put_object(self.bucket, "k", data)
        _, fragment_ids = self._fragment_ids("k")
        for fid in fragment_ids[:2]:
            self._fragment_server(fid).simulate_chunk_loss(fid)
        with pytest.raises(RuntimeError):
            self.service.get_object(self.bucket, "k")

    def test_repair_pass_rebuilds_ec_fragment(self):
        data = b"repair the stripe"
        self.service.put_object(self.bucket, "k", data)
        metadata, fragment_ids = self._fragment_ids("k")
        fid = fragment_ids[1]
        server = self._fragment_server(fid)
        server.simulate_chunk_loss(fid)

        result = self.service.repair_pass()

        assert result["repaired"] == [fid]
        assert result["unrecoverable"] == []
        assert result["bytes_written"] == len(data) - (len(data) + 1) // 2
        assert server.read_chunk(fid) == data[(len(data) + 1) // 2:]

    def test_repair_pass_reports_unrecoverable_stripe(self):
        self.service.put_object(self.bucket, "k", b"lost stripe")
        _, fragment_ids = self._fragment_ids("k")
        for fid in fragment_ids[:2]:
            self._fragment_server(fid).simulate_chunk_loss(fid)

        result = self.service.repair_pass()

        assert result["repaired"] == []
        assert sorted(result["unrecoverable"]) == sorted(fragment_ids[:2])

    def test_gc_reclaims_ec_fragments_everywhere(self):
        v1_id = self.service.put_object(self.bucket, "doc", b"draft one")
        self.service.put_object(self.bucket, "doc", b"final version")
        old = self.service.metadata_store.get_object_metadata(self.bucket, "doc", version_id=v1_id)

        pruned = self.service.collect_garbage(keep_latest=1)

        assert sorted(pruned) == sorted(old.chunks)
        for fid in old.chunks:
            for server in self.service.chunk_servers:
                assert not server.has_chunk(fid)
        # Parity is per-version: the pruned bytes are not reconstructable.
        assert self.service.get_object(self.bucket, "doc", version_id=v1_id) is None
        assert self.service.get_object(self.bucket, "doc") == b"final version"

    # --- v3 item 2: data-path write/read quorum ---

    def test_write_quorum_fails_closed_with_two_servers_down(self):
        self.service.chunk_servers[0].set_down(True)
        self.service.chunk_servers[1].set_down(True)

        with pytest.raises(RuntimeError):
            self.service.put_object(self.bucket, "k", b"no quorum")

        # Fail closed: no metadata record, so no version points at a
        # stripe that can never be read back.
        assert self.service.get_object(self.bucket, "k") is None
        assert self.service.list_objects(self.bucket) == []

    def test_write_quorum_succeeds_with_one_server_down_then_read_repairs(self):
        data = b"quorum of two"
        self.service.chunk_servers[0].set_down(True)
        self.service.put_object(self.bucket, "k", data)
        self.service.chunk_servers[0].set_down(False)

        assert self.service.get_object(self.bucket, "k") == data
        # The read repaired the fragment that missed the write.
        _, fragment_ids = self._fragment_ids("k")
        for fid in fragment_ids:
            assert self._fragment_server(fid).has_chunk(fid)

    def test_read_after_overwrite_is_strict(self):
        self.service.put_object(self.bucket, "k", b"old value")
        v2 = self.service.put_object(self.bucket, "k", b"new value")
        assert self.service.get_object(self.bucket, "k") == b"new value"
        assert self.service.metadata_store.get_object_metadata(self.bucket, "k").version_id == v2

    # --- v3 item 3: trie prefix index ---

    def test_prefix_listing_from_trie(self):
        for key in ("logs/2026/a.txt", "logs/2026/b.txt", "logs/2025/c.txt", "data/x"):
            self.service.put_object(self.bucket, key, b"v")

        assert self.service.list_objects(self.bucket, prefix="logs/2026/") == [
            "logs/2026/a.txt", "logs/2026/b.txt"]
        # Full listing: same set as v2, lexicographic order.
        assert self.service.list_objects(self.bucket) == [
            "data/x", "logs/2025/c.txt", "logs/2026/a.txt", "logs/2026/b.txt"]

    def test_prefix_index_result_set_matches_metadata_scan(self):
        keys = ["a/1", "a/2", "a/b/3", "b/1", "abc", "ab", "z"]
        for key in keys:
            self.service.put_object(self.bucket, key, b"v")
        self.service.delete_object(self.bucket, "a/2")

        for prefix in ("", "a", "a/", "a/b/", "b", "zz"):
            expected = set(self.service.metadata_store.list_objects(self.bucket, prefix))
            actual = set(self.service.list_objects(self.bucket, prefix))
            assert actual == expected
            assert list(self.service.list_objects(self.bucket, prefix)) == sorted(actual)

    def test_delete_hides_then_reput_restores_listing(self):
        self.service.put_object(self.bucket, "k", b"v1")
        assert self.service.list_objects(self.bucket) == ["k"]
        self.service.delete_object(self.bucket, "k")
        assert self.service.list_objects(self.bucket) == []
        self.service.put_object(self.bucket, "k", b"v2")
        assert self.service.list_objects(self.bucket) == ["k"]

    def test_overwrite_lists_key_once(self):
        self.service.put_object(self.bucket, "k", b"v1")
        self.service.put_object(self.bucket, "k", b"v2")
        assert self.service.list_objects(self.bucket) == ["k"]


class TestPrefixIndexV3ReviewFixes:
    """Review round 2: every metadata-creating path feeds the trie, and the
    trie never diverges from v2's metadata scan."""

    def setup_method(self):
        self.temp_dir = tempfile.mkdtemp()
        self.service = ObjectStorageServiceV3(self.temp_dir)
        self.service.create_bucket("b")

    def teardown_method(self):
        shutil.rmtree(self.temp_dir)

    def _differential(self, prefixes=("", "a", "b", "k", "m")):
        for prefix in prefixes:
            assert sorted(self.service.list_objects("b", prefix)) == \
                sorted(self.service.metadata_store.list_objects("b", prefix)), \
                f"prefix {prefix!r}"

    def test_multipart_completed_key_lists(self):
        self.service.put_object("b", "k", b"data")
        upload_id = self.service.initiate_multipart_upload("b", "mp")
        self.service.upload_part(upload_id, 1, b"part-one")
        self.service.upload_part(upload_id, 2, b"part-two")
        self.service.complete_multipart_upload(upload_id)
        assert self.service.get_object("b", "mp") == b"part-onepart-two"
        assert sorted(self.service.list_objects("b")) == ["k", "mp"]

    def test_delete_then_multipart_recreate_lists(self):
        self.service.put_object("b", "mp", b"old")
        self.service.delete_object("b", "mp")
        assert self.service.list_objects("b") == []
        upload_id = self.service.initiate_multipart_upload("b", "mp")
        self.service.upload_part(upload_id, 1, b"new")
        self.service.complete_multipart_upload(upload_id)
        assert self.service.list_objects("b") == ["mp"]
        assert self.service.get_object("b", "mp") == b"new"

    def test_complete_multipart_invalid_upload_id_raises(self):
        with pytest.raises(ValueError):
            self.service.complete_multipart_upload("no-such-upload")

    def test_trie_matches_metadata_scan_after_mixed_operations(self):
        service = ObjectStorageServiceV3(self.temp_dir, retention_keep_latest=1)
        service.create_bucket("b2")
        self.service = service  # teardown still removes temp_dir
        service.put_object("b2", "alpha", b"1")
        service.put_object("b2", "alpha", b"2")  # overwrite
        service.put_object("b2", "beta", b"x")
        service.delete_object("b2", "beta")
        service.put_object("b2", "beta", b"y")  # recreate
        upload_id = service.initiate_multipart_upload("b2", "multipart-key")
        service.upload_part(upload_id, 1, b"chunk")
        service.complete_multipart_upload(upload_id)
        service.put_object("b2", "kilo", b"z")
        service.collect_garbage()  # retention prune + compaction
        service.delete_object("b2", "alpha")
        for prefix in ("", "a", "b", "k", "m"):
            assert sorted(service.list_objects("b2", prefix)) == \
                sorted(service.metadata_store.list_objects("b2", prefix))

    def test_rebuild_prefix_index_recovers_stale_trie(self):
        self.service.put_object("b", "k1", b"1")
        self.service.put_object("b", "k2", b"2")
        # Simulate a stale index (a path that bypassed the trie).
        self.service.prefix_index = PrefixIndex()
        assert self.service.list_objects("b") == []
        self.service.rebuild_prefix_index()
        assert sorted(self.service.list_objects("b")) == ["k1", "k2"]

    def test_degraded_write_counted_and_reported(self):
        # Every EC stripe writes exactly one fragment to server_0; an
        # unexpected write error there degrades the stripe to 2-of-3.
        failing = self.service.chunk_servers[0]

        def flaky(chunk_id, data):
            raise ValueError("disk controller error")

        failing.write_chunk = flaky
        try:
            self.service.put_object("b", "k", b"payload")
        finally:
            del failing.write_chunk
        assert self.service.degraded_writes == 1
        # The missing fragment is gone from its home server; repair_pass
        # heals it (get_object would also read-repair, so repair runs first).
        family = self.service._ec_family_id(
            "b", "k",
            self.service.metadata_store.get_object_metadata("b", "k").version_id)
        frag_ids = self.service._ec_fragment_ids(family)
        home = self.service._ec_fragment_servers(family)
        missing = [frag_ids[i] for i in range(3)
                   if home[i] is failing][0]
        assert not failing.has_chunk(missing)
        result = self.service.repair_pass()
        assert result["degraded_writes"] == 1
        assert result["repaired"] == [missing]
        assert failing.has_chunk(missing)
        # Read back works byte-exact after the degraded write.
        assert self.service.get_object("b", "k") == b"payload"

    def test_full_ack_write_is_not_degraded(self):
        self.service.put_object("b", "k", b"payload")
        assert self.service.degraded_writes == 0
        assert self.service.repair_pass()["degraded_writes"] == 0
