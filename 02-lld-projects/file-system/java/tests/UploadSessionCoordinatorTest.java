import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Arrays;
import java.util.List;

public class UploadSessionCoordinatorTest {

    @Test
    public void testStartAndProgressTracking() {
        UploadSessionCoordinator coordinator = new UploadSessionCoordinator();
        List<String> hashes = Arrays.asList("h1", "h2");
        String sessionId = coordinator.startSession("user1", "/path/to/file", 200L, 100, hashes);

        // Verify initial progress
        UploadSessionCoordinator.UploadSessionProgress progress = coordinator.getSessionProgress(sessionId);
        Assertions.assertEquals(0, progress.uploadedChunks);
        Assertions.assertEquals(2, progress.totalChunks);

        // Upload one chunk
        coordinator.markChunkUploaded(sessionId, 0, "h1", "etag1");
        progress = coordinator.getSessionProgress(sessionId);
        Assertions.assertEquals(1, progress.uploadedChunks);
        Assertions.assertEquals(100L, progress.uploadedBytes);
    }

    @Test
    public void testMissingChunksIdentification() {
        UploadSessionCoordinator coordinator = new UploadSessionCoordinator();
        List<String> hashes = Arrays.asList("h1", "h2", "h3");
        String sessionId = coordinator.startSession("user1", "/file", 300L, 100, hashes);

        coordinator.markChunkUploaded(sessionId, 0, "h1", "e1");
        coordinator.markChunkUploaded(sessionId, 2, "h3", "e3");

        List<Integer> missing = coordinator.listMissingChunks(sessionId);
        Assertions.assertEquals(1, missing.size());
        Assertions.assertEquals(1, (int) missing.get(0));
    }

    @Test
    public void testFinalizeIncompleteSessionThrowsException() {
        UploadSessionCoordinator coordinator = new UploadSessionCoordinator();
        List<String> hashes = Arrays.asList("h1");
        String sessionId = coordinator.startSession("user1", "/file", 100L, 100, hashes);

        // Attempt to finalize without uploading the chunk
        Assertions.assertThrows(IllegalStateException.class, () -> {
            coordinator.finalizeSession(sessionId);
        });
    }
}
