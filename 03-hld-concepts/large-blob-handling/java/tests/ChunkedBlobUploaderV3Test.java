import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import v3optimized.ChunkedBlobUploader;
import v3optimized.ChunkedBlobUploader.UploadSession;

public class ChunkedBlobUploaderV3Test {
    private static final byte[] PART0 = "Hello, ".getBytes();
    private static final byte[] PART1 = "World!".getBytes();
    private static final byte[] FULL = "Hello, World!".getBytes();

    private final AtomicLong now = new AtomicLong(1000L);
    private final ChunkedBlobUploader u = new ChunkedBlobUploader(100L, now::get);

    private static String sha(byte[] d) {
        return ChunkedBlobUploader.computeSha256(d);
    }

    private String start(String blob) {
        return u.initiateSession(blob, 2, FULL.length, sha(FULL));
    }

    private void expectIllegalArgument(Runnable r, String message) {
        try {
            r.run();
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals(IllegalArgumentException.class, e.getClass());
            assertEquals(message, e.getMessage());
        }
    }

    private void expectIllegalState(Runnable r, String message) {
        try {
            r.run();
            fail("expected IllegalStateException");
        } catch (IllegalStateException e) {
            assertEquals(IllegalStateException.class, e.getClass());
            assertEquals(message, e.getMessage());
        }
    }

    @Test
    public void uploadInOrderCompletesAndStoresTheBlob() {
        String sid = start("b");
        u.uploadChunk(sid, 0, PART0);
        assertEquals(Arrays.asList(1), u.getMissingChunks(sid));
        u.uploadChunk(sid, 1, PART1);
        assertEquals(Collections.emptyList(), u.getMissingChunks(sid));
        assertTrue(u.completeSession(sid));
        assertArrayEquals(FULL, u.getBlob("b"));
        expectIllegalArgument(() -> u.getMissingChunks(sid), "Invalid session ID");
    }

    @Test
    public void outOfOrderChunksAreAssembledByIndex() {
        String sid = start("b");
        u.uploadChunk(sid, 1, PART1);
        u.uploadChunk(sid, 0, PART0);
        assertTrue(u.completeSession(sid));
        assertArrayEquals(FULL, u.getBlob("b"));
    }

    @Test
    public void incompleteSessionDoesNotComplete() {
        String sid = start("b");
        u.uploadChunk(sid, 0, PART0);
        assertFalse(u.completeSession(sid));
        assertNull(u.getBlob("b"));
        assertEquals(Arrays.asList(1), u.getMissingChunks(sid));
    }

    @Test
    public void wholeBlobChecksumMismatchIsRejected() {
        String sid = u.initiateSession("b", 2, FULL.length, sha("other".getBytes()));
        u.uploadChunk(sid, 0, PART0);
        u.uploadChunk(sid, 1, PART1);
        expectIllegalState(() -> u.completeSession(sid), "Checksum mismatch");
        assertNull(u.getBlob("b"));
    }

    @Test
    public void invalidSessionAndChunkIndex() {
        expectIllegalArgument(() -> u.uploadChunk("nope", 0, PART0), "Invalid session ID");
        expectIllegalArgument(() -> u.getMissingChunks("nope"), "Invalid session ID");
        expectIllegalArgument(() -> u.completeSession("nope"), "Invalid session ID");
        String sid = start("b");
        expectIllegalArgument(() -> u.uploadChunk(sid, -1, PART0), "Invalid chunk index");
        expectIllegalArgument(() -> u.uploadChunk(sid, 2, PART0), "Invalid chunk index");
        assertEquals(Arrays.asList(0, 1), u.getMissingChunks(sid));
    }

    @Test
    public void sessionIdsAreUnique() {
        assertNotEquals(start("a"), start("a"));
    }

    @Test
    public void completedSessionRejectsMoreChunksAndAssemblyNeedsAllChunks() {
        UploadSession s = new UploadSession("s", "b", 1, 1, sha("x".getBytes()), 0L);
        s.addChunk(0, "x".getBytes());
        s.assemble();
        assertTrue(s.isCompleted());
        expectIllegalState(() -> s.addChunk(0, "x".getBytes()), "Session already completed");
        UploadSession t = new UploadSession("s", "b", 2, 1, "h", 0L);
        expectIllegalState(t::assemble, "Cannot assemble, missing chunks");
    }

    @Test
    public void sha256IsLowerCaseHexWithLeadingZerosKept() {
        // The hash of "b" contains bytes below 0x10, which must print as two digits.
        assertEquals("3e23e8160039594a33894f6564e1b1348bbd7a0088d42c4acb73eeaed59c009d", sha("b".getBytes()));
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", sha(new byte[0]));
    }

    @Test
    public void correctChunkChecksumIsAccepted() {
        String sid = start("b");
        u.uploadChunk(sid, 0, PART0, sha(PART0));
        assertEquals(Arrays.asList(1), u.getMissingChunks(sid));
    }

    @Test
    public void wrongChunkChecksumIsRejectedAndNothingIsStored() {
        String sid = start("b");
        expectIllegalArgument(() -> u.uploadChunk(sid, 0, PART0, sha("other".getBytes())), "Chunk checksum mismatch");
        assertEquals(Arrays.asList(0, 1), u.getMissingChunks(sid));
        u.uploadChunk(sid, 0, PART0, sha(PART0));
        assertEquals(Arrays.asList(1), u.getMissingChunks(sid));
    }

    @Test
    public void emptyChunkWithChecksumIsCheckedNotSkipped() {
        String sid = start("b");
        u.uploadChunk(sid, 0, new byte[0], sha(new byte[0]));
        expectIllegalArgument(() -> u.uploadChunk(sid, 1, new byte[0], sha("x".getBytes())), "Chunk checksum mismatch");
    }

    @Test
    public void chunkChecksumIsCheckedBeforeTheChunkIndex() {
        String sid = start("b");
        expectIllegalArgument(() -> u.uploadChunk(sid, 9, PART0, sha("other".getBytes())), "Chunk checksum mismatch");
    }

    @Test
    public void withoutAChecksumNothingIsVerified() {
        String sid = start("b");
        u.uploadChunk(sid, 0, "anything".getBytes());
        u.uploadChunk(sid, 1, PART1, null);
        assertEquals(Collections.emptyList(), u.getMissingChunks(sid));
    }

    @Test
    public void defaultsAreOneHourAndTheSystemClock() throws Exception {
        ChunkedBlobUploader d = new ChunkedBlobUploader();
        Field ttl = ChunkedBlobUploader.class.getDeclaredField("sessionTtlMillis");
        ttl.setAccessible(true);
        assertEquals(3600000L, ttl.getLong(d));
        String sid = d.initiateSession("b", 1, 1, sha("x".getBytes()));
        Field sessions = ChunkedBlobUploader.class.getDeclaredField("sessions");
        sessions.setAccessible(true);
        UploadSession s = (UploadSession) ((java.util.Map<?, ?>) sessions.get(d)).get(sid);
        long t = System.currentTimeMillis();
        assertTrue(Math.abs(t - s.getLastActivity()) < 5000L);
        assertEquals(0L, new UploadSession("s", "b", 1, 1, "h", 0L).getLastActivity());
    }

    @Test
    public void newSessionIsStampedWithTheClock() throws Exception {
        String sid = start("b");
        assertEquals(1000L, session(sid).getLastActivity());
    }

    private UploadSession session(String sid) throws Exception {
        Field sessions = ChunkedBlobUploader.class.getDeclaredField("sessions");
        sessions.setAccessible(true);
        return (UploadSession) ((java.util.Map<?, ?>) sessions.get(u)).get(sid);
    }

    @Test
    public void idleSessionExpiresStrictlyAfterTheTtl() throws Exception {
        String sid = start("b");
        now.set(1100L);
        assertEquals(Arrays.asList(0, 1), u.getMissingChunks(sid));
        now.set(1101L);
        expectIllegalState(() -> u.getMissingChunks(sid), "Session expired");
        assertNull(session(sid));
        expectIllegalArgument(() -> u.getMissingChunks(sid), "Invalid session ID");
    }

    @Test
    public void everyOperationChecksExpiry() {
        now.set(1000L);
        String a = start("a");
        String b = start("b");
        String c = start("c");
        now.set(1200L);
        expectIllegalState(() -> u.uploadChunk(a, 0, PART0), "Session expired");
        expectIllegalState(() -> u.getMissingChunks(b), "Session expired");
        expectIllegalState(() -> u.completeSession(c), "Session expired");
    }

    @Test
    public void acceptedChunkRestartsTheIdleClock() throws Exception {
        String sid = start("b");
        now.set(1090L);
        u.uploadChunk(sid, 0, PART0);
        assertEquals(1090L, session(sid).getLastActivity());
        now.set(1180L);
        u.uploadChunk(sid, 1, PART1);
        now.set(1270L);
        assertTrue(u.completeSession(sid));
    }

    @Test
    public void rejectedChunkDoesNotRestartTheIdleClock() throws Exception {
        String sid = start("b");
        now.set(1050L);
        expectIllegalArgument(() -> u.uploadChunk(sid, 0, PART0, sha("other".getBytes())), "Chunk checksum mismatch");
        expectIllegalArgument(() -> u.uploadChunk(sid, 7, PART0), "Invalid chunk index");
        assertEquals(1000L, session(sid).getLastActivity());
    }

    @Test
    public void readingMissingChunksDoesNotRestartTheIdleClock() throws Exception {
        String sid = start("b");
        now.set(1050L);
        u.getMissingChunks(sid);
        assertEquals(1000L, session(sid).getLastActivity());
    }

    @Test
    public void cleanupDropsOnlyIdleSessionsAndCountsThem() throws Exception {
        String old = start("old");
        now.set(1060L);
        String fresh = start("fresh");
        now.set(1100L);
        assertEquals(0, u.cleanup());
        now.set(1101L);
        assertEquals(1, u.cleanup());
        assertNull(session(old));
        assertNotNull(session(fresh));
        assertEquals(0, u.cleanup());
    }

    @Test
    public void completedBlobsSurviveCleanup() {
        String sid = start("b");
        u.uploadChunk(sid, 0, PART0);
        u.uploadChunk(sid, 1, PART1);
        u.completeSession(sid);
        now.set(9999L);
        u.cleanup();
        assertArrayEquals(FULL, u.getBlob("b"));
    }
}
