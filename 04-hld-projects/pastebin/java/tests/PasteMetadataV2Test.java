import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class PasteMetadataV2Test {

    @Test
    public void testMetadataCreationAndGetters() {
        long id = 12345L;
        String shortLink = "abc1234";
        long createdAt = 1000L;
        Long expiresAt = 2000L;
        boolean burn = true;

        PasteMetadataV2 metadata = new PasteMetadataV2(id, shortLink, createdAt, expiresAt, burn);

        Assertions.assertEquals(id, metadata.getId());
        Assertions.assertEquals(shortLink, metadata.getShortLink());
        Assertions.assertEquals(createdAt, metadata.getCreatedAtMs());
        Assertions.assertEquals(expiresAt, metadata.getExpiresAtMs());
        Assertions.assertTrue(metadata.isBurnAfterReading());
    }

    @Test
    public void testMetadataWithNullExpiresAt() {
        PasteMetadataV2 metadata = new PasteMetadataV2(1L, "link", 100L, null, false);

        Assertions.assertNull(metadata.getExpiresAtMs());
        Assertions.assertFalse(metadata.isBurnAfterReading());
    }

    @Test
    public void testMetadataBoundaryValues() {
        // Testing zero and negative values for IDs or timestamps if applicable
        PasteMetadataV2 metadata = new PasteMetadataV2(0L, "", 0L, 0L, false);

        Assertions.assertEquals(0L, metadata.getId());
        Assertions.assertEquals("", metadata.getShortLink());
        Assertions.assertEquals(0L, metadata.getCreatedAtMs());
        Assertions.assertEquals(0L, metadata.getExpiresAtMs());
        Assertions.assertFalse(metadata.isBurnAfterReading());
    }
}
