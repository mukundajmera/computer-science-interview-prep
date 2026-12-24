import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class MetadataStoreV3Test {

    @Test
    public void testCreateAndListBuckets() {
        MetadataStoreV3 store = new MetadataStoreV3();
        store.createBucket("test-bucket");
        List<String> buckets = store.listBuckets();
        Assertions.assertEquals(1, buckets.size());
        Assertions.assertEquals("test-bucket", buckets.get(0));
    }

    @Test
    public void testGetMetadataForNonExistentBucketReturnsNull() {
        MetadataStoreV3 store = new MetadataStoreV3();
        MetadataStoreV3.ObjectMetadata meta = store.getObjectMetadata("missing", "key", null);
        Assertions.assertNull(meta);
    }

    @Test
    public void testCreateDuplicateBucketThrowsException() {
        MetadataStoreV3 store = new MetadataStoreV3();
        store.createBucket("bucket1");
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            store.createBucket("bucket1");
        });
    }
}
