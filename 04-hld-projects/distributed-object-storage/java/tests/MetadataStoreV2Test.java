import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class MetadataStoreV2Test {

    @Test
    public void testCreateBucketAndListBuckets() {
        MetadataStoreV2 store = new MetadataStoreV2();
        store.createBucket("test-bucket");
        List<String> buckets = store.listBuckets();
        Assertions.assertEquals(1, buckets.size());
        Assertions.assertEquals("test-bucket", buckets.get(0));
    }

    @Test
    public void testGetMetadataForNonExistentBucketReturnsNull() {
        MetadataStoreV2 store = new MetadataStoreV2();
        MetadataStoreV2.ObjectMetadata meta = store.getObjectMetadata("missing", "key", "v1");
        Assertions.assertNull(meta);
    }

    @Test
    public void testCreateDuplicateBucketThrowsException() {
        MetadataStoreV2 store = new MetadataStoreV2();
        store.createBucket("my-bucket");
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            store.createBucket("my-bucket");
        });
    }
}
