import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class PasteMetadataTest {

    @Test
    public void testConstructorAndGetters() {
        long id = 12345L;
        String shortLink = "abc1234";
        long createdAt = 1000L;
        Long expiresAt = 5000L;

        PasteMetadata metadata = new PasteMetadata(id, shortLink, createdAt, expiresAt);

        Assertions.assertEquals(id, metadata.getId());
        Assertions.assertEquals(shortLink, metadata.getShortLink());
        Assertions.assertEquals(createdAt, metadata.getCreatedAtMs());
        Assertions.assertEquals(expiresAt, metadata.getExpiresAtMs());
    }

    @Test
    public void testNullExpiresAtBoundary() {
        PasteMetadata metadata = new PasteMetadata(1L, "link", 100L, null);

        Assertions.assertEquals(1L, metadata.getId());
        Assertions.assertNull(metadata.getExpiresAtMs());
    }

    @Test
    public void testConstructorWithZeroValues() {
        PasteMetadata metadata = new PasteMetadata(0L, "", 0L, 0L);

        Assertions.assertEquals(0L, metadata.getId());
        Assertions.assertEquals("", metadata.getShortLink());
        Assertions.assertEquals(0L, metadata.getCreatedAtMs());
        Assertions.assertEquals(0L, metadata.getExpiresAtMs());
    }
}
