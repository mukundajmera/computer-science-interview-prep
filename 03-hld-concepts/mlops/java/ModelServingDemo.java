import java.util.ArrayList;
import java.util.List;

/**
 * Runnable demo for model-inference-serving.md.
 *
 * Covers the doc's three ideas with exact counts, never wall time:
 * KV cache memory math (the LLaMA 2 70B worked example), static vs
 * continuous batching slot utilization, and PagedAttention-style block
 * allocation versus contiguous pre-allocation.
 */
public class ModelServingDemo {

    public static final int KV_FACTOR_KEY_AND_VALUE = 2;
    public static final int DEFAULT_BLOCK_SIZE = 16;

    /** 2 x Layers x Heads x Head Dimension x Precision, per the doc. */
    public static long kvCacheBytesPerToken(int layers, int heads, int headDim, int precisionBytes) {
        return (long) KV_FACTOR_KEY_AND_VALUE * layers * heads * headDim * precisionBytes;
    }

    /**
     * Fixed batches; each batch waits for its longest request.
     * Returns {busySlotIterations, idleSlotIterations}.
     */
    public static long[] simulateStaticBatching(int[] outputLengths, int batchSize) {
        long busy = 0;
        long idle = 0;
        for (int start = 0; start < outputLengths.length; start += batchSize) {
            int end = Math.min(start + batchSize, outputLengths.length);
            int longest = 0;
            for (int i = start; i < end; i++) {
                longest = Math.max(longest, outputLengths[i]);
            }
            for (int i = start; i < end; i++) {
                busy += outputLengths[i];
                idle += longest - outputLengths[i];
            }
        }
        return new long[]{busy, idle};
    }

    /**
     * Iteration-level scheduling (ORCA): completed requests are evicted
     * and waiting ones injected at every token-generation step.
     * Returns {busySlotIterations, idleSlotIterations}.
     */
    public static long[] simulateContinuousBatching(int[] outputLengths, int batchSize) {
        List<Integer> queue = new ArrayList<>();
        for (int length : outputLengths) {
            queue.add(length);
        }
        List<Integer> active = new ArrayList<>();
        long busy = 0;
        long idle = 0;
        while (!active.isEmpty() || !queue.isEmpty()) {
            while (active.size() < batchSize && !queue.isEmpty()) {
                active.add(queue.remove(0));
            }
            int generated = active.size();
            List<Integer> next = new ArrayList<>();
            for (int remaining : active) {
                if (remaining - 1 > 0) {
                    next.add(remaining - 1);
                }
            }
            active = next;
            busy += generated;
            idle += batchSize - generated;
        }
        return new long[]{busy, idle};
    }

    /** Blocks allocated on demand; internal waste is under one block. */
    public static int pagedBlocksNeeded(int tokens, int blockSize) {
        if (tokens < 0 || blockSize < 1) {
            throw new IllegalArgumentException("tokens >= 0 and blockSize >= 1 required");
        }
        return tokens == 0 ? 0 : (tokens + blockSize - 1) / blockSize;
    }

    /** Classic pre-allocation reserves the maximum for every request. */
    public static int contiguousSlotsReserved(int maxSequenceLength) {
        return maxSequenceLength;
    }

    public static void main(String[] args) {
        long perToken = kvCacheBytesPerToken(80, 64, 128, 2);
        System.out.println("KV cache bytes per token (LLaMA 2 70B, fp16): " + perToken);
        int[] requests = {4, 1, 1, 1};
        long[] staticResult = simulateStaticBatching(requests, 2);
        long[] contResult = simulateContinuousBatching(requests, 2);
        System.out.println("static (busy, idle): " + staticResult[0] + ", " + staticResult[1]);
        System.out.println("continuous (busy, idle): " + contResult[0] + ", " + contResult[1]);
        int blocks = pagedBlocksNeeded(33, DEFAULT_BLOCK_SIZE);
        System.out.println("paged blocks for 33 tokens: " + blocks
                + " slots used: " + blocks * DEFAULT_BLOCK_SIZE
                + " vs contiguous reserved: " + contiguousSlotsReserved(2048));
    }
}
