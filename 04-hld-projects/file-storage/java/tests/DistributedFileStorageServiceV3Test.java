package filestorage.v3;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DistributedFileStorageServiceV3Test {

    // Test doubles (hand-rolled: no mocking framework in the tree)
    static class FakeGeoRouter implements GeoRouter {
        String nearest = "us";
        String userRegion = "us";
        List<String> targets = new ArrayList<>();
        final List<String> determineRegionCalls = new ArrayList<>();
        public String determineRegion(String userId) {
            determineRegionCalls.add(userId);
            return userRegion;
        }
        public String getNearestRegion(String clientIp) { return nearest; }
        public List<String> getReplicationTargets(String primaryRegion) { return targets; }
    }

    static class FakeReplicator implements CrossRegionReplicator {
        final List<String> calls = new CopyOnWriteArrayList<>();
        ReplicationStatus status;
        public void replicateMetadata(String fileId, String sourceRegion, String targetRegion) {
            calls.add("meta:" + fileId + ":" + sourceRegion + "->" + targetRegion);
        }
        public void replicateBlob(String fileId, String sourceRegion, String targetRegion) {
            calls.add("blob:" + fileId + ":" + sourceRegion + "->" + targetRegion);
        }
        public ReplicationStatus getReplicationStatus(String fileId) { return status; }
    }

    static class FakeLock implements DistributedLock {
        boolean acquireResult = true;
        final List<String> released = new ArrayList<>();
        public boolean acquire(String lockKey, long timeoutMs) { return acquireResult; }
        public void release(String lockKey) { released.add(lockKey); }
        public boolean extend(String lockKey, long additionalTimeMs) { return true; }
    }

    static class FakeEventBus implements EventBus {
        final List<String> topics = new ArrayList<>();
        final List<FileEvent> events = new ArrayList<>();
        final Map<String, EventHandler> handlers = new HashMap<>();
        public void publish(String topic, FileEvent event) {
            topics.add(topic);
            events.add(event);
        }
        public void subscribe(String topic, EventHandler handler) { handlers.put(topic, handler); }
    }

    private static DistributedFileStorageService service(FakeGeoRouter geo, FakeReplicator repl,
                                                         FakeLock lock, FakeEventBus bus) {
        return new DistributedFileStorageService(geo, repl, lock, bus, new ConflictResolver(), "us");
    }

    private static FileVersion version(int number, long modifiedAt) {
        return new FileVersion("ver" + number, "f1", number, 1L, "c" + number, "u1", modifiedAt, "us");
    }

    // 1. LAST_WRITE_WINS resolves to the version with the greatest modifiedAt.
    @Test
    public void lastWriteWinsPicksNewestVersion() {
        ConflictResolver resolver = new ConflictResolver();
        FileVersion winner = resolver.resolveConflict(
            Arrays.asList(version(1, 100L), version(2, 300L), version(3, 200L)),
            ConflictResolver.ResolutionStrategy.LAST_WRITE_WINS);
        assertEquals(2, winner.getVersionNumber());
    }

    // 2. FIRST_WRITE_WINS resolves to the oldest version; an empty conflict set
    //    resolves to null (edge case).
    @Test
    public void firstWriteWinsPicksOldestAndEmptySetIsNull() {
        ConflictResolver resolver = new ConflictResolver();
        FileVersion winner = resolver.resolveConflict(
            Arrays.asList(version(2, 300L), version(1, 100L)),
            ConflictResolver.ResolutionStrategy.FIRST_WRITE_WINS);
        assertEquals(1, winner.getVersionNumber());
        assertNull(resolver.resolveConflict(new ArrayList<>(),
            ConflictResolver.ResolutionStrategy.LAST_WRITE_WINS));
    }

    // 3. ReplicationStatus is fully replicated only when every region is COMPLETED.
    @Test
    public void replicationStatusFullyReplicatedOnlyWhenAllCompleted() {
        Map<String, ReplicationStatus.Status> all = new HashMap<>();
        all.put("us", ReplicationStatus.Status.COMPLETED);
        all.put("eu", ReplicationStatus.Status.COMPLETED);
        assertTrue(new ReplicationStatus("f1", all).isFullyReplicated());

        Map<String, ReplicationStatus.Status> partial = new HashMap<>();
        partial.put("us", ReplicationStatus.Status.COMPLETED);
        partial.put("eu", ReplicationStatus.Status.PENDING);
        assertFalse(new ReplicationStatus("f1", partial).isFullyReplicated());
    }

    // 4. Failure case: when the upload lock cannot be acquired, uploadFile throws
    //    and publishes no event; the lock is never released because it was never
    //    held.
    @Test
    public void uploadFileWithoutLockThrowsAndPublishesNothing() {
        FakeLock lock = new FakeLock();
        lock.acquireResult = false;
        FakeEventBus bus = new FakeEventBus();
        DistributedFileStorageService svc =
            service(new FakeGeoRouter(), new FakeReplicator(), lock, bus);

        assertThrows(RuntimeException.class,
            () -> svc.uploadFile("u1", "a.txt", new byte[]{1}, null));
        assertTrue(bus.events.isEmpty());
        assertTrue(lock.released.isEmpty());
    }

    // 5. A successful upload creates version 1 with the content checksum, publishes
    //    a FILE_UPLOADED event, and releases the lock.
    @Test
    public void uploadFilePublishesEventAndReleasesLock() {
        FakeLock lock = new FakeLock();
        FakeEventBus bus = new FakeEventBus();
        DistributedFileStorageService svc =
            service(new FakeGeoRouter(), new FakeReplicator(), lock, bus);

        byte[] content = new byte[]{1, 2, 3};
        FileVersion version = svc.uploadFile("u1", "a.txt", content, null);

        assertEquals(1, version.getVersionNumber());
        assertEquals(String.valueOf(java.util.Arrays.hashCode(content)), version.getChecksum());
        assertEquals(1, bus.events.size());
        FileEvent event = bus.events.get(0);
        assertEquals(FileEvent.EventType.FILE_UPLOADED, event.getType());
        assertEquals("u1", event.getUserId());
        assertEquals("us", event.getRegion());
        assertEquals(Arrays.asList("upload:u1:a.txt"), lock.released);
    }

    // 6. updateFile currently fetches the current version from a placeholder that
    //    returns null, so any update throws a NullPointerException before the
    //    checksum check; the lock is still released. The NPE is a known defect
    //    (the placeholder getCurrentVersion returns null), pinned as current
    //    behavior; update this test when getCurrentVersion is implemented.
    @Test
    public void updateFileThrowsOnPlaceholderVersionAndReleasesLock() {
        FakeLock lock = new FakeLock();
        DistributedFileStorageService svc =
            service(new FakeGeoRouter(), new FakeReplicator(), lock, new FakeEventBus());

        assertThrows(NullPointerException.class,
            () -> svc.updateFile("f1", "u1", new byte[]{1}, "checksum"));
        assertEquals(Arrays.asList("update:f1"), lock.released);
    }

    // 7. Sharing across regions replicates both metadata and blob to the target
    //    region and publishes a FILE_SHARED event.
    @Test
    public void shareFileAcrossRegionsReplicatesMetadataAndBlob() {
        FakeGeoRouter geo = new FakeGeoRouter();
        geo.userRegion = "eu";
        FakeReplicator repl = new FakeReplicator();
        FakeEventBus bus = new FakeEventBus();
        DistributedFileStorageService svc = service(geo, repl, new FakeLock(), bus);

        ShareResult result = svc.shareFile("f1", "owner", "friend", SharePermission.VIEW);

        assertEquals(Arrays.asList("friend"), geo.determineRegionCalls);
        assertEquals(Arrays.asList("meta:f1:us->eu", "blob:f1:us->eu"), repl.calls);
        assertEquals(1, bus.events.size());
        FileEvent event = bus.events.get(0);
        assertEquals(FileEvent.EventType.FILE_SHARED, event.getType());
        assertEquals("f1", event.getFileId());
        assertEquals("owner", event.getUserId());
        assertEquals("us", event.getRegion());
        assertEquals("friend", event.getMetadata().get("targetUser"));
        assertEquals("VIEW", event.getMetadata().get("permission"));
        assertEquals("friend", result.getSharedWith());
    }

    // 8. Sharing within the same region skips replication entirely.
    @Test
    public void shareFileWithinSameRegionSkipsReplication() {
        FakeGeoRouter geo = new FakeGeoRouter();
        geo.userRegion = "us";
        FakeReplicator repl = new FakeReplicator();
        DistributedFileStorageService svc = service(geo, repl, new FakeLock(), new FakeEventBus());

        svc.shareFile("f1", "owner", "friend", SharePermission.EDIT);
        assertTrue(repl.calls.isEmpty());
    }

    // 9. downloadFile falls back to the primary region when the file is not fully
    //    replicated in the nearest region (including when no status exists).
    @Test
    public void downloadFallsBackToPrimaryRegionWhenNearestNotReplicated() {
        FakeGeoRouter geo = new FakeGeoRouter();
        geo.nearest = "eu";
        FakeReplicator repl = new FakeReplicator();
        Map<String, ReplicationStatus.Status> onlyUs = new HashMap<>();
        onlyUs.put("us", ReplicationStatus.Status.COMPLETED);
        repl.status = new ReplicationStatus("f1", onlyUs);
        DistributedFileStorageService svc = service(geo, repl, new FakeLock(), new FakeEventBus());

        assertEquals("us", svc.downloadFile("f1", "1.2.3.4").getRegion());

        repl.status = null;
        assertEquals("us", svc.downloadFile("f1", "1.2.3.4").getRegion());
    }

    // 10. downloadFile serves from the nearest region when the file is fully
    //     replicated there.
    @Test
    public void downloadServesFromNearestRegionWhenReplicated() {
        FakeGeoRouter geo = new FakeGeoRouter();
        geo.nearest = "eu";
        FakeReplicator repl = new FakeReplicator();
        Map<String, ReplicationStatus.Status> both = new HashMap<>();
        both.put("us", ReplicationStatus.Status.COMPLETED);
        both.put("eu", ReplicationStatus.Status.COMPLETED);
        repl.status = new ReplicationStatus("f1", both);
        DistributedFileStorageService svc = service(geo, repl, new FakeLock(), new FakeEventBus());

        DownloadResult result = svc.downloadFile("f1", "1.2.3.4");
        assertEquals("eu", result.getRegion());
        assertTrue(result.getDownloadUrl().contains("eu.storage.example.com"));
    }

    // 11. uploadFile triggers async replication to every target the geo router
    //     returns (the fake replicator records the calls; polled briefly because
    //     replication runs on a background thread).
    @Test
    public void uploadFileTriggersAsyncReplicationToTargets() throws Exception {
        FakeGeoRouter geo = new FakeGeoRouter();
        geo.targets = Arrays.asList("eu");
        FakeReplicator repl = new FakeReplicator();
        FakeLock lock = new FakeLock();
        DistributedFileStorageService svc =
            service(geo, repl, lock, new FakeEventBus());

        FileVersion version = svc.uploadFile("u1", "a.txt", new byte[]{1}, null);

        long deadline = System.currentTimeMillis() + 5000;
        while (repl.calls.isEmpty() && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        assertEquals(Arrays.asList("blob:" + version.getFileId() + ":us->eu"), repl.calls);
    }

    // 12. MERGE_VERSIONS and MANUAL_RESOLUTION resolve to the first conflicting
    //     version. Both helpers are stubs whose comments say the latest version
    //     becomes primary while returning the first; pinned as current behavior,
    //     update when implemented.
    @Test
    public void mergeAndManualResolutionReturnFirstVersion() {
        ConflictResolver resolver = new ConflictResolver();
        List<FileVersion> conflicts = Arrays.asList(version(1, 100L), version(2, 300L));
        assertEquals(1, resolver.resolveConflict(conflicts,
            ConflictResolver.ResolutionStrategy.MERGE_VERSIONS).getVersionNumber());
        assertEquals(1, resolver.resolveConflict(conflicts,
            ConflictResolver.ResolutionStrategy.MANUAL_RESOLUTION).getVersionNumber());
    }

    // 13. A remote FILE_UPLOADED event pulls the blob from the event's region into
    //     the local region (the subscribed handler is invoked directly).
    @Test
    public void remoteFileUploadedEventPullsBlobFromSourceRegion() {
        FakeReplicator repl = new FakeReplicator();
        FakeEventBus bus = new FakeEventBus();
        service(new FakeGeoRouter(), repl, new FakeLock(), bus);

        EventHandler handler = bus.handlers.get("file-events");
        assertTrue(handler != null);
        handler.handle(new FileEvent(FileEvent.EventType.FILE_UPLOADED, "f9", "u2", "eu",
            new HashMap<>()));

        assertEquals(Arrays.asList("blob:f9:eu->us"), repl.calls);
    }

    // 14. A same-region event is ignored by the remote-event handler (kills a
    //     mutant that drops the region guard).
    @Test
    public void sameRegionEventTriggersNoReplication() {
        FakeReplicator repl = new FakeReplicator();
        FakeEventBus bus = new FakeEventBus();
        service(new FakeGeoRouter(), repl, new FakeLock(), bus);

        bus.handlers.get("file-events").handle(
            new FileEvent(FileEvent.EventType.FILE_UPLOADED, "f9", "u2", "us", new HashMap<>()));

        assertTrue(repl.calls.isEmpty());
    }
}
