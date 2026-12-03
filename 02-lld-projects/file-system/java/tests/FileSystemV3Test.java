import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// Tests for the file-system v3-optimized track.
class FileSystemV3Test {

    @BeforeEach
    void setUp() {
        FileSystem.resetInstance();
    }

    @AfterEach
    void tearDown() {
        FileSystem.resetInstance();
    }

    // ---- file system core ----

    @Test
    void getInstanceFailsBecauseTheRootDirectoryHasAnEmptyName() {
        // Pinned as current behavior (a real defect): the FileSystem constructor builds the root as new Directory(""),
        // and the entry constructor rejects empty names, so no FileSystem can be created in Java.
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, FileSystem::getInstance);
        assertEquals("Name cannot be null or empty", e.getMessage());
    }

    @Test
    void resetInstanceIsSafeEvenWhenNoInstanceExists() {
        FileSystem.resetInstance();
        FileSystem.resetInstance();
    }

    @Test
    void fileStoresContentAppendsAndReportsSizeAndExtension() {
        File f = new File("notes.txt", "Hello");
        f.append(" World");
        assertEquals("Hello World", f.read());
        assertEquals(11, f.getSize());
        assertEquals("txt", f.getExtension());
        assertEquals("", new File("README").getExtension());
    }

    @Test
    void entryNamesCannotBeEmptyOrContainSeparators() {
        assertThrows(IllegalArgumentException.class, () -> new File(""));
        assertThrows(IllegalArgumentException.class, () -> new File("a/b.txt"));
        assertThrows(IllegalArgumentException.class, () -> new Directory("a\\b"));
    }

    @Test
    void directoryRejectsDuplicateNamesAndSumsChildSizes() {
        Directory dir = new Directory("docs");
        assertTrue(dir.addEntry(new File("a.txt", "1234567890")));
        assertFalse(dir.addEntry(new File("a.txt", "other")));
        assertTrue(dir.addEntry(new File("b.txt", "12345")));
        assertEquals(15, dir.getSize());
        assertEquals(2, dir.getChildCount());
        assertTrue(dir.removeEntry("a.txt"));
        assertEquals(5, dir.getSize());
    }

    @Test
    void directoryPathIsBuiltFromItsParents() {
        Directory home = new Directory("home");
        Directory user = new Directory("user");
        home.addEntry(user);
        File f = new File("a.txt");
        user.addEntry(f);
        assertEquals("/home/user/a.txt", f.getPath());
    }

    // ---- search criteria ----

    @Test
    void searchCriteriaCombinesExtensionAndSize() {
        SearchCriteria crit = new SearchCriteria().withExtension("txt").withMinSize(5);
        assertFalse(crit.matches(new File("a.txt", "12")));
        assertTrue(crit.matches(new File("b.txt", "1234567890")));
        assertFalse(crit.matches(new File("c.md", "1234567890")));
    }

    @Test
    void searchCriteriaNamePatternAndTypeFilters() {
        SearchCriteria crit = new SearchCriteria().withName("re*.md").filesOnly();
        assertTrue(crit.matches(new File("readme.md")));
        assertFalse(crit.matches(new File("readme.txt")));
        assertFalse(crit.matches(new Directory("readme.md")));
        assertTrue(new SearchCriteria().directoriesOnly().matches(new Directory("d")));
    }

    @Test
    void searchCriteriaSizeRangeIsInclusive() {
        SearchCriteria crit = new SearchCriteria().withSizeRange(3, 5);
        assertTrue(crit.matches(new File("a", "123")));
        assertTrue(crit.matches(new File("a", "12345")));
        assertFalse(crit.matches(new File("a", "12")));
        assertFalse(crit.matches(new File("a", "123456")));
    }

    @Test
    void extensionFilterNeverMatchesADirectory() {
        assertFalse(new SearchCriteria().withExtension("txt").matches(new Directory("x.txt")));
    }

    // ---- permissions ----

    @Test
    void permissionFromOctalDecodesEachBit() {
        assertEquals("rwx", Permission.fromOctal(7).toString());
        assertEquals("rw-", Permission.fromOctal(6).toString());
        assertEquals("r--", Permission.fromOctal(4).toString());
        assertEquals("---", Permission.fromOctal(0).toString());
    }

    @Test
    void permissionOctalRoundTripsForEveryValue() {
        for (int i = 0; i < 8; i++) {
            assertEquals(i, Permission.fromOctal(i).toOctal());
        }
    }

    @Test
    void permissionRejectsOutOfRangeOctal() {
        assertThrows(IllegalArgumentException.class, () -> Permission.fromOctal(8));
        assertThrows(IllegalArgumentException.class, () -> Permission.fromOctal(-1));
    }

    @Test
    void permissionDefaultIsReadWriteAndCopyIsIndependent() {
        Permission p = new Permission();
        assertEquals("rw-", p.toString());
        Permission clone = p.copy();
        p.setExecute(true);
        p.setWrite(false);
        assertEquals("r-x", p.toString());
        assertEquals("rw-", clone.toString());
    }

    @Test
    void permissionSetDefaultsTo755AndSetModeSplitsDigits() {
        PermissionSet ps = new PermissionSet();
        assertEquals("rwxr-xr-x", ps.toString());
        ps.setMode(640);
        assertEquals("rw-", ps.getOwner().toString());
        assertEquals("r--", ps.getGroup().toString());
        assertEquals("---", ps.getOthers().toString());
    }

    @Test
    void permissionSetModeWithADigitAboveSevenThrows() {
        assertThrows(IllegalArgumentException.class, () -> new PermissionSet().setMode(789));
    }

    @Test
    void permissionSetCopyIsDeep() {
        PermissionSet ps = new PermissionSet(7, 5, 5);
        PermissionSet clone = ps.copy();
        ps.setMode(0);
        assertEquals("rwxr-xr-x", clone.toString());
    }

    // ---- metadata ----

    @Test
    void metadataHasADefaultGroupAndCopyKeepsIt() {
        Metadata meta = new Metadata();
        assertEquals("users", meta.getGroup());
        Metadata custom = new Metadata("alice", "staff");
        assertEquals("staff", custom.copy().getGroup());
        assertEquals("alice", custom.copy().getOwner());
    }

    // ---- job tracker ----

    @Test
    void jobSubmitIsIdempotentPerKey() {
        LongRunningJobTracker t = new LongRunningJobTracker();
        String a = t.submitJob("k1", LongRunningJobTracker.JobType.THUMBNAIL_GEN, "blob://a");
        String b = t.submitJob("k1", LongRunningJobTracker.JobType.THUMBNAIL_GEN, "blob://other");
        assertEquals(a, b);
        assertEquals(1, t.queueDepth("file-slow"));
    }

    @Test
    void jobClaimMarksRunningAndEmptiesTheQueue() {
        LongRunningJobTracker t = new LongRunningJobTracker();
        String id = t.submitJob("k1", LongRunningJobTracker.JobType.THUMBNAIL_GEN, "blob://a");
        LongRunningJobTracker.JobRecord rec = t.claimNext("w1", "file-slow", 30);
        assertEquals(id, rec.jobId);
        assertEquals(LongRunningJobTracker.JobStatus.RUNNING, rec.status);
        assertNull(t.claimNext("w2", "file-slow", 30));
    }

    @Test
    void jobHeartbeatFromAnotherWorkerIsRejected() {
        LongRunningJobTracker t = new LongRunningJobTracker();
        String id = t.submitJob("k1", LongRunningJobTracker.JobType.THUMBNAIL_GEN, "blob://a");
        t.claimNext("w1", "file-slow", 30);
        t.heartbeat(id, "w1");
        assertThrows(IllegalStateException.class, () -> t.heartbeat(id, "w2"));
    }

    @Test
    void jobRetryableFailureRequeuesAndTheLimitGoesToDeadLetter() {
        LongRunningJobTracker t = new LongRunningJobTracker();
        String id = t.submitJob("k1", LongRunningJobTracker.JobType.THUMBNAIL_GEN, "blob://a");
        LongRunningJobTracker.JobRecord rec = t.getJob(id);
        rec.maxAttempts = 2;
        t.claimNext("w1", "file-slow", 30);
        t.markFailed(id, "E1", true);
        assertEquals(LongRunningJobTracker.JobStatus.QUEUED, rec.status);
        assertEquals(1, t.queueDepth("file-slow"));
        t.claimNext("w1", "file-slow", 30);
        t.markFailed(id, "E1", true);
        assertEquals(LongRunningJobTracker.JobStatus.DEAD_LETTER, rec.status);
        assertEquals(0, t.queueDepth("file-slow"));
    }

    @Test
    void jobNonRetryableFailureGoesStraightToDeadLetter() {
        LongRunningJobTracker t = new LongRunningJobTracker();
        String id = t.submitJob("k1", LongRunningJobTracker.JobType.THUMBNAIL_GEN, "blob://a");
        t.markFailed(id, "BAD", false);
        assertEquals(LongRunningJobTracker.JobStatus.DEAD_LETTER, t.getJob(id).status);
        assertEquals("retry-limit-or-non-retryable", t.getJob(id).deadLetterReason);
    }

    @Test
    void jobTimedOutClaimsAreRequeued() {
        LongRunningJobTracker t = new LongRunningJobTracker();
        String id = t.submitJob("k1", LongRunningJobTracker.JobType.THUMBNAIL_GEN, "blob://a");
        t.claimNext("w1", "file-slow", 10);
        assertEquals(0, t.retryTimedOutClaims(java.time.Instant.now()));
        assertEquals(1, t.retryTimedOutClaims(java.time.Instant.now().plusSeconds(60)));
        assertNull(t.getJob(id).claimedBy);
        assertEquals(1, t.queueDepth("file-slow"));
    }

    @Test
    void jobSuccessRecordsTheResultAndUnknownJobThrows() {
        LongRunningJobTracker t = new LongRunningJobTracker();
        String id = t.submitJob("k1", LongRunningJobTracker.JobType.THUMBNAIL_GEN, "blob://a");
        t.markSucceeded(id, "blob://thumb");
        assertEquals("blob://thumb", t.getJob(id).resultRef);
        assertThrows(IllegalArgumentException.class, () -> t.markSucceeded("missing", "x"));
    }

    @Test
    void virusScanAndMetadataExtractShareOneQueue() {
        // Pinned as current behavior: both job types map to "file-fast", so one claim call serves either.
        LongRunningJobTracker t = new LongRunningJobTracker();
        t.submitJob("k1", LongRunningJobTracker.JobType.VIRUS_SCAN, "blob://a");
        t.submitJob("k2", LongRunningJobTracker.JobType.METADATA_EXTRACT, "blob://b");
        assertEquals(2, t.queueDepth("file-fast"));
        assertEquals(LongRunningJobTracker.JobType.VIRUS_SCAN, t.claimNext("w", "file-fast", 30).jobType);
        assertEquals(LongRunningJobTracker.JobType.METADATA_EXTRACT, t.claimNext("w", "file-fast", 30).jobType);
    }

    // ---- upload sessions ----

    private static String session(UploadSessionCoordinator c, int chunks) {
        java.util.List<String> hashes = new java.util.ArrayList<>();
        for (int i = 0; i < chunks; i++) {
            hashes.add("h" + i);
        }
        return c.startSession("u1", "docs/a.bin", 250, 100, hashes);
    }

    @Test
    void uploadProgressAndMissingChunks() {
        UploadSessionCoordinator c = new UploadSessionCoordinator();
        String id = session(c, 3);
        c.markChunkUploaded(id, 0, "h0", "e0");
        c.markChunkUploaded(id, 2, "h2", "e2");
        assertEquals(java.util.Arrays.asList(1), c.listMissingChunks(id));
        UploadSessionCoordinator.UploadSessionProgress p = c.getSessionProgress(id);
        assertEquals(2, p.uploadedChunks);
        assertEquals(3, p.totalChunks);
        assertEquals(200L, p.uploadedBytes);
    }

    @Test
    void uploadBytesAreCappedAtTheTotalSize() {
        UploadSessionCoordinator c = new UploadSessionCoordinator();
        String id = session(c, 3);
        for (int i = 0; i < 3; i++) {
            c.markChunkUploaded(id, i, "h" + i, "e" + i);
        }
        assertEquals(250L, c.getSessionProgress(id).uploadedBytes);
    }

    @Test
    void uploadFinalizeNeedsEveryChunk() {
        UploadSessionCoordinator c = new UploadSessionCoordinator();
        String id = session(c, 2);
        c.markChunkUploaded(id, 0, "h0", "e0");
        assertFalse(c.canFinalize(id));
        assertThrows(IllegalStateException.class, () -> c.finalizeSession(id));
        c.markChunkUploaded(id, 1, "h1", "e1");
        assertEquals("blob://u1/docs/a.bin", c.finalizeSession(id));
    }

    @Test
    void uploadInstructionContainsTheSessionAndChunk() {
        UploadSessionCoordinator c = new UploadSessionCoordinator();
        String id = session(c, 1);
        UploadSessionCoordinator.UploadInstruction inst = c.getChunkUploadInstruction(id, 0);
        assertTrue(inst.uploadUrl.endsWith("/" + id + "/0"));
        assertTrue(inst.expiresAt.isAfter(java.time.Instant.now()));
    }

    @Test
    void uploadAbortedSessionsDoNotExpireButOthersDo() {
        UploadSessionCoordinator c = new UploadSessionCoordinator();
        String a = session(c, 2);
        session(c, 2);
        c.abortSession(a, "user cancelled");
        assertEquals(1, c.expireSessions(java.time.Instant.now().plusSeconds(25 * 3600)));
    }

    @Test
    void uploadUnknownSessionThrows() {
        assertThrows(IllegalArgumentException.class, () -> new UploadSessionCoordinator().canFinalize("missing"));
    }
}
