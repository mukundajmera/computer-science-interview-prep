package v1_basic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class InMemoryJobStoreTest {

    @Test
    public void testSaveAndRetrieveJob() {
        InMemoryJobStore store = new InMemoryJobStore();
        Job job = new Job("test-job", () -> {}, null, null);
        
        store.saveJob(job);
        Job retrieved = store.getJob("test-job");
        
        Assertions.assertNotNull(retrieved);
        Assertions.assertEquals("test-job", retrieved.getId());
        Assertions.assertEquals(1, store.getAllJobs().size());
    }

    @Test
    public void testGetNonExistentJobReturnsNull() {
        InMemoryJobStore store = new InMemoryJobStore();
        
        Job retrieved = store.getJob("non-existent");
        
        Assertions.assertNull(retrieved);
        Assertions.assertEquals(0, store.getAllJobs().size());
    }

    @Test
    public void testRemoveJob() {
        InMemoryJobStore store = new InMemoryJobStore();
        Job job = new Job("job-to-remove", () -> {}, null, null);
        
        store.saveJob(job);
        store.removeJob("job-to-remove");
        
        Assertions.assertNull(store.getJob("job-to-remove"));
        List<Job> allJobs = store.getAllJobs();
        Assertions.assertEquals(0, allJobs.size());
    }
}
