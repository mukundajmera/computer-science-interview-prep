import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.Base64;

class DataStreamV2Test {

    private File file;

    @BeforeEach
    void createFile() throws Exception {
        file = File.createTempFile("decorator-v2-", ".txt");
    }

    @AfterEach
    void deleteFile() {
        file.delete();
    }

    @Test
    @DisplayName("Plain data source writes and reads back the same text")
    void testPlainRoundTrip() throws Exception {
        DataSource source = new FileDataSource(file.getPath());
        source.writeData("Hello World");
        assertEquals("Hello World", source.readData());
    }

    @Test
    @DisplayName("Encryption decorator stores Base64 and decrypts on read")
    void testEncryption() throws Exception {
        DataSource source = new EncryptionDecorator(new FileDataSource(file.getPath()));
        source.writeData("Secret Message");
        String raw = new FileDataSource(file.getPath()).readData();
        assertEquals(Base64.getEncoder().encodeToString("Secret Message".getBytes()), raw);
        assertEquals("Secret Message", source.readData());
    }

    @Test
    @DisplayName("Compression decorator stores gzip-then-Base64 text and restores the original")
    void testCompression() throws Exception {
        String data = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
        DataSource source = new CompressionDecorator(new FileDataSource(file.getPath()));
        source.writeData(data);
        String raw = new FileDataSource(file.getPath()).readData();
        assertNotEquals(data, raw);
        // gzip streams start with the bytes 1f 8b, which Base64-encode to "H4sI".
        assertTrue(raw.startsWith("H4sI"));
        assertEquals(data, source.readData());
    }

    @Test
    @DisplayName("Stacked decorators round-trip text with special characters")
    void testStacked() throws Exception {
        String data = "Complex data with special chars: !@#$%";
        DataSource source = new LoggingDecorator(new CompressionDecorator(
            new EncryptionDecorator(new FileDataSource(file.getPath()))));
        source.writeData(data);
        assertEquals(data, source.readData());
    }

    @Test
    @DisplayName("Decorator order matters: reading with a different stack fails")
    void testOrderMatters() throws Exception {
        DataSource writer = new CompressionDecorator(new EncryptionDecorator(new FileDataSource(file.getPath())));
        writer.writeData("payload");
        DataSource wrongOrder = new EncryptionDecorator(new CompressionDecorator(new FileDataSource(file.getPath())));
        assertThrows(Exception.class, () -> wrongOrder.readData());
    }

    @Test
    @DisplayName("Logging decorator does not change the data")
    void testLoggingPassThrough() throws Exception {
        DataSource source = new LoggingDecorator(new FileDataSource(file.getPath()));
        source.writeData("abc");
        assertEquals("abc", new FileDataSource(file.getPath()).readData());
        assertEquals("abc", source.readData());
    }

    @Test
    @DisplayName("Reading a missing file fails")
    void testMissingFile() {
        DataSource source = new FileDataSource(file.getPath() + ".missing");
        assertThrows(java.io.FileNotFoundException.class, () -> source.readData());
    }
}
