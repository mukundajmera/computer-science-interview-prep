package v2_compression;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;
import java.util.ArrayList;

public class GorillaCompressionTest {

    @Test
    public void testNormalCompressionAndDecompression() {
        GorillaCompression.Compressor compressor = new GorillaCompression.Compressor();
        long t1 = 1000L;
        long t2 = 1010L;
        long t3 = 1020L;
        
        compressor.addTimestamp(t1);
        compressor.addTimestamp(t2);
        compressor.addTimestamp(t3);
        
        GorillaCompression.Decompressor decompressor = new GorillaCompression.Decompressor(compressor.writer.bits);
        List<Long> result = decompressor.readTimestamps(3);
        
        Assertions.assertEquals(3, result.size());
        Assertions.assertEquals(t1, result.get(0));
        Assertions.assertEquals(t2, result.get(1));
        Assertions.assertEquals(t3, result.get(2));
    }

    @Test
    public void testEmptyInputHandling() {
        GorillaCompression.Compressor compressor = new GorillaCompression.Compressor();
        GorillaCompression.Decompressor decompressor = new GorillaCompression.Decompressor(compressor.writer.bits);
        
        List<Long> result = decompressor.readTimestamps(0);
        
        Assertions.assertEquals(0, result.size());
    }

    @Test
    public void testBitReaderOutOfBounds() {
        List<Integer> bits = new ArrayList<>();
        bits.add(1);
        GorillaCompression.BitReader reader = new GorillaCompression.BitReader(bits);
        
        // Read existing bit
        Assertions.assertEquals(1, reader.readBit());
        // Read out of bounds, should return 0 per implementation
        Assertions.assertEquals(0, reader.readBit());
        Assertions.assertEquals(0, reader.readBit());
    }
}
