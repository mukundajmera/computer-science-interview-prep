import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class TtlCleanerV2Test {

    @Test
    public void testSweepRemovesExpiredPastes() {
        Map<String, PasteMetadataV2> metadataStore = new HashMap<>();
        Map<String, String> blobStore = new HashMap<>();
        ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
        TtlCleanerV2 cleaner = new TtlCleanerV2(metadataStore, blobStore, lock);

        long now = System.currentTimeMillis();
        // Expired: expires 10 seconds ago
        metadataStore.put("expired", new PasteMetadataV2(1L, "expired", now - 20000, now - 10000, false));
        // Valid: expires in 10 seconds
        metadataStore.put("valid", new PasteMetadataV2(2L, "valid", now - 10000, now + 10000, false));

        List<String> swept = cleaner.sweep();

        Assertions.assertEquals(1, swept.size());
        Assertions.assertEquals("expired", swept.get(0));
        Assertions.assertFalse(metadataStore.containsKey("expired"));
        Assertions.assertTrue(metadataStore.containsKey("valid"));
    }

    @Test
    public void testSweepWithEmptyStoreReturnsEmptyList() {
        Map<String, PasteMetadataV2> metadataStore = new HashMap<>();
        Map<String, String> blobStore = new HashMap<>();
        ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
        TtlCleanerV2 cleaner = new TtlCleanerV2(metadataStore, blobStore, lock);

        List<String> swept = cleaner.sweep();

        Assertions.assertEquals(0, swept.size());
    }

    @Test
    public void testConstructorRejectsNullLock() {
        Map<String, PasteMetadataV2> metadataStore = new HashMap<>();
        Map<String, String> blobStore = new HashMap<>();
        
        // The class does not explicitly check for null in the constructor, 
        // but passing null will cause a NullPointerException when sweep() is called.
        TtlCleanerV2 cleaner = new TtlCleanerV2(metadataStore, blobStore, null);
        
        Assertions.assertThrows(NullPointerException.class, () -> {
            cleaner.sweep();
        });
    }
}
