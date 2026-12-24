import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class TtlCleanerTest {

    @Test
    public void testSweepRemovesExpiredPastes() {
        Map<String, PasteMetadata> metadataStore = new HashMap<>();
        Map<String, String> blobStore = new HashMap<>();
        ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
        TtlCleaner cleaner = new TtlCleaner(metadataStore, blobStore, lock);

        // Create a paste that expired in the past (1000ms ago)
        long now = System.currentTimeMillis();
        PasteMetadata expired = new PasteMetadata(1L, "link1", now - 5000, now - 1000);
        metadataStore.put("link1", expired);
        blobStore.put("link1", "content");

        int removedCount = cleaner.sweep();

        Assertions.assertEquals(1, removedCount);
        Assertions.assertEquals(0, metadataStore.size());
        Assertions.assertEquals(0, blobStore.size());
    }

    @Test
    public void testSweepDoesNotRemoveValidPastes() {
        Map<String, PasteMetadata> metadataStore = new HashMap<>();
        Map<String, String> blobStore = new HashMap<>();
        ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
        TtlCleaner cleaner = new TtlCleaner(metadataStore, blobStore, lock);

        // Create a paste that expires in the future
        long now = System.currentTimeMillis();
        PasteMetadata valid = new PasteMetadata(2L, "link2", now, now + 100000);
        metadataStore.put("link2", valid);
        blobStore.put("link2", "content");

        int removedCount = cleaner.sweep();

        Assertions.assertEquals(0, removedCount);
        Assertions.assertEquals(1, metadataStore.size());
    }

    @Test
    public void testSweepWithEmptyStoresReturnsZero() {
        Map<String, PasteMetadata> metadataStore = new HashMap<>();
        Map<String, String> blobStore = new HashMap<>();
        ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
        TtlCleaner cleaner = new TtlCleaner(metadataStore, blobStore, lock);

        int removedCount = cleaner.sweep();

        Assertions.assertEquals(0, removedCount);
        Assertions.assertNotNull(metadataStore);
        Assertions.assertNotNull(blobStore);
    }
}
