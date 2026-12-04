package tests;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import v2_compression.GorillaCompression;

/**
 * Tests for the v2 GorillaCompression: delta-of-delta timestamp compression
 * round trips, including the equal-delta fast path and varying deltas.
 */
public class GorillaCompressionV2Test {

    private static List<Long> roundTrip(long[] timestamps) {
        GorillaCompression.Compressor c = new GorillaCompression.Compressor();
        for (long t : timestamps) {
            c.addTimestamp(t);
        }
        GorillaCompression.Decompressor d = new GorillaCompression.Decompressor(c.writer.bits);
        return d.readTimestamps(timestamps.length);
    }

    @Test
    public void testEqualDeltasRoundTrip() {
        long[] timestamps = {1600000000L, 1600000015L, 1600000030L, 1600000045L, 1600000060L};
        List<Long> res = roundTrip(timestamps);
        for (int i = 0; i < timestamps.length; i++) {
            assertEquals(timestamps[i], res.get(i), "index " + i);
        }
    }

    @Test
    public void testVaryingDeltasRoundTrip() {
        // Deltas 15, 15, 16, 14, 1000, 15 exercise several delta-of-delta paths.
        long[] timestamps = {100, 115, 130, 146, 160, 1160, 1175};
        List<Long> res = roundTrip(timestamps);
        for (int i = 0; i < timestamps.length; i++) {
            assertEquals(timestamps[i], res.get(i), "index " + i);
        }
    }

    @Test
    public void testEveryDeltaOfDeltaTierRoundTrips() {
        // Tier mapping (encoder windows): 9-bit (100, -100, 200),
        // 12-bit (-300, 500, -500), 32-bit (3000, -3000, 100000, -100000).
        // No nonzero dod lands in the 7-bit window (-63..64); dod 0 uses the
        // 1-bit fast path and is covered by testEqualDeltasRoundTrip.
        long[] ds = {100, -100, 200, -300, 500, -500, 3000, -3000, 100000, -100000};
        for (long d : ds) {
            List<Long> res = roundTrip(new long[]{1000, 1015, 1030 + d});
            assertEquals(List.of(1000L, 1015L, 1030 + d), res, "dod " + d);
        }
    }

    @Test
    public void testSingleAndZeroTimestamps() {
        // Edge: a single timestamp round trips through the 64-bit header only.
        List<Long> res = roundTrip(new long[]{42});
        assertEquals(List.of(42L), res);
        // Edge: reading zero timestamps yields an empty list.
        GorillaCompression.Decompressor d =
                new GorillaCompression.Decompressor(new GorillaCompression.BitWriter().bits);
        assertTrue(d.readTimestamps(0).isEmpty());
    }
}
