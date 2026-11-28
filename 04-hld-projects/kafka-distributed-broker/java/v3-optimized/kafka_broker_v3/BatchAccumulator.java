package kafka_broker_v3;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;
import java.util.zip.Deflater;

/**
 * v3 producer batching with compression (PITFALLS.md "Ignoring the
 * Network").
 *
 * At the DESIGN doc's 5M events/sec, one network request per message is
 * the bottleneck; real producers accumulate per-partition batches and
 * send on a size or linger trigger, compressed. BatchAccumulator buffers
 * messages per partition, flushes a deflate-compressed batch when the
 * buffered bytes reach batchSizeBytes or the linger window expires
 * (injectable clock), and refuses to buffer past maxBufferedBytes across
 * ALL partitions with a BackpressureError: memory stays bounded when the
 * broker is slow, which is the back-pressure story the pitfalls doc asks
 * for. Flush order per partition is append order; the compression ratio
 * is reported so tests can prove the bytes on the wire shrink.
 */
public class BatchAccumulator {

    public static class CompressedBatch {
        public final String partitionId;
        public final List<byte[]> messages;
        public final int uncompressedBytes;
        public final byte[] compressedPayload;

        CompressedBatch(String partitionId, List<byte[]> messages) {
            this.partitionId = partitionId;
            this.messages = new ArrayList<>(messages);
            int total = 0;
            for (byte[] m : this.messages) {
                total += m.length;
            }
            this.uncompressedBytes = total;
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            for (byte[] m : this.messages) {
                byte[] len = ByteBuffer.allocate(4).putInt(m.length).array();
                raw.write(len, 0, len.length);
                raw.write(m, 0, m.length);
            }
            Deflater deflater = new Deflater();
            deflater.setInput(raw.toByteArray());
            deflater.finish();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[256];
            while (!deflater.finished()) {
                int n = deflater.deflate(buffer);
                out.write(buffer, 0, n);
            }
            deflater.end();
            this.compressedPayload = out.toByteArray();
        }

        public int compressedBytes() {
            return compressedPayload.length;
        }

        public double compressionRatio() {
            return uncompressedBytes == 0 ? 1.0 : (double) compressedPayload.length / uncompressedBytes;
        }
    }

    private static class Buffer {
        final List<byte[]> messages = new ArrayList<>();
        int bufferedBytes = 0;
        final long firstEnqueueMillis;

        Buffer(long firstEnqueueMillis) {
            this.firstEnqueueMillis = firstEnqueueMillis;
        }
    }

    private final int batchSizeBytes;
    private final long lingerMillis;
    private final int maxBufferedBytes;
    private final LongSupplier clockMillis;
    private final Map<String, Buffer> buffers = new HashMap<>();

    public BatchAccumulator(int batchSizeBytes, long lingerMillis, int maxBufferedBytes,
                            LongSupplier clockMillis) {
        if (batchSizeBytes < 1 || maxBufferedBytes < batchSizeBytes) {
            throw new IllegalArgumentException("maxBufferedBytes must fit at least one batch");
        }
        this.batchSizeBytes = batchSizeBytes;
        this.lingerMillis = lingerMillis;
        this.maxBufferedBytes = maxBufferedBytes;
        this.clockMillis = clockMillis;
    }

    /** Buffers a message; returns a flushed batch when the partition's
     * buffer reaches batchSizeBytes, else null. */
    public CompressedBatch add(String partitionId, byte[] data) {
        long now = clockMillis.getAsLong();
        Buffer buffer = buffers.computeIfAbsent(partitionId, k -> new Buffer(now));
        if (pendingBytes() + data.length > maxBufferedBytes) {
            throw new BackpressureError("accumulator byte bound reached; flush before producing more");
        }
        buffer.messages.add(data);
        buffer.bufferedBytes += data.length;
        if (buffer.bufferedBytes >= batchSizeBytes) {
            return flush(partitionId);
        }
        return null;
    }

    /** Flushes every partition whose oldest buffered message has waited at
     * least lingerMillis. Size-triggered flushes don't wait. */
    public List<CompressedBatch> pollDue() {
        long now = clockMillis.getAsLong();
        List<String> due = new ArrayList<>();
        for (Map.Entry<String, Buffer> entry : buffers.entrySet()) {
            if (now - entry.getValue().firstEnqueueMillis >= lingerMillis) {
                due.add(entry.getKey());
            }
        }
        List<CompressedBatch> flushed = new ArrayList<>();
        for (String partitionId : due) {
            flushed.add(flush(partitionId));
        }
        return flushed;
    }

    private CompressedBatch flush(String partitionId) {
        Buffer buffer = buffers.remove(partitionId);
        return new CompressedBatch(partitionId, buffer.messages);
    }

    public int pendingBytes() {
        int total = 0;
        for (Buffer buffer : buffers.values()) {
            total += buffer.bufferedBytes;
        }
        return total;
    }
}
