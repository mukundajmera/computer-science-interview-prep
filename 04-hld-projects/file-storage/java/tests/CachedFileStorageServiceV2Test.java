package filestorage.v2;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CachedFileStorageServiceV2Test {

    // Test doubles (hand-rolled: no mocking framework in the tree)
    static class MapCache implements Cache<String, FileMetadataCache> {
        final Map<String, FileMetadataCache> map = new HashMap<>();
        long lastTtl = -1;
        public FileMetadataCache get(String key) { return map.get(key); }
        public void put(String key, FileMetadataCache value, long ttlSeconds) {
            map.put(key, value);
            lastTtl = ttlSeconds;
        }
        public void invalidate(String key) { map.remove(key); }
        public boolean exists(String key) { return map.containsKey(key); }
    }

    static class MapMetadataRepository implements FileMetadataRepository {
        final Map<String, FileMetadataCache> data = new HashMap<>();
        int replicaReads = 0;
        public FileMetadataCache save(FileMetadataCache metadata) {
            data.put(metadata.getFileId(), metadata);
            return metadata;
        }
        public FileMetadataCache findById(String fileId) { return data.get(fileId); }
        int primaryListReads = 0;
        int replicaListReads = 0;
        public List<FileMetadataCache> findByFolderId(String folderId) {
            primaryListReads++;
            return new ArrayList<>();
        }
        public void delete(String fileId) { data.remove(fileId); }
        public FileMetadataCache findByIdFromReplica(String fileId) {
            replicaReads++;
            return data.get(fileId);
        }
        public List<FileMetadataCache> findByFolderIdFromReplica(String folderId) {
            replicaListReads++;
            return new ArrayList<>();
        }
    }

    static class FakeCdn implements CDNService {
        final List<String> invalidated = new ArrayList<>();
        final List<String> signed = new ArrayList<>();
        public String getSignedUrl(String fileId, long expirySeconds) {
            signed.add(fileId + ":" + expirySeconds);
            return "cdn:" + fileId;
        }
        public void invalidateCache(String fileId) { invalidated.add(fileId); }
        public void warmCache(String fileId, String objectStorageUrl) {}
    }

    static class FakeChunkManager implements ChunkManager {
        int lastChunkSize = -1;
        ChunkStatus status;
        final List<String> completed = new ArrayList<>();
        final List<String> uploadedChunks = new ArrayList<>();
        public String initiateChunkedUpload(String fileId, long totalSize, int chunkSize) {
            lastChunkSize = chunkSize;
            return "upload-1";
        }
        public void uploadChunk(String uploadId, int chunkNumber, byte[] data) {
            uploadedChunks.add(uploadId + ":" + chunkNumber + ":" + data.length);
        }
        public void completeChunkedUpload(String uploadId) { completed.add(uploadId); }
        public void abortChunkedUpload(String uploadId) {}
        public ChunkStatus getUploadStatus(String uploadId) { return status; }
    }

    private static FileMetadataCache meta(String id, long size) {
        return new FileMetadataCache(id, "f.txt", size, "text/plain", null);
    }

    private static CachedFileStorageService service(MapMetadataRepository repo, MapCache cache,
                                                    FakeCdn cdn, FakeChunkManager chunks) {
        return new CachedFileStorageService(repo, cache, cdn, chunks);
    }

    // 1. Cache-aside read: a miss loads from the read replica once, populates the
    //    cache, and the second read is served from the cache.
    @Test
    public void cacheAsideReadPopulatesCacheAndServesSecondReadFromCache() {
        MapMetadataRepository repo = new MapMetadataRepository();
        repo.data.put("f1", meta("f1", 10));
        MapCache cache = new MapCache();
        CachedFileStorageService svc = service(repo, cache, new FakeCdn(), new FakeChunkManager());

        FileMetadataCache first = svc.getFileMetadata("f1");
        FileMetadataCache second = svc.getFileMetadata("f1");

        assertSame(first, second);
        assertEquals(1, repo.replicaReads);
        assertTrue(cache.exists("f1"));
    }

    // 2. Edge: a replica null (unknown file) is never written to the cache (no
    //    negative caching; the containsKey assertion pins the write side), so
    //    every lookup re-reads the replica.
    @Test
    public void missingMetadataIsNotCachedAndLookupRepeatsReplicaRead() {
        MapMetadataRepository repo = new MapMetadataRepository();
        MapCache cache = new MapCache();
        CachedFileStorageService svc = service(repo, cache, new FakeCdn(), new FakeChunkManager());

        assertNull(svc.getFileMetadata("ghost"));
        assertNull(svc.getFileMetadata("ghost"));
        assertEquals(2, repo.replicaReads);
        assertFalse(cache.map.containsKey("ghost"));
    }

    // 3. Cache entries are written with the 1-hour metadata TTL.
    @Test
    public void cacheEntriesAreWrittenWithOneHourTtl() {
        MapMetadataRepository repo = new MapMetadataRepository();
        repo.data.put("f1", meta("f1", 10));
        MapCache cache = new MapCache();
        CachedFileStorageService svc = service(repo, cache, new FakeCdn(), new FakeChunkManager());

        svc.getFileMetadata("f1");
        assertEquals(3600L, cache.lastTtl);
    }

    // 4. Failure case: a download URL for an unknown file throws.
    @Test
    public void downloadUrlForUnknownFileThrows() {
        MapMetadataRepository repo = new MapMetadataRepository();
        CachedFileStorageService svc = service(repo, new MapCache(), new FakeCdn(), new FakeChunkManager());

        RuntimeException e = assertThrows(RuntimeException.class, () -> svc.getDownloadUrl("ghost"));
        assertTrue(e.getMessage().contains("ghost"));
    }

    // 5. deleteFile invalidates both caches and removes the metadata row, so a
    //    subsequent read misses everywhere.
    @Test
    public void deleteFileInvalidatesCachesAndDeletesMetadata() {
        MapMetadataRepository repo = new MapMetadataRepository();
        repo.data.put("f1", meta("f1", 10));
        MapCache cache = new MapCache();
        FakeCdn cdn = new FakeCdn();
        CachedFileStorageService svc = service(repo, cache, cdn, new FakeChunkManager());

        svc.getFileMetadata("f1"); // populate cache
        svc.deleteFile("f1", "u1");

        assertFalse(cache.exists("f1"));
        assertEquals(Arrays.asList("f1"), cdn.invalidated);
        assertNull(repo.findById("f1"));
    }

    // 6. completeChunkedUpload stores metadata derived from the upload status and
    //    caches it, so an immediate read does not touch the replica. Content type
    //    is detected from the file extension.
    @Test
    public void completeChunkedUploadStoresAndCachesDetectedMetadata() {
        MapMetadataRepository repo = new MapMetadataRepository();
        MapCache cache = new MapCache();
        FakeChunkManager chunks = new FakeChunkManager();
        chunks.status = new ChunkStatus("upload-1", Arrays.asList(1, 2), new ArrayList<>(), 1234L, 999L);
        CachedFileStorageService svc = service(repo, cache, new FakeCdn(), chunks);

        FileMetadataCache stored = svc.completeChunkedUpload("upload-1", "report.pdf", "u1", "folder-1");

        assertEquals(Arrays.asList("upload-1"), chunks.completed);
        assertEquals("report.pdf", stored.getFileName());
        // Stored size must come from the upload's total size, not the uploaded size
        // (they differ in the fake status on purpose).
        assertEquals(1234L, stored.getSize());
        assertEquals("application/pdf", stored.getContentType());
        assertSame(stored, repo.findById("upload-1"));
        assertTrue(cache.exists("upload-1"));
        assertEquals(0, repo.replicaReads);

        assertEquals("image/jpeg", svc.completeChunkedUpload("upload-1", "photo.jpg", "u1", "folder-1").getContentType());
        assertEquals("image/jpeg", svc.completeChunkedUpload("upload-1", "photo.jpeg", "u1", "folder-1").getContentType());
        assertEquals("image/png", svc.completeChunkedUpload("upload-1", "image.png", "u1", "folder-1").getContentType());
        assertEquals("video/mp4", svc.completeChunkedUpload("upload-1", "clip.mp4", "u1", "folder-1").getContentType());
        assertEquals("text/plain", svc.completeChunkedUpload("upload-1", "notes.txt", "u1", "folder-1").getContentType());
        FileMetadataCache unknownType = svc.completeChunkedUpload("upload-1", "archive.xyz", "u1", "folder-1");
        assertEquals("application/octet-stream", unknownType.getContentType());
    }

    // 7. initiateChunkedUpload uses the 5MB default chunk size when the request
    //    leaves it at zero, and respects an explicit chunk size.
    @Test
    public void initiateChunkedUploadDefaultsChunkSize() {
        FakeChunkManager chunks = new FakeChunkManager();
        CachedFileStorageService svc =
            service(new MapMetadataRepository(), new MapCache(), new FakeCdn(), chunks);

        svc.initiateChunkedUpload(new ChunkedUploadRequest("a.bin", 100L, "application/octet-stream", 0, "u1", null));
        assertEquals(5 * 1024 * 1024, chunks.lastChunkSize);

        svc.initiateChunkedUpload(new ChunkedUploadRequest("a.bin", 100L, "application/octet-stream", 1024, "u1", null));
        assertEquals(1024, chunks.lastChunkSize);
    }

    // 8. A successful download URL comes from the CDN service with the 1-hour
    //    expiry, is flagged as a CDN URL, and expires about an hour out.
    @Test
    public void downloadUrlUsesCdnSignedUrlWithOneHourExpiry() {
        MapMetadataRepository repo = new MapMetadataRepository();
        repo.data.put("f1", meta("f1", 10));
        FakeCdn cdn = new FakeCdn();
        CachedFileStorageService svc = service(repo, new MapCache(), cdn, new FakeChunkManager());

        long before = System.currentTimeMillis();
        DownloadResponse response = svc.getDownloadUrl("f1");
        long after = System.currentTimeMillis();

        assertEquals("cdn:f1", response.getDownloadUrl());
        assertTrue(response.isCdnUrl());
        assertEquals(Arrays.asList("f1:3600"), cdn.signed);
        assertTrue(response.getExpiresAt() >= before + 3600_000L
            && response.getExpiresAt() <= after + 3600_000L);
        assertEquals("text/plain", response.getHeaders().get("Content-Type"));
        assertEquals("attachment; filename=\"f.txt\"", response.getHeaders().get("Content-Disposition"));
    }

    // 9. listFiles reads from the read replica, not the primary.
    @Test
    public void listFilesReadsFromReplica() {
        MapMetadataRepository repo = new MapMetadataRepository();
        CachedFileStorageService svc = service(repo, new MapCache(), new FakeCdn(), new FakeChunkManager());

        svc.listFiles("folder-1");
        assertEquals(1, repo.replicaListReads);
        assertEquals(0, repo.primaryListReads);
    }

    // 10. getUploadProgress returns exactly what the chunk manager reports, and
    //     uploadChunk delegates to the manager.
    @Test
    public void uploadProgressAndUploadChunkDelegateToManager() {
        FakeChunkManager chunks = new FakeChunkManager();
        chunks.status = new ChunkStatus("upload-1", Arrays.asList(1), Arrays.asList(2), 200L, 100L);
        CachedFileStorageService svc =
            service(new MapMetadataRepository(), new MapCache(), new FakeCdn(), chunks);

        assertSame(chunks.status, svc.getUploadProgress("upload-1"));

        svc.uploadChunk("upload-1", 2, new byte[50]);
        assertEquals(Arrays.asList("upload-1:2:50"), chunks.uploadedChunks);
    }
}
