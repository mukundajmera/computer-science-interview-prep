import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class MetadataStoreTest {

    @Test
    public void testCreateBucketAndListBuckets() {
        MetadataStore store = new MetadataStore();
        store.createBucket("test-bucket");
        List<String> buckets = store.listBuckets();
        Assertions.assertEquals(1, buckets.size());
        Assertions.assertEquals("test-bucket", buckets.get(0));
    }

    @Test
    public void testGetMetadataForNonExistentBucketReturnsNull() {
        MetadataStore store = new MetadataStore();
        MetadataStore.ObjectMetadata meta = store.getObjectMetadata("non-existent", "key", null);
        Assertions.assertNull(meta);
    }

    @Test
    public void testPutMetadataInNonExistentBucketThrowsException() {
        MetadataStore store = new MetadataStore();
        MetadataStore.ObjectMetadata meta = new MetadataStore.ObjectMetadata("key", "v1", false);
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            store.putObjectMetadata("missing-bucket", "key", meta);
        });
    }
}
