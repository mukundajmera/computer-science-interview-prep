import v3_optimized.S3StorageService;
import v3_optimized.S3StorageService.ChunkStore;
import v3_optimized.S3StorageService.ChunkIntegrityError;
import v3_optimized.S3StorageService.ErasureCodedChunkStore;
import v3_optimized.S3StorageService.InjectedWriteError;
import v3_optimized.S3StorageService.PartitionedMetadataStore;
import v3_optimized.S3StorageService.ReplicationEvent;
import v3_optimized.S3StorageService.ReplicationWorker;
import v3_optimized.MultipartUploadManager;
import v3_optimized.MultipartUploadManager.CompletedPart;
import v3_optimized.MultipartUploadManager.SweepResult;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

public class S3StorageServiceV3Test {

    private static S3StorageService service;
    private static ChunkStore chunkStore;
    private static MultipartUploadManager mpManager;

    public static void main(String[] args) {
        // Parity tests: v3 must keep every v1/v2 guarantee (plain
        // replica-based ChunkStore injected, as in the v2 suite)
        testBucketOperations();
        testByteRangeRequest();
        testSoftDeleteAndVersions();
        testVersionedDeletes();
        testMultipartUpload();
        testPresignedUrl();
        testFailedChunkWriteCommitsNoMetadata();
        testFailedChunkWriteLeavesTrackedOrphans();
        testSuccessfulPutCreatesNoOrphans();
        testObjectSpansMultipleChunks();
        testCorruptedChunkRaisesIntegrityError();
        testScrubRepairsCorruptedChunk();
        testScrubOnCleanStoreRepairsNothing();
        testExpiredUploadIsRejectedAndSwept();
        testFreshUploadSurvivesSweep();
        testNoTtlMeansNoExpiry();
        testCompletedUploadIsNotSwept();
        // v3 item 1: hot-partition key salting
        testSequentialKeysSpreadAcrossPartitions();
        testSameKeyAlwaysRoutesToTheSamePartition();
        testServiceRoutesMetadataThroughPartitions();
        testInvalidPartitionCountRejected();
        // v3 item 2: cross-region replication
        testPutEmitsReplicationEvent();
        testWorkerReplicatesObjectToReplica();
        testFailedEventStaysQueuedAndRetries();
        testReplicaDoesNotReEmitEvents();
        testWorkerCreatesMissingBucketOnReplica();
        testMultipartCompletionReplicates();
        testFailingEventDoesNotBlockHealthyEvents();
        testPermanentFailureDeadLettersAfterMaxAttempts();
        testDeleteReplicatesToReplica();
        testVersionedDeleteIsNotReplicated();
        // v3 item 3: erasure-coded chunk store
        testFullGroupStoresTwoParityChunksAt15xOverhead();
        testGetRoundtripReadsThroughEcStore();
        testSingleChunkLossIsReconstructedOnGet();
        testScrubRepairsCorruptedChunkViaParity();
        testScrubOnCleanEcStoreRepairsNothing();
        testSamePairDoubleLossIsUnrecoverable();
        testDifferentPairDoubleLossStillRecovers();
        testOrphanGcFreesParityChunksToo();
        testInvalidGroupSizeRejected();
        testFreedChunkIsNeverResurrected();
        testSurvivingPairMemberStillProtectedAfterFree();
        testFreedGroupDropsAllBookkeeping();
        System.out.println("All Java v3 tests passed!");
    }

    private static void reset() {
        chunkStore = new ChunkStore();
        service = new S3StorageService(chunkStore, S3StorageService.DEFAULT_CHUNK_SIZE);
        mpManager = new MultipartUploadManager(service);
    }

    // --- Parity tests ---

    private static void testBucketOperations() {
        reset();
        service.createBucket("test-bucket");
        byte[] data = "Hello, S3!".getBytes(StandardCharsets.UTF_8);
        String versionId = service.putObject("test-bucket", "test.txt", data);
        assertTrue(versionId != null && !versionId.isEmpty(), "version id returned");
        assertArrayEquals(data, service.getObject("test-bucket", "test.txt", versionId), "roundtrip");
        service.deleteBucket("test-bucket");
        expectThrows(() -> service.getObject("test-bucket", "test.txt", versionId), "get after bucket delete");
    }

    private static void testByteRangeRequest() {
        reset();
        service.createBucket("range-bucket");
        byte[] data = new byte[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9};
        String versionId = service.putObject("range-bucket", "data.bin", data);

        assertArrayEquals(new byte[]{2, 3, 4, 5},
            service.getObjectWithRange("range-bucket", "data.bin", versionId, 2, 5), "range 2-5");
        assertArrayEquals(new byte[]{7, 8, 9},
            service.getObjectWithRange("range-bucket", "data.bin", versionId, 7, -1), "range 7-end");
        expectThrows(() -> service.getObjectWithRange("range-bucket", "data.bin", versionId, 10, 12), "range past end");
        expectThrows(() -> service.getObjectWithRange("range-bucket", "data.bin", versionId, 5, 2), "inverted range");
    }

    private static void testSoftDeleteAndVersions() {
        reset();
        service.createBucket("version-bucket");
        String v1 = service.putObject("version-bucket", "doc.txt", "V1".getBytes(StandardCharsets.UTF_8));
        String v2 = service.putObject("version-bucket", "doc.txt", "V2".getBytes(StandardCharsets.UTF_8));

        assertArrayEquals("V1".getBytes(StandardCharsets.UTF_8),
            service.getObject("version-bucket", "doc.txt", v1), "v1 readable");
        assertArrayEquals("V2".getBytes(StandardCharsets.UTF_8),
            service.getObject("version-bucket", "doc.txt", v2), "v2 readable");
        assertArrayEquals("V2".getBytes(StandardCharsets.UTF_8),
            service.getObject("version-bucket", "doc.txt", null), "latest is v2");

        service.deleteObject("version-bucket", "doc.txt");
        expectThrows(() -> service.getObject("version-bucket", "doc.txt", null), "deleted object");
        assertArrayEquals("V1".getBytes(StandardCharsets.UTF_8),
            service.getObject("version-bucket", "doc.txt", v1), "old version survives delete marker");
    }

    private static void testVersionedDeletes() {
        reset();
        service.createBucket("delete-version-bucket");
        String v1 = service.putObject("delete-version-bucket", "file.txt", "V1".getBytes(StandardCharsets.UTF_8));
        String v2 = service.putObject("delete-version-bucket", "file.txt", "V2".getBytes(StandardCharsets.UTF_8));

        service.deleteObject("delete-version-bucket", "file.txt", v1);
        expectThrows(() -> service.getObject("delete-version-bucket", "file.txt", v1), "deleted version");
        assertArrayEquals("V2".getBytes(StandardCharsets.UTF_8),
            service.getObject("delete-version-bucket", "file.txt", v2), "other version survives");
    }

    private static void testMultipartUpload() {
        reset();
        service.createBucket("mp-bucket");

        String uploadId = mpManager.initiateMultipartUpload("mp-bucket", "large.bin");
        byte[] part1 = "Part 1 Data ".getBytes(StandardCharsets.UTF_8);
        byte[] part2 = "Part 2 Data".getBytes(StandardCharsets.UTF_8);
        String etag1 = mpManager.uploadPart(uploadId, 1, part1);
        String etag2 = mpManager.uploadPart(uploadId, 2, part2);

        String compositeEtag = mpManager.completeMultipartUpload(uploadId,
            List.of(new CompletedPart(1, etag1), new CompletedPart(2, etag2)));
        assertTrue(compositeEtag.endsWith("-2"), "composite etag suffix");

        expectThrows(() -> mpManager.completeMultipartUpload(uploadId,
            List.of(new CompletedPart(1, etag1), new CompletedPart(2, etag2))), "double complete");

        assertArrayEquals("Part 1 Data Part 2 Data".getBytes(StandardCharsets.UTF_8),
            service.getObject("mp-bucket", "large.bin", null), "combined object");

        String uploadId2 = mpManager.initiateMultipartUpload("mp-bucket", "other.bin");
        String etag2_1 = mpManager.uploadPart(uploadId2, 1, part1);
        String etag2_2 = mpManager.uploadPart(uploadId2, 2, part2);

        expectThrows(() -> mpManager.completeMultipartUpload(uploadId2,
            List.of(new CompletedPart(2, etag2_2), new CompletedPart(1, etag2_1))), "out of order parts");
        expectThrows(() -> mpManager.completeMultipartUpload(uploadId2,
            List.of(new CompletedPart(1, etag2_1), new CompletedPart(1, etag2_1))), "duplicate parts");
        expectThrows(() -> mpManager.completeMultipartUpload(uploadId2,
            List.of(new CompletedPart(3, "fake-etag"))), "missing part");
        expectThrows(() -> mpManager.completeMultipartUpload(uploadId2,
            List.of(new CompletedPart(1, "bad-etag"))), "bad etag");

        mpManager.abortMultipartUpload(uploadId2);
        expectThrows(() -> mpManager.abortMultipartUpload(uploadId2), "double abort");
        expectThrows(() -> service.getObject("mp-bucket", "other.bin", null), "aborted upload leaves no object");
    }

    private static void testPresignedUrl() {
        reset();
        long now = System.currentTimeMillis();
        long expiry = now + 3_600_000L;

        String url = service.generatePresignedUrl("auth-bucket", "private.png", "GET", expiry);
        assertTrue(url.contains("expires=" + expiry), "url carries expiry");

        assertTrue(!service.verifyPresignedUrl(url, "GET", expiry + 1000), "expired url rejected");
        assertTrue(!service.verifyPresignedUrl(url, "PUT", now), "wrong method rejected");

        String tamperedUrl = url.replace("expires=" + expiry, "expires=" + (expiry + 10000));
        assertTrue(!service.verifyPresignedUrl(tamperedUrl, "GET", now), "tampered expiry rejected");

        String tamperedPathUrl = url.replace("private.png", "public.png");
        assertTrue(!service.verifyPresignedUrl(tamperedPathUrl, "GET", now), "tampered path rejected");

        assertTrue(service.verifyPresignedUrl(url, "GET", now), "valid url accepted");
        assertTrue(!service.verifyPresignedUrl(url, "GET", now), "replay rejected");
    }

    // --- v2 item 1: data chunks before metadata, with failure injection ---

    private static void testFailedChunkWriteCommitsNoMetadata() {
        reset();
        service.createBucket("fail-bucket");
        byte[] data = "0123456789ABCDEF0123456789ABCDEF".getBytes(StandardCharsets.UTF_8); // 2 chunks

        chunkStore.injectWriteFailures(1, 0); // second chunk write fails
        expectThrows(InjectedWriteError.class,
            () -> service.putObject("fail-bucket", "obj.bin", data), "injected write failure");

        expectThrows(() -> service.getObject("fail-bucket", "obj.bin", null), "no dangling metadata");
    }

    private static void testFailedChunkWriteLeavesTrackedOrphans() {
        reset();
        service.createBucket("orphan-bucket");
        byte[] data = "0123456789ABCDEF0123456789ABCDEF".getBytes(StandardCharsets.UTF_8); // 2 chunks

        chunkStore.injectWriteFailures(1, 1); // first chunk lands, second fails
        expectThrows(InjectedWriteError.class,
            () -> service.putObject("orphan-bucket", "obj.bin", data), "injected write failure");

        assertEquals(1, service.orphanChunkIds.size(), "one orphan tracked");
        assertEquals(16, service.collectOrphanChunks(), "orphan bytes freed");
        assertEquals(0, chunkStore.chunks.size(), "store empty after GC");
    }

    private static void testSuccessfulPutCreatesNoOrphans() {
        reset();
        service.createBucket("clean-bucket");
        service.putObject("clean-bucket", "obj.bin",
            "0123456789ABCDEF0123456789ABCDEF".getBytes(StandardCharsets.UTF_8));
        assertTrue(service.orphanChunkIds.isEmpty(), "no orphans on success");
        assertEquals(0, service.collectOrphanChunks(), "nothing to collect");
    }

    private static void testObjectSpansMultipleChunks() {
        reset();
        service.createBucket("multi-chunk-bucket");
        byte[] data = new byte[64];
        for (int i = 0; i < 64; i++) {
            data[i] = (byte) i;
        }
        String versionId = service.putObject("multi-chunk-bucket", "wide.bin", data);
        assertEquals(4, service.chunkIdsFor("multi-chunk-bucket", "wide.bin", versionId).size(), "4 chunks");
        assertArrayEquals(new byte[]{14, 15, 16, 17, 18},
            service.getObjectWithRange("multi-chunk-bucket", "wide.bin", versionId, 14, 18),
            "range across chunk boundary");
    }

    // --- v2 item 2: integrity checking and scrubber ---

    private static void testCorruptedChunkRaisesIntegrityError() {
        reset();
        service.createBucket("bitrot-bucket");
        service.putObject("bitrot-bucket", "obj.bin", "0123456789ABCDEF".getBytes(StandardCharsets.UTF_8));
        String chunkId = service.chunkIdsFor("bitrot-bucket", "obj.bin", null).get(0);

        chunkStore.corrupt(chunkId);
        expectThrows(ChunkIntegrityError.class,
            () -> service.getObject("bitrot-bucket", "obj.bin", null), "corrupted chunk detected");
    }

    private static void testScrubRepairsCorruptedChunk() {
        reset();
        service.createBucket("scrub-bucket");
        byte[] data = "0123456789ABCDEF".getBytes(StandardCharsets.UTF_8);
        service.putObject("scrub-bucket", "obj.bin", data);
        String chunkId = service.chunkIdsFor("scrub-bucket", "obj.bin", null).get(0);

        chunkStore.corrupt(chunkId);
        assertEquals(1, service.scrub(), "one repair");
        assertArrayEquals(data, service.getObject("scrub-bucket", "obj.bin", null), "data restored");
    }

    private static void testScrubOnCleanStoreRepairsNothing() {
        reset();
        service.createBucket("healthy-bucket");
        service.putObject("healthy-bucket", "obj.bin",
            "0123456789ABCDEF0123456789ABCDEF".getBytes(StandardCharsets.UTF_8));
        assertEquals(0, service.scrub(), "no repairs on clean store");
    }

    // --- v2 item 3: multipart lifecycle expiry ---

    private static long fakeNow = 1_000_000L;

    private static void testExpiredUploadIsRejectedAndSwept() {
        reset();
        fakeNow = 1_000_000L;
        S3StorageService svc = new S3StorageService();
        MultipartUploadManager manager = new MultipartUploadManager(svc, 60_000L, () -> fakeNow);
        svc.createBucket("ttl-bucket");

        String uploadId = manager.initiateMultipartUpload("ttl-bucket", "big.bin");
        manager.uploadPart(uploadId, 1, "0123456789ABCDEF".getBytes(StandardCharsets.UTF_8));

        fakeNow += 61_000L;
        expectThrows(() -> manager.uploadPart(uploadId, 2, "more data".getBytes(StandardCharsets.UTF_8)),
            "expired upload rejected");

        SweepResult result = manager.sweepExpiredUploads();
        assertEquals(List.of(uploadId), result.expiredUploadIds, "expired upload swept");
        assertEquals(16, result.bytesFreed, "part bytes freed");
        assertTrue(manager.uploads.isEmpty(), "no uploads left");
    }

    private static void testFreshUploadSurvivesSweep() {
        reset();
        fakeNow = 1_000_000L;
        S3StorageService svc = new S3StorageService();
        MultipartUploadManager manager = new MultipartUploadManager(svc, 60_000L, () -> fakeNow);
        svc.createBucket("fresh-bucket");

        String uploadId = manager.initiateMultipartUpload("fresh-bucket", "big.bin");
        String etag = manager.uploadPart(uploadId, 1, "0123456789ABCDEF".getBytes(StandardCharsets.UTF_8));

        fakeNow += 30_000L;
        SweepResult result = manager.sweepExpiredUploads();
        assertEquals(0, result.expiredUploadIds.size(), "fresh upload survives");
        assertEquals(0, result.bytesFreed, "nothing freed");
        assertTrue(manager.uploads.containsKey(uploadId), "upload still live");

        String composite = manager.completeMultipartUpload(uploadId, List.of(new CompletedPart(1, etag)));
        assertTrue(composite.endsWith("-1"), "completes normally");
    }

    private static void testNoTtlMeansNoExpiry() {
        reset();
        fakeNow = 1_000_000L;
        S3StorageService svc = new S3StorageService();
        MultipartUploadManager manager = new MultipartUploadManager(svc, null, () -> fakeNow);
        svc.createBucket("no-ttl-bucket");

        String uploadId = manager.initiateMultipartUpload("no-ttl-bucket", "big.bin");
        manager.uploadPart(uploadId, 1, "data".getBytes(StandardCharsets.UTF_8));
        fakeNow += 10_000_000L;
        SweepResult result = manager.sweepExpiredUploads();
        assertEquals(0, result.expiredUploadIds.size(), "no ttl, no expiry");
        assertEquals(0, result.bytesFreed, "nothing freed");
        assertTrue(manager.uploads.containsKey(uploadId), "upload still live");
    }

    private static void testCompletedUploadIsNotSwept() {
        reset();
        fakeNow = 1_000_000L;
        S3StorageService svc = new S3StorageService();
        MultipartUploadManager manager = new MultipartUploadManager(svc, 60_000L, () -> fakeNow);
        svc.createBucket("done-bucket");

        String uploadId = manager.initiateMultipartUpload("done-bucket", "big.bin");
        String etag = manager.uploadPart(uploadId, 1, "0123456789ABCDEF".getBytes(StandardCharsets.UTF_8));
        manager.completeMultipartUpload(uploadId, List.of(new CompletedPart(1, etag)));

        fakeNow += 3_600_000L;
        SweepResult result = manager.sweepExpiredUploads();
        assertEquals(0, result.expiredUploadIds.size(), "completed upload not swept");
        assertArrayEquals("0123456789ABCDEF".getBytes(StandardCharsets.UTF_8),
            svc.getObject("done-bucket", "big.bin", null), "completed object readable");
    }

    // --- v3 item 1: hot-partition key salting (FOLLOW-UPS #1) ---

    private static void testSequentialKeysSpreadAcrossPartitions() {
        PartitionedMetadataStore store = new PartitionedMetadataStore(8);
        for (int i = 0; i < 64; i++) {
            store.put(String.format("logs/2023-10-24/%04d", i), new java.util.ArrayList<>());
        }
        int[] writes = store.writeCounts();
        assertEquals(8, writes.length, "8 partitions");
        int total = 0;
        int used = 0;
        for (int w : writes) {
            total += w;
            if (w > 0) {
                used++;
            }
        }
        assertEquals(64, total, "every write counted");
        assertTrue(used >= 4, "sequential keys spread across partitions, used=" + used);
    }

    private static void testSameKeyAlwaysRoutesToTheSamePartition() {
        PartitionedMetadataStore store = new PartitionedMetadataStore(8);
        store.put("k", new java.util.ArrayList<>());
        store.put("k", new java.util.ArrayList<>());
        int[] writes = store.writeCounts();
        int total = 0;
        int used = 0;
        for (int w : writes) {
            total += w;
            if (w > 0) {
                used++;
            }
        }
        assertEquals(2, total, "both writes counted");
        assertEquals(1, used, "same key, same partition");
        assertTrue(store.containsKey("k"), "key readable");
        store.remove("k");
        assertTrue(!store.containsKey("k"), "key removed");
    }

    private static void testServiceRoutesMetadataThroughPartitions() {
        S3StorageService svc = new S3StorageService();
        svc.createBucket("p-bucket");
        for (int i = 0; i < 32; i++) {
            svc.putObject("p-bucket", String.format("seq/%02d", i), new byte[]{120});
        }
        int[] writes = svc.partitionWriteCounts("p-bucket");
        int total = 0;
        int used = 0;
        for (int w : writes) {
            total += w;
            if (w > 0) {
                used++;
            }
        }
        assertEquals(32, total, "every put counted");
        assertTrue(used >= 4, "writes spread, used=" + used);
        for (int i = 0; i < 32; i++) {
            assertArrayEquals(new byte[]{120},
                svc.getObject("p-bucket", String.format("seq/%02d", i), null), "object readable");
        }
    }

    private static void testInvalidPartitionCountRejected() {
        expectThrows(() -> new PartitionedMetadataStore(0), "zero partitions rejected");
    }

    // --- v3 item 2: cross-region replication (FOLLOW-UPS #4) ---

    private static S3StorageService source;
    private static S3StorageService replica;
    private static ReplicationWorker worker;

    private static void resetReplication() {
        source = new S3StorageService();
        replica = new S3StorageService(new ErasureCodedChunkStore(),
            S3StorageService.DEFAULT_CHUNK_SIZE, S3StorageService.DEFAULT_METADATA_PARTITIONS, false);
        worker = new ReplicationWorker(source, replica);
        source.createBucket("b");
    }

    private static void testPutEmitsReplicationEvent() {
        resetReplication();
        String versionId = source.putObject("b", "k", "data".getBytes(StandardCharsets.UTF_8));
        assertEquals(1, source.replicationLog.size(), "one event queued");
        ReplicationEvent event = source.replicationLog.get(0);
        assertEquals("b", event.bucketName, "event bucket");
        assertEquals("k", event.key, "event key");
        assertEquals(versionId, event.versionId, "event version");
        assertArrayEquals("data".getBytes(StandardCharsets.UTF_8), event.data, "event data");
    }

    private static void testWorkerReplicatesObjectToReplica() {
        resetReplication();
        source.putObject("b", "k", "replicated!".getBytes(StandardCharsets.UTF_8));
        assertEquals(1, worker.drain(), "one event applied");
        assertEquals(1, worker.eventsApplied, "applied count");
        assertEquals(0, source.replicationLog.size(), "log drained");
        assertArrayEquals("replicated!".getBytes(StandardCharsets.UTF_8),
            replica.getObject("b", "k", null), "replica serves the object");
    }

    private static void testFailedEventStaysQueuedAndRetries() {
        resetReplication();
        source.putObject("b", "k", "v1".getBytes(StandardCharsets.UTF_8));
        replica.chunkStore.injectWriteFailures(1, 0);
        assertEquals(0, worker.drain(), "nothing applied during replica failure");
        assertEquals(1, source.replicationLog.size(), "event not lost");

        assertEquals(1, worker.drain(), "retry applies");
        assertArrayEquals("v1".getBytes(StandardCharsets.UTF_8),
            replica.getObject("b", "k", null), "replica has the object");
    }

    private static void testReplicaDoesNotReEmitEvents() {
        resetReplication();
        source.putObject("b", "k", "no-cascade".getBytes(StandardCharsets.UTF_8));
        worker.drain();
        assertEquals(0, replica.replicationLog.size(), "replication does not cascade");
    }

    private static void testWorkerCreatesMissingBucketOnReplica() {
        resetReplication();
        source.createBucket("new-bucket");
        source.putObject("new-bucket", "k", new byte[]{120});
        assertEquals(1, worker.drain(), "event applied");
        assertArrayEquals(new byte[]{120},
            replica.getObject("new-bucket", "k", null), "bucket created and object served");
    }

    private static void testMultipartCompletionReplicates() {
        resetReplication();
        MultipartUploadManager manager = new MultipartUploadManager(source);
        String uploadId = manager.initiateMultipartUpload("b", "big.bin");
        String etag1 = manager.uploadPart(uploadId, 1, "Part 1 Data ".getBytes(StandardCharsets.UTF_8));
        String etag2 = manager.uploadPart(uploadId, 2, "Part 2 Data".getBytes(StandardCharsets.UTF_8));
        manager.completeMultipartUpload(uploadId,
            List.of(new CompletedPart(1, etag1), new CompletedPart(2, etag2)));
        assertEquals(1, worker.drain(), "one event applied");
        assertArrayEquals("Part 1 Data Part 2 Data".getBytes(StandardCharsets.UTF_8),
            replica.getObject("b", "big.bin", null), "multipart object replicated");
    }

    private static void testFailingEventDoesNotBlockHealthyEvents() {
        // No head-of-line blocking: the healthy event behind a failing
        // one still applies in the same drain.
        resetReplication();
        source.putObject("b", "k1", "0123456789ABCDEF0123456789ABCDEF".getBytes(StandardCharsets.UTF_8));
        source.putObject("b", "k2", "ok".getBytes(StandardCharsets.UTF_8));
        // k1's SECOND chunk write fails on the replica; k2 is fine.
        replica.chunkStore.injectWriteFailures(1, 1);
        assertEquals(1, worker.drain(), "healthy event applied despite failing one ahead");
        assertArrayEquals("ok".getBytes(StandardCharsets.UTF_8),
            replica.getObject("b", "k2", null), "k2 replicated");
        assertEquals(1, source.replicationLog.size(), "k1 queued for retry");
        assertEquals("k1", source.replicationLog.get(0).key, "k1 still queued");
        assertEquals(1, source.replicationLog.get(0).attempts, "attempt counted");
    }

    private static void testPermanentFailureDeadLettersAfterMaxAttempts() {
        resetReplication();
        source.putObject("b", "bad", "0123456789ABCDEF0123456789ABCDEF".getBytes(StandardCharsets.UTF_8));
        replica.chunkStore.injectWriteFailures(99, 1);
        assertEquals(0, worker.drain(), "attempt 1");
        assertEquals(0, worker.drain(), "attempt 2");
        assertEquals(0, worker.drain(), "attempt 3 -> dead letter");
        assertEquals(1, worker.eventsDeadLettered, "dead-letter counter");
        assertEquals(1, worker.deadLetters.size(), "dead-letter list");
        assertEquals("bad", worker.deadLetters.get(0).key, "dead-lettered event");
        assertEquals(0, source.replicationLog.size(), "log drained of the bad event");
        // The region is not stalled: the next healthy event still applies.
        replica.chunkStore.injectWriteFailures(0, 0);
        source.putObject("b", "good", new byte[]{120});
        assertEquals(1, worker.drain(), "healthy event applies after dead-lettering");
    }

    private static void testDeleteReplicatesToReplica() {
        resetReplication();
        source.putObject("b", "k", "v1".getBytes(StandardCharsets.UTF_8));
        worker.drain();
        assertArrayEquals("v1".getBytes(StandardCharsets.UTF_8),
            replica.getObject("b", "k", null), "object replicated");

        source.deleteObject("b", "k");
        assertEquals(1, source.replicationLog.size(), "delete event queued");
        assertEquals("delete", source.replicationLog.get(0).op, "delete op");
        assertEquals(1, worker.drain(), "delete applied");
        expectThrows(() -> replica.getObject("b", "k", null), "deleted on replica");
    }

    private static void testVersionedDeleteIsNotReplicated() {
        // Documented scope: versioned deletes do not replicate, because
        // the replica assigns its own version ids.
        resetReplication();
        String v1 = source.putObject("b", "k", "v1".getBytes(StandardCharsets.UTF_8));
        source.putObject("b", "k", "v2".getBytes(StandardCharsets.UTF_8));
        worker.drain();
        source.deleteObject("b", "k", v1);
        assertEquals(0, source.replicationLog.size(), "no event for versioned delete");
        assertArrayEquals("v2".getBytes(StandardCharsets.UTF_8),
            replica.getObject("b", "k", null), "replica still serves latest");
    }

    // --- v3 item 3: erasure-coded chunk store (PITFALLS #3) ---

    private static ErasureCodedChunkStore ecStore;
    private static S3StorageService ecService;

    private static void resetEc() {
        ecStore = new ErasureCodedChunkStore();
        ecService = new S3StorageService(ecStore, S3StorageService.DEFAULT_CHUNK_SIZE);
        ecService.createBucket("ec-bucket");
    }

    private static byte[] range64() {
        byte[] data = new byte[64];
        for (int i = 0; i < 64; i++) {
            data[i] = (byte) i;
        }
        return data;
    }

    private static List<String> putEc(byte[] data) {
        ecService.putObject("ec-bucket", "obj.bin", data);
        return ecService.chunkIdsFor("ec-bucket", "obj.bin", null);
    }

    private static void testFullGroupStoresTwoParityChunksAt15xOverhead() {
        resetEc();
        putEc(range64()); // 4 chunks = one full parity group
        assertEquals(6, ecStore.chunks.size(), "4 data + 2 parity");
        assertEquals(1.5, ecStore.storageOverhead(), "1.5x overhead");
    }

    private static void testGetRoundtripReadsThroughEcStore() {
        resetEc();
        byte[] data = range64();
        putEc(data);
        assertArrayEquals(data, ecService.getObject("ec-bucket", "obj.bin", null), "roundtrip");
    }

    private static void testSingleChunkLossIsReconstructedOnGet() {
        resetEc();
        byte[] data = range64();
        List<String> chunkIds = putEc(data);
        ecStore.lose(chunkIds.get(2)); // total loss, not just bitrot
        assertTrue(!ecStore.chunks.containsKey(chunkIds.get(2)), "chunk gone");

        // The read self-heals from pair-mate + parity.
        assertArrayEquals(data, ecService.getObject("ec-bucket", "obj.bin", null), "reconstructed read");
        assertTrue(ecStore.chunks.containsKey(chunkIds.get(2)), "chunk re-stored");
    }

    private static void testScrubRepairsCorruptedChunkViaParity() {
        resetEc();
        byte[] data = range64();
        List<String> chunkIds = putEc(data);
        ecStore.corrupt(chunkIds.get(0));

        assertEquals(1, ecService.scrub(), "one repair");
        assertEquals(0, ecStore.scrubUnrecoverable, "nothing unrecoverable");
        assertArrayEquals(data, ecService.getObject("ec-bucket", "obj.bin", null), "data restored");
    }

    private static void testScrubOnCleanEcStoreRepairsNothing() {
        resetEc();
        putEc(range64());
        assertEquals(0, ecService.scrub(), "no repairs on clean store");
    }

    private static void testSamePairDoubleLossIsUnrecoverable() {
        // Documented limitation: the pairwise parity covers exactly one
        // loss per pair; losing BOTH chunks of a pair loses the data.
        resetEc();
        byte[] data = range64();
        List<String> chunkIds = putEc(data);
        ecStore.lose(chunkIds.get(0));
        ecStore.lose(chunkIds.get(1)); // same parity pair

        expectThrows(ChunkIntegrityError.class,
            () -> ecService.getObject("ec-bucket", "obj.bin", null), "pair double-loss unrecoverable");
        ecService.scrub();
        assertTrue(ecStore.scrubUnrecoverable >= 1, "unrecoverable counted");

        // The OTHER pair is still fully intact and readable on its own.
        assertArrayEquals(Arrays.copyOfRange(data, 32, 48), ecStore.get(chunkIds.get(2)), "other pair intact");
    }

    private static void testDifferentPairDoubleLossStillRecovers() {
        resetEc();
        byte[] data = range64();
        List<String> chunkIds = putEc(data);
        ecStore.lose(chunkIds.get(0)); // pair 0
        ecStore.lose(chunkIds.get(2)); // pair 1
        assertArrayEquals(data, ecService.getObject("ec-bucket", "obj.bin", null), "both pairs self-heal");
    }

    private static void testOrphanGcFreesParityChunksToo() {
        resetEc();
        byte[] data = "0123456789ABCDEF0123456789ABCDEF".getBytes(StandardCharsets.UTF_8); // 2 chunks
        ecStore.injectWriteFailures(1, 1); // first chunk lands, second fails
        expectThrows(InjectedWriteError.class,
            () -> ecService.putObject("ec-bucket", "obj.bin", data), "injected write failure");

        // The orphan chunk is a trailing singleton pair: parity is a copy.
        assertEquals(2, ecStore.chunks.size(), "orphan + parity copy");
        assertEquals(32, ecService.collectOrphanChunks(), "data + parity freed");
        assertEquals(0, ecStore.chunks.size(), "store empty after GC");
    }

    private static void testInvalidGroupSizeRejected() {
        expectThrows(() -> new ErasureCodedChunkStore(3), "odd group size rejected");
    }

    private static void testFreedChunkIsNeverResurrected() {
        // Retention-safe delete: a freed chunk must stay gone through GET
        // and scrub, and its bytes must no longer feed any parity.
        resetEc();
        List<String> chunkIds = putEc(range64());
        ecStore.free(List.of(chunkIds.get(0)));

        expectThrows(() -> ecStore.get(chunkIds.get(0)), "freed chunk stays gone");
        assertEquals(0, ecService.scrub(), "no 'repair' resurrection");
        assertTrue(!ecStore.chunks.containsKey(chunkIds.get(0)), "still gone after scrub");
        expectThrows(() -> ecStore.get(chunkIds.get(0)), "freed chunk stays gone after scrub");
    }

    private static void testSurvivingPairMemberStillProtectedAfterFree() {
        resetEc();
        byte[] data = range64();
        List<String> chunkIds = putEc(data);
        ecStore.free(List.of(chunkIds.get(0))); // pair 0 reduced to chunk 1
        ecStore.lose(chunkIds.get(1)); // then the survivor is LOST

        // The parity was rewritten as a copy of the survivor at free
        // time, so chunk 1 still reconstructs.
        assertArrayEquals(Arrays.copyOfRange(data, 16, 32), ecStore.get(chunkIds.get(1)), "survivor reconstructs");
        expectThrows(() -> ecStore.get(chunkIds.get(0)), "freed chunk still gone");
    }

    private static void testFreedGroupDropsAllBookkeeping() {
        resetEc();
        putEc("0123456789ABCDEF0123456789ABCDEF".getBytes(StandardCharsets.UTF_8)); // 2 chunks, 1 group
        List<String> chunkIds = ecService.chunkIdsFor("ec-bucket", "obj.bin", null);
        ecStore.free(chunkIds);
        assertEquals(0, ecStore.chunks.size(), "store empty");
    }

    // --- assertion helpers (mirror v1/v2 main-style tests) ---

    private interface ThrowingRunnable {
        void run();
    }

    private static void expectThrows(ThrowingRunnable r, String message) {
        expectThrows(IllegalArgumentException.class, r, message);
    }

    private static void expectThrows(Class<? extends RuntimeException> type, ThrowingRunnable r, String message) {
        try {
            r.run();
        } catch (RuntimeException e) {
            if (type.isInstance(e)) {
                return;
            }
            throw new AssertionError(message + " - wrong exception type: " + e.getClass().getSimpleName());
        }
        throw new AssertionError(message + " - expected " + type.getSimpleName() + " but nothing was thrown");
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null && actual == null) return;
        if (expected != null && expected.equals(actual)) return;
        throw new AssertionError(message + " - Expected: " + expected + ", Actual: " + actual);
    }

    private static void assertArrayEquals(byte[] expected, byte[] actual, String message) {
        if (!Arrays.equals(expected, actual)) {
            throw new AssertionError(message + " - Arrays not equal");
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
