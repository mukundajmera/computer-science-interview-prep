import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.time.Instant;
import java.util.ArrayList;

public class LongRunningJobTrackerTest {

    @Test
    public void testSubmitAndClaimJobSuccessfully() {
        LongRunningJobTracker tracker = new LongRunningJobTracker();
        String idempotencyKey = "key1";
        String payload = "data";
        
        String jobId = tracker.submitJob(idempotencyKey, LongRunningJobTracker.JobType.VIRUS_SCAN, payload);
        
        Assertions.assertNotNull(jobId);
        Assertions.assertEquals(1, tracker.queueDepth("file-fast"));
        
        LongRunningJobTracker.JobRecord claimed = tracker.claimNext("worker1", "file-fast", 60);
        Assertions.assertNotNull(claimed);
        Assertions.assertEquals(jobId, claimed.jobId);
        Assertions.assertEquals(LongRunningJobTracker.JobStatus.RUNNING, claimed.status);
        Assertions.assertEquals("worker1", claimed.claimedBy);
    }

    @Test
    public void testIdempotencyKeyPreventsDuplicateJobs() {
        LongRunningJobTracker tracker = new LongRunningJobTracker();
        String key = "unique-key";
        
        String jobId1 = tracker.submitJob(key, LongRunningJobTracker.JobType.THUMBNAIL_GEN, "p1");
        String jobId2 = tracker.submitJob(key, LongRunningJobTracker.JobType.THUMBNAIL_GEN, "p2");
        
        Assertions.assertEquals(jobId1, jobId2, "Submitting with same idempotency key should return same jobId");
        Assertions.assertEquals(1, tracker.queueDepth("file-slow"));
    }

    @Test
    public void testMarkFailedThrowsExceptionForUnknownJob() {
        LongRunningJobTracker tracker = new LongRunningJobTracker();
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            tracker.markFailed("non-existent-id", "ERR_01", true);
        });
    }
}
