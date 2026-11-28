import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class ObjectStorageServiceV3Test {
    private File tempDir;
    private ObjectStorageServiceV3 service;
    private static final String BUCKET = "test-bucket";

    @BeforeEach
    public void setup() throws IOException {
        tempDir = Files.createTempDirectory("object-storage-v3-test").toFile();
        service = new ObjectStorageServiceV3(tempDir.getAbsolutePath());
        service.createBucket(BUCKET);
    }

    @AfterEach
    public void teardown() {
        deleteRecursively(tempDir);
    }

    private void deleteRecursively(File file) {
        if (file.isDirectory()) {
            File[] files = file.listFiles();
            if (files != null) {
                for (File child : files) {
                    deleteRecursively(child);
                }
            }
        }
        file.delete();
    }

    private long containerBytes() {
        long total = 0;
        for (ChunkServerV3 s : service.getChunkServers()) {
            total += s.getContainerFile().length();
        }
        return total;
    }

    // --- Parity tests: v3 must keep every v1/v2 guarantee. Tests that
    // assume one chunk replicated 3x use the REPLICATION storage class
    // explicitly; everything else runs on the EC(2+1) default. ---

    @Test
    public void testBucketAndObjectCrud() throws IOException {
        byte[] data = "Hello, Distributed World!".getBytes();
        service.putObject(BUCKET, "test_file.txt", data);
        assertArrayEquals(data, service.getObject(BUCKET, "test_file.txt"));

        service.putObject(BUCKET, "test_file2.txt", "Another file".getBytes());
        service.putObject(BUCKET, "other_file.txt", "Different prefix".getBytes());
        List<String> files = service.listObjects(BUCKET, "test_");
        assertEquals(2, files.size());
        assertTrue(files.contains("test_file.txt"));
        assertTrue(files.contains("test_file2.txt"));
    }

    @Test
    public void testObjectVersioningAndRollback() throws IOException {
        String v1 = service.putObject(BUCKET, "versioned.txt", "Version 1".getBytes());
        String v2 = service.putObject(BUCKET, "versioned.txt", "Version 2".getBytes());

        assertArrayEquals("Version 2".getBytes(), service.getObject(BUCKET, "versioned.txt"));
        assertArrayEquals("Version 1".getBytes(), service.getObject(BUCKET, "versioned.txt", v1));

        service.deleteObject(BUCKET, "versioned.txt");
        assertNull(service.getObject(BUCKET, "versioned.txt"));
        assertArrayEquals("Version 2".getBytes(), service.getObject(BUCKET, "versioned.txt", v2));
    }

    @Test
    public void testMultipartUploadWorkflow() throws IOException {
        String uploadId = service.initiateMultipartUpload(BUCKET, "large_file.txt");
        service.uploadPart(uploadId, 1, "Part 1 ".getBytes());
        service.uploadPart(uploadId, 2, "Part 2 ".getBytes());
        service.uploadPart(uploadId, 3, "Part 3".getBytes());
        service.completeMultipartUpload(uploadId);
        assertArrayEquals("Part 1 Part 2 Part 3".getBytes(), service.getObject(BUCKET, "large_file.txt"));
        // Multipart parts keep v2's replicated path.
        MetadataStoreV3.ObjectMetadata metadata =
                service.getMetadataStore().getObjectMetadata(BUCKET, "large_file.txt", null);
        assertEquals(ObjectStorageServiceV3.REPLICATION, metadata.storageClass);
        // And the completed object is listed.
        assertTrue(service.listObjects(BUCKET, "").contains("large_file.txt"));
    }

    @Test
    public void testChecksumValidationAndTamperDetection() throws Exception {
        byte[] data = "Important Data".getBytes();
        service.putObject(BUCKET, "secure.txt", data, ObjectStorageServiceV3.REPLICATION);

        MetadataStoreV3.ObjectMetadata metadata =
                service.getMetadataStore().getObjectMetadata(BUCKET, "secure.txt", null);
        String chunkId = metadata.chunks.get(0);
        ChunkServerV3 target = replicaOf(chunkId, 0);

        ChunkServerV2.ChunkInfo info = target.getChunkInfo(chunkId);
        try (RandomAccessFile raf = new RandomAccessFile(target.getContainerFile(), "rw")) {
            raf.seek(info.offset);
            raf.write("Corrupted Data".getBytes());  // same length, corrupt payload
        }

        assertArrayEquals(data, service.getObject(BUCKET, "secure.txt"));
        // Read repair rewrote the corrupted replica.
        assertArrayEquals(data, target.readChunk(chunkId));
    }

    private ChunkServerV3 replicaOf(String chunkId, int index) {
        int hashVal = Math.abs(chunkId.hashCode());
        List<ChunkServerV3> servers = service.getChunkServers();
        return servers.get((hashVal + index) % servers.size());
    }

    @Test
    public void testBlockCompactionAndTombstoneClean() throws IOException {
        service.putObject(BUCKET, "file1.txt", "File 1".getBytes());
        service.putObject(BUCKET, "file2.txt", "File 2 V1".getBytes());
        service.putObject(BUCKET, "file2.txt", "File 2 V2".getBytes());
        service.deleteObject(BUCKET, "file1.txt");

        long before = containerBytes();
        // Mirror the v2 test: keep only the latest version's chunks.
        Set<String> activeChunks = new HashSet<>(
                service.getMetadataStore().getObjectMetadata(BUCKET, "file2.txt", null).chunks);
        for (ChunkServerV3 server : service.getChunkServers()) {
            server.compact(activeChunks);
        }
        assertTrue(containerBytes() < before);
    }

    // --- v2 improvement #2: self-describing frames + index rebuild ---

    @Test
    public void testIndexRebuildRestoresReads() throws IOException {
        service.putObject(BUCKET, "a.txt", "data a".getBytes());
        service.putObject(BUCKET, "b.txt", "data b".getBytes());
        ChunkServerV3 server = service.getChunkServers().get(0);
        int indexSize = server.rebuildIndexFromContainer();

        assertTrue(indexSize > 0);
        assertArrayEquals("data a".getBytes(), service.getObject(BUCKET, "a.txt"));
    }

    @Test
    public void testRebuildToleratesTruncatedTail() throws Exception {
        // REPLICATION: one full-payload chunk per put, matching the v2 scenario.
        service.putObject(BUCKET, "a.txt", "data a".getBytes(), ObjectStorageServiceV3.REPLICATION);
        ChunkServerV3 server = replicaOf(
                service.getMetadataStore().getObjectMetadata(BUCKET, "a.txt", null).chunks.get(0), 0);
        String chunkId = server.getContainerFile().exists()
                ? service.getMetadataStore().getObjectMetadata(BUCKET, "a.txt", null).chunks.get(0)
                : null;
        try (RandomAccessFile raf = new RandomAccessFile(server.getContainerFile(), "rw")) {
            raf.seek(raf.length());
            raf.write(new byte[]{'C', 'H', 'K', '1', 0, 0});
        }

        int recovered = server.rebuildIndexFromContainer();
        assertTrue(recovered >= 1);
        assertArrayEquals("data a".getBytes(), server.readChunk(chunkId));
    }

    // --- v2 improvement #1: throttled repair + failure injection ---

    @Test
    public void testRepairPassRestoresReplicasAfterChunkLoss() throws IOException {
        service.putObject(BUCKET, "a.txt", "replicate me".getBytes(), ObjectStorageServiceV3.REPLICATION);
        String chunkId = service.getMetadataStore().getObjectMetadata(BUCKET, "a.txt", null).chunks.get(0);
        ChunkServerV3 victim = replicaOf(chunkId, 0);
        victim.simulateChunkLoss(chunkId);
        assertFalse(victim.hasChunk(chunkId));

        ObjectStorageServiceV3.RepairResult result = service.repairPass();

        assertEquals(List.of(chunkId), result.repaired);
        assertEquals("replicate me".getBytes().length, result.bytesWritten);
        assertTrue(victim.hasChunk(chunkId));
        assertArrayEquals("replicate me".getBytes(), victim.readChunk(chunkId));
    }

    @Test
    public void testRepairPassRespectsByteBudget() throws IOException {
        service.putObject(BUCKET, "a.txt", new byte[30], ObjectStorageServiceV3.REPLICATION);
        String chunkId = service.getMetadataStore().getObjectMetadata(BUCKET, "a.txt", null).chunks.get(0);
        ChunkServerV3 victim = replicaOf(chunkId, 0);
        victim.simulateChunkLoss(chunkId);

        ObjectStorageServiceV3.RepairResult result = service.repairPass(29);
        assertTrue(result.repaired.isEmpty());
        assertEquals(0, result.bytesWritten);
        assertFalse(victim.hasChunk(chunkId));

        result = service.repairPass(30);
        assertEquals(List.of(chunkId), result.repaired);
        assertTrue(victim.hasChunk(chunkId));
    }

    @Test
    public void testReadsSkipDownServer() throws IOException {
        byte[] data = "still readable".getBytes();
        service.putObject(BUCKET, "a.txt", data, ObjectStorageServiceV3.REPLICATION);
        String chunkId = service.getMetadataStore().getObjectMetadata(BUCKET, "a.txt", null).chunks.get(0);
        ChunkServerV3 down = replicaOf(chunkId, 0);
        down.setDown(true);

        assertArrayEquals(data, service.getObject(BUCKET, "a.txt"));
        assertThrows(RuntimeException.class, () -> down.readChunk(chunkId));
        down.setDown(false);
        assertArrayEquals(data, service.getObject(BUCKET, "a.txt"));
    }

    @Test
    public void testWritesSucceedWithOneReplicaDown() throws IOException {
        service.getChunkServers().get(0).setDown(true);
        service.putObject(BUCKET, "a.txt", "written during outage".getBytes(),
                ObjectStorageServiceV3.REPLICATION);
        service.getChunkServers().get(0).setDown(false);

        assertArrayEquals("written during outage".getBytes(), service.getObject(BUCKET, "a.txt"));
        String chunkId = service.getMetadataStore().getObjectMetadata(BUCKET, "a.txt", null).chunks.get(0);
        assertTrue(service.getChunkServers().get(0).hasChunk(chunkId));
    }

    // --- v2 improvement #3: version retention + garbage collection ---

    @Test
    public void testVersionRetentionGcDropsOldVersions() throws IOException {
        String v1 = service.putObject(BUCKET, "doc.txt", "draft 1".getBytes(),
                ObjectStorageServiceV3.REPLICATION);
        String v2 = service.putObject(BUCKET, "doc.txt", "draft 2".getBytes(),
                ObjectStorageServiceV3.REPLICATION);
        service.putObject(BUCKET, "doc.txt", "final".getBytes(), ObjectStorageServiceV3.REPLICATION);

        long before = containerBytes();
        List<String> pruned = service.collectGarbage(1);

        assertEquals(2, pruned.size());  // one chunk per pruned version
        assertArrayEquals("final".getBytes(), service.getObject(BUCKET, "doc.txt"));
        assertNull(service.getObject(BUCKET, "doc.txt", v1));
        assertNull(service.getObject(BUCKET, "doc.txt", v2));
        assertTrue(containerBytes() < before);
    }

    @Test
    public void testRetentionPreservesLatestDeleteMarker() throws IOException {
        service.putObject(BUCKET, "doc.txt", "gone soon".getBytes());
        service.deleteObject(BUCKET, "doc.txt");

        service.collectGarbage(1);

        assertNull(service.getObject(BUCKET, "doc.txt"));
        assertTrue(service.listObjects(BUCKET, "").isEmpty());
    }

    @Test
    public void testVersionsKeptWithoutPolicy() throws IOException {
        String v1 = service.putObject(BUCKET, "doc.txt", "one".getBytes());
        service.putObject(BUCKET, "doc.txt", "two".getBytes());

        assertThrows(IllegalStateException.class, () -> service.collectGarbage(null));

        assertArrayEquals("one".getBytes(), service.getObject(BUCKET, "doc.txt", v1));
        assertArrayEquals("two".getBytes(), service.getObject(BUCKET, "doc.txt"));
    }

    @Test
    public void testConfiguredRetentionPolicyAppliesByDefault() throws IOException {
        ObjectStorageServiceV3 svc = new ObjectStorageServiceV3(tempDir.getAbsolutePath(), 2);
        svc.createBucket("b2");
        String first = svc.putObject("b2", "k", "v1".getBytes());
        String second = svc.putObject("b2", "k", "v2".getBytes());
        svc.putObject("b2", "k", "v3".getBytes());

        svc.collectGarbage(null);

        assertNull(svc.getObject("b2", "k", first));
        assertArrayEquals("v2".getBytes(), svc.getObject("b2", "k", second));
        assertArrayEquals("v3".getBytes(), svc.getObject("b2", "k"));
    }

    // --- v3 item 1: erasure coding EC(2+1) ---

    private MetadataStoreV3.ObjectMetadata ecMetadata(String key) {
        MetadataStoreV3.ObjectMetadata metadata =
                service.getMetadataStore().getObjectMetadata(BUCKET, key, null);
        assertEquals(ObjectStorageServiceV3.EC_2_1, metadata.storageClass);
        assertEquals(3, metadata.chunks.size());
        return metadata;
    }

    private ChunkServerV3 fragmentServer(String fragmentId) {
        String familyId = fragmentId.substring(0, fragmentId.length() - 3);
        int idx;
        switch (fragmentId.substring(fragmentId.length() - 3)) {
            case "#d0": idx = 0; break;
            case "#d1": idx = 1; break;
            default: idx = 2;
        }
        int base = placementBaseFor(familyId);
        List<ChunkServerV3> servers = service.getChunkServers();
        return servers.get((base + idx) % servers.size());
    }

    private int placementBaseFor(String familyId) {
        try {
            java.security.MessageDigest md5 = java.security.MessageDigest.getInstance("MD5");
            byte[] digest = md5.digest(familyId.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            long value = ((digest[0] & 0xFFL) << 24) | ((digest[1] & 0xFFL) << 16)
                    | ((digest[2] & 0xFFL) << 8) | (digest[3] & 0xFFL);
            return (int) (value % service.getChunkServers().size());
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    public void testEcRoundtripOddEvenAndEmpty() throws IOException {
        byte[][] payloads = {
                new byte[0], "a".getBytes(), "ab".getBytes(), "abc".getBytes(),
                "hello world".getBytes(), new byte[256]};
        for (byte[] payload : payloads) {
            service.putObject(BUCKET, "k.bin", payload);
            assertArrayEquals(payload, service.getObject(BUCKET, "k.bin"));
        }
    }

    @Test
    public void testEcStorageOverheadIs1_5x() throws IOException {
        service.putObject(BUCKET, "k", new byte[100]);
        MetadataStoreV3.ObjectMetadata metadata = ecMetadata("k");
        long total = 0;
        for (String fid : metadata.chunks) {
            total += fragmentServer(fid).getChunkInfo(fid).size;
        }
        // 2 data fragments (100) + 1 parity (50) = 1.5x, not 3x.
        assertEquals(150, total);
    }

    @Test
    public void testEcFragmentsOnThreeDistinctServers() throws IOException {
        service.putObject(BUCKET, "k", "spread me".getBytes());
        Set<String> serverIds = new HashSet<>();
        for (String fid : ecMetadata("k").chunks) {
            serverIds.add(fragmentServer(fid).getServerId());
        }
        assertEquals(3, serverIds.size());
    }

    @Test
    public void testEcToleratesAnySingleFragmentLoss() throws IOException {
        byte[] data = "reconstruct me please".getBytes();
        for (int lost = 0; lost < 3; lost++) {
            File dir = Files.createTempDirectory("object-storage-v3-loss").toFile();
            try {
                ObjectStorageServiceV3 svc = new ObjectStorageServiceV3(dir.getAbsolutePath());
                svc.createBucket(BUCKET);
                svc.putObject(BUCKET, "k", data);
                MetadataStoreV3.ObjectMetadata metadata =
                        svc.getMetadataStore().getObjectMetadata(BUCKET, "k", null);
                String fid = metadata.chunks.get(lost);
                String familyId = fid.substring(0, fid.length() - 3);
                int base = placementBaseFor(familyId);
                ChunkServerV3 server = svc.getChunkServers().get((base + lost) % 3);
                server.simulateChunkLoss(fid);

                assertArrayEquals(data, svc.getObject(BUCKET, "k"));
                // Read repair restored the lost fragment on its home server.
                assertTrue(server.hasChunk(fid));
            } finally {
                deleteRecursively(dir);
            }
        }
    }

    @Test
    public void testEcTwoFragmentLossRaisesNoSilentData() throws IOException {
        service.putObject(BUCKET, "k", "two gone".getBytes());
        MetadataStoreV3.ObjectMetadata metadata = ecMetadata("k");
        for (String fid : metadata.chunks.subList(0, 2)) {
            fragmentServer(fid).simulateChunkLoss(fid);
        }
        assertThrows(RuntimeException.class, () -> service.getObject(BUCKET, "k"));
    }

    @Test
    public void testRepairPassRebuildsEcFragment() throws IOException {
        byte[] data = "repair the stripe".getBytes();
        service.putObject(BUCKET, "k", data);
        MetadataStoreV3.ObjectMetadata metadata = ecMetadata("k");
        String fid = metadata.chunks.get(1);
        ChunkServerV3 server = fragmentServer(fid);
        server.simulateChunkLoss(fid);

        ObjectStorageServiceV3.RepairResult result = service.repairPass();

        assertEquals(List.of(fid), result.repaired);
        assertTrue(result.unrecoverable.isEmpty());
        int half = (data.length + 1) / 2;
        assertEquals(data.length - half, result.bytesWritten);
        byte[] expectedD1 = new byte[data.length - half];
        System.arraycopy(data, half, expectedD1, 0, expectedD1.length);
        assertArrayEquals(expectedD1, server.readChunk(fid));
    }

    @Test
    public void testRepairPassReportsUnrecoverableStripe() throws IOException {
        service.putObject(BUCKET, "k", "lost stripe".getBytes());
        MetadataStoreV3.ObjectMetadata metadata = ecMetadata("k");
        for (String fid : metadata.chunks.subList(0, 2)) {
            fragmentServer(fid).simulateChunkLoss(fid);
        }

        ObjectStorageServiceV3.RepairResult result = service.repairPass();

        assertTrue(result.repaired.isEmpty());
        assertEquals(new HashSet<>(metadata.chunks.subList(0, 2)), new HashSet<>(result.unrecoverable));
    }

    @Test
    public void testGcReclaimsEcFragmentsEverywhere() throws IOException {
        String v1 = service.putObject(BUCKET, "doc", "draft one".getBytes());
        service.putObject(BUCKET, "doc", "final version".getBytes());
        List<String> oldChunks =
                service.getMetadataStore().getObjectMetadata(BUCKET, "doc", v1).chunks;

        List<String> pruned = service.collectGarbage(1);

        assertEquals(new HashSet<>(oldChunks), new HashSet<>(pruned));
        for (String fid : oldChunks) {
            for (ChunkServerV3 server : service.getChunkServers()) {
                assertFalse(server.hasChunk(fid));
            }
        }
        // Parity is per-version: the pruned bytes are not reconstructable.
        assertNull(service.getObject(BUCKET, "doc", v1));
        assertArrayEquals("final version".getBytes(), service.getObject(BUCKET, "doc"));
    }

    // --- v3 item 2: data-path write/read quorum ---

    @Test
    public void testWriteQuorumFailsClosedWithTwoServersDown() throws IOException {
        service.getChunkServers().get(0).setDown(true);
        service.getChunkServers().get(1).setDown(true);

        assertThrows(RuntimeException.class,
                () -> service.putObject(BUCKET, "k", "no quorum".getBytes()));

        // Fail closed: no metadata record, so no version points at a
        // stripe that can never be read back.
        assertNull(service.getObject(BUCKET, "k"));
        assertTrue(service.listObjects(BUCKET, "").isEmpty());
    }

    @Test
    public void testWriteQuorumSucceedsWithOneServerDownThenReadRepairs() throws IOException {
        byte[] data = "quorum of two".getBytes();
        service.getChunkServers().get(0).setDown(true);
        service.putObject(BUCKET, "k", data);
        service.getChunkServers().get(0).setDown(false);

        assertArrayEquals(data, service.getObject(BUCKET, "k"));
        // The read repaired the fragment that missed the write.
        for (String fid : ecMetadata("k").chunks) {
            assertTrue(fragmentServer(fid).hasChunk(fid));
        }
    }

    @Test
    public void testReadAfterOverwriteIsStrict() throws IOException {
        service.putObject(BUCKET, "k", "old value".getBytes());
        String v2 = service.putObject(BUCKET, "k", "new value".getBytes());
        assertArrayEquals("new value".getBytes(), service.getObject(BUCKET, "k"));
        assertEquals(v2, service.getMetadataStore().getObjectMetadata(BUCKET, "k", null).versionId);
    }

    // --- v3 item 3: trie prefix index ---

    @Test
    public void testPrefixListingFromTrie() throws IOException {
        for (String key : new String[]{"logs/2026/a.txt", "logs/2026/b.txt", "logs/2025/c.txt", "data/x"}) {
            service.putObject(BUCKET, key, "v".getBytes());
        }

        assertEquals(List.of("logs/2026/a.txt", "logs/2026/b.txt"),
                service.listObjects(BUCKET, "logs/2026/"));
        // Full listing: same set as v2, lexicographic order.
        assertEquals(List.of("data/x", "logs/2025/c.txt", "logs/2026/a.txt", "logs/2026/b.txt"),
                service.listObjects(BUCKET, ""));
    }

    @Test
    public void testPrefixIndexResultSetMatchesMetadataScan() throws IOException {
        for (String key : new String[]{"a/1", "a/2", "a/b/3", "b/1", "abc", "ab", "z"}) {
            service.putObject(BUCKET, key, "v".getBytes());
        }
        service.deleteObject(BUCKET, "a/2");

        for (String prefix : new String[]{"", "a", "a/", "a/b/", "b", "zz"}) {
            Set<String> expected = new HashSet<>(
                    service.getMetadataStore().listObjects(BUCKET, prefix));
            List<String> actual = service.listObjects(BUCKET, prefix);
            assertEquals(expected, new HashSet<>(actual));
            assertEquals(new java.util.ArrayList<>(new java.util.TreeSet<>(actual)), actual);
        }
    }

    @Test
    public void testDeleteHidesThenReputRestoresListing() throws IOException {
        service.putObject(BUCKET, "k", "v1".getBytes());
        assertEquals(List.of("k"), service.listObjects(BUCKET, ""));
        service.deleteObject(BUCKET, "k");
        assertTrue(service.listObjects(BUCKET, "").isEmpty());
        service.putObject(BUCKET, "k", "v2".getBytes());
        assertEquals(List.of("k"), service.listObjects(BUCKET, ""));
    }

    @Test
    public void testOverwriteListsKeyOnce() throws IOException {
        service.putObject(BUCKET, "k", "v1".getBytes());
        service.putObject(BUCKET, "k", "v2".getBytes());
        assertEquals(List.of("k"), service.listObjects(BUCKET, ""));
    }

    // --- Review round 2: every metadata-creating path feeds the trie, the
    // trie never diverges from v2's metadata scan, and degraded writes are
    // visible. ---

    @Test
    public void testDeleteThenMultipartRecreateLists() throws IOException {
        service.putObject(BUCKET, "mp", "old".getBytes());
        service.deleteObject(BUCKET, "mp");
        assertTrue(service.listObjects(BUCKET, "").isEmpty());
        String uploadId = service.initiateMultipartUpload(BUCKET, "mp");
        service.uploadPart(uploadId, 1, "new".getBytes());
        service.completeMultipartUpload(uploadId);
        assertEquals(List.of("mp"), service.listObjects(BUCKET, ""));
        assertArrayEquals("new".getBytes(), service.getObject(BUCKET, "mp", null));
    }

    @Test
    public void testCompleteMultipartInvalidUploadIdThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> service.completeMultipartUpload("no-such-upload"));
    }

    @Test
    public void testTrieMatchesMetadataScanAfterMixedOperations() throws IOException {
        ObjectStorageServiceV3 s = new ObjectStorageServiceV3(tempDir.getAbsolutePath(), 1,
                ObjectStorageServiceV3.EC_2_1);
        s.createBucket("b2");
        s.putObject("b2", "alpha", "1".getBytes());
        s.putObject("b2", "alpha", "2".getBytes()); // overwrite
        s.putObject("b2", "beta", "x".getBytes());
        s.deleteObject("b2", "beta");
        s.putObject("b2", "beta", "y".getBytes()); // recreate
        String uploadId = s.initiateMultipartUpload("b2", "multipart-key");
        s.uploadPart(uploadId, 1, "chunk".getBytes());
        s.completeMultipartUpload(uploadId);
        s.putObject("b2", "kilo", "z".getBytes());
        s.collectGarbage(null); // retention prune + compaction
        s.deleteObject("b2", "alpha");
        for (String prefix : new String[]{"", "a", "b", "k", "m"}) {
            List<String> viaTrie = new java.util.ArrayList<>(s.listObjects("b2", prefix));
            List<String> viaScan = new java.util.ArrayList<>(
                    s.getMetadataStore().listObjects("b2", prefix));
            java.util.Collections.sort(viaTrie);
            java.util.Collections.sort(viaScan);
            assertEquals(viaScan, viaTrie, "prefix " + prefix);
        }
    }

    /** A chunk server whose writes fail with an unexpected error until the
     * flag clears (review round 2, degraded-write probe). */
    private static class FlakyChunkServer extends ChunkServerV3 {
        volatile boolean fail = true;

        FlakyChunkServer(String dataDir, String serverId) throws IOException {
            super(dataDir, serverId);
        }

        @Override
        public ChunkServerV2.ChunkInfo writeChunk(String chunkId, byte[] data) throws IOException {
            if (fail) {
                throw new IllegalArgumentException("disk controller error");
            }
            return super.writeChunk(chunkId, data);
        }
    }

    @Test
    public void testDegradedWriteCountedAndReported() throws IOException {
        // Every EC stripe writes exactly one fragment to server_0; an
        // unexpected write error there degrades the stripe to 2-of-3.
        FlakyChunkServer flaky = new FlakyChunkServer(tempDir.getAbsolutePath(), "server_0");
        service.getChunkServers().set(0, flaky);
        service.putObject(BUCKET, "k", "payload".getBytes());
        assertEquals(1, service.degradedWrites);
        flaky.fail = false;
        ObjectStorageServiceV3.RepairResult result = service.repairPass(Long.MAX_VALUE);
        assertEquals(1, result.degradedWrites);
        assertEquals(1, result.repaired.size());
        assertTrue(result.repaired.get(0).startsWith(BUCKET + "_k_"));
        assertTrue(flaky.hasChunk(result.repaired.get(0)));
        assertArrayEquals("payload".getBytes(), service.getObject(BUCKET, "k", null));
    }

    @Test
    public void testFullAckWriteIsNotDegraded() throws IOException {
        service.putObject(BUCKET, "k", "payload".getBytes());
        assertEquals(0, service.degradedWrites);
        assertEquals(0, service.repairPass(Long.MAX_VALUE).degradedWrites);
    }
}
