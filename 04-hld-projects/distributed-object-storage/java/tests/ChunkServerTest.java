import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.io.IOException;
import java.util.Set;
import java.util.HashSet;

public class ChunkServerTest {

    @Test
    void testWriteAndReadChunk() throws IOException {
        String dataDir = System.getProperty("java.io.tmpdir");
        ChunkServer server = new ChunkServer(dataDir, "server1");
        byte[] data = "hello world".getBytes();
        
        server.writeChunk("chunk1", data);
        byte[] readData = server.readChunk("chunk1");
        
        Assertions.assertArrayEquals(data, readData);
    }

    @Test
    void testWriteEmptyChunk() throws IOException {
        String dataDir = System.getProperty("java.io.tmpdir");
        ChunkServer server = new ChunkServer(dataDir, "server2");
        byte[] data = new byte[0];
        
        server.writeChunk("emptyChunk", data);
        byte[] readData = server.readChunk("emptyChunk");
        
        Assertions.assertEquals(0, readData.length);
    }

    @Test
    void testWriteDuplicateChunkThrowsException() throws IOException {
        String dataDir = System.getProperty("java.io.tmpdir");
        ChunkServer server = new ChunkServer(dataDir, "server3");
        byte[] data = "data".getBytes();
        
        server.writeChunk("dupChunk", data);
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            server.writeChunk("dupChunk", data);
        });
    }
}
