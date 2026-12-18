import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.time.LocalDateTime;

public class MetadataTest {

    @Test
    public void testMetadataInitialization() {
        Metadata meta = new Metadata("admin", "staff");
        Assertions.assertEquals("admin", meta.getOwner());
        Assertions.assertEquals("staff", meta.getGroup());
        Assertions.assertNotNull(meta.getCreatedAt());
        Assertions.assertNotNull(meta.getModifiedAt());
    }

    @Test
    public void testUpdateModifiedUpdatesTimestamp() throws InterruptedException {
        Metadata meta = new Metadata();
        LocalDateTime initialModified = meta.getModifiedAt();
        
        // Ensure time passes for the update
        Thread.sleep(10);
        meta.updateModified();
        
        Assertions.assertNotEquals(initialModified, meta.getModifiedAt());
        Assertions.assertTrue(meta.getModifiedAt().isAfter(initialModified));
    }

    @Test
    public void testCopyCreatesIndependentMetadata() {
        Metadata original = new Metadata("user1", "group1");
        Metadata copy = original.copy();
        
        Assertions.assertEquals(original.getOwner(), copy.getOwner());
        Assertions.assertEquals(original.getGroup(), copy.getGroup());
        
        copy.setOwner("user2");
        Assertions.assertNotEquals(original.getOwner(), copy.getOwner());
    }
}
