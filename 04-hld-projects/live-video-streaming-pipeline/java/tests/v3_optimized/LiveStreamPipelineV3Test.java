package v3_optimized;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * v3 test suite: ingest routing, SEI chat sync, join rate limiting, and
 * the v1/v2 scenarios re-run against the v3 classes.
 */
public class LiveStreamPipelineV3Test {

    // --- Optimization 1: latency-aware global ingest routing -----------

    private IngestRouter makeRouter() {
        Map<String, Integer> regions = new HashMap<>();
        regions.put("af-south-1", 1);
        regions.put("eu-west-1", 1);
        regions.put("us-east-1", 1);
        Map<String, Double> latencies = new HashMap<>();
        latencies.put("creator-za|af-south-1", 15.0);
        latencies.put("creator-za|eu-west-1", 140.0);
        latencies.put("creator-za|us-east-1", 250.0);
        return new IngestRouter(regions,
                (creator, region) -> latencies.get(creator + "|" + region));
    }

    @Test
    public void testRoutesToLowestLatencyRegion() {
        IngestRouter router = makeRouter();
        assertEquals("af-south-1", router.route("creator-za", "s1"));
        assertEquals(1, router.regionLoad("af-south-1"));
    }

    @Test
    public void testFullRegionFailsOverToNextNearest() {
        IngestRouter router = makeRouter();
        router.route("creator-za", "s1"); // fills af-south-1 (capacity 1)
        assertEquals("eu-west-1", router.route("creator-za", "s2"));
    }

    @Test
    public void testUnhealthyRegionIsSkipped() {
        IngestRouter router = makeRouter();
        router.markUnhealthy("af-south-1");
        router.markUnhealthy("eu-west-1");
        assertEquals("us-east-1", router.route("creator-za", "s1"));
        router.markHealthy("af-south-1");
        assertEquals("af-south-1", router.route("creator-za", "s2"));
    }

    @Test
    public void testAllRegionsFullOrDownRaises() {
        IngestRouter router = makeRouter();
        router.route("creator-za", "s1");
        router.route("creator-za", "s2");
        router.route("creator-za", "s3");
        assertThrows(IllegalStateException.class, () -> router.route("creator-za", "s4"));
    }

    @Test
    public void testReleaseFreesTheSlot() {
        IngestRouter router = makeRouter();
        router.route("creator-za", "s1");
        assertTrue(router.release("s1"));
        assertEquals(0, router.regionLoad("af-south-1"));
        assertFalse(router.release("s1"));
        // The slot is free, so the next stream gets the nearest region again.
        assertEquals("af-south-1", router.route("creator-za", "s2"));
    }

    @Test
    public void testDuplicateStreamRejected() {
        IngestRouter router = makeRouter();
        router.route("creator-za", "s1");
        assertThrows(IllegalArgumentException.class, () -> router.route("creator-za", "s1"));
    }

    @Test
    public void testLatencyTieBreaksOnRegionId() {
        Map<String, Integer> regions = new HashMap<>();
        regions.put("b-region", 2);
        regions.put("a-region", 2);
        IngestRouter router = new IngestRouter(regions, (creator, region) -> 50.0);
        assertEquals("a-region", router.route("creator", "s1"));
    }

    // --- Optimization 2: SEI-timestamped chat synchronization ----------

    @Test
    public void testSeiStampsAlignedToSegmentGrid() {
        SeiTimestampInjector injector = new SeiTimestampInjector(1000.0, 2.0);
        assertEquals(1000.0, injector.stampSegment(0), 1e-9);
        assertEquals(1006.0, injector.stampSegment(3), 1e-9);
    }

    @Test
    public void testFutureMessageHeldUntilVideoCatchesUp() {
        // PITFALLS.md #3: a viewer with a 5s buffer must not see the
        // spoiler the real-time chat already received.
        ChatSynchronizer chat = new ChatSynchronizer();
        chat.post(1010.0, "what a goal!");
        assertTrue(chat.renderable(1004.0).isEmpty());
        assertEquals(Arrays.asList("what a goal!"), chat.renderable(1010.0));
    }

    @Test
    public void testMessagesRenderInTimestampOrderDespiteArrivalOrder() {
        ChatSynchronizer chat = new ChatSynchronizer();
        chat.post(1006.0, "later");
        chat.post(1002.0, "earlier");
        assertEquals(Arrays.asList("earlier", "later"), chat.renderable(1010.0));
    }

    @Test
    public void testEachMessageRendersExactlyOnce() {
        ChatSynchronizer chat = new ChatSynchronizer();
        chat.post(1002.0, "hi");
        assertEquals(Arrays.asList("hi"), chat.renderable(1005.0));
        assertTrue(chat.renderable(1005.0).isEmpty());
        assertEquals(0, chat.pendingCount());
    }

    @Test
    public void testPendingBoundDropsOldestAndCounts() {
        ChatSynchronizer chat = new ChatSynchronizer(3);
        for (int i = 0; i < 5; i++) {
            chat.post(1000.0 + i, "m" + i);
        }
        assertEquals(3, chat.pendingCount());
        assertEquals(2, chat.droppedCount());
        assertEquals(Arrays.asList("m2", "m3", "m4"), chat.renderable(2000.0));
    }

    // --- Optimization 3: viewer-join token-bucket burst protection -----

    private static class MutableClock implements java.util.function.Supplier<Double> {
        double now = 0.0;
        public Double get() { return now; }
    }

    @Test
    public void testBurstUpToCapacityThenRejected() {
        MutableClock clock = new MutableClock();
        ViewerJoinRateLimiter limiter = new ViewerJoinRateLimiter(3, 10.0, clock);
        assertTrue(limiter.tryJoin("s1"));
        assertTrue(limiter.tryJoin("s1"));
        assertTrue(limiter.tryJoin("s1"));
        assertFalse(limiter.tryJoin("s1"));
        assertEquals(1, limiter.rejectedJoins());
    }

    @Test
    public void testTokensRefillWithTime() {
        MutableClock clock = new MutableClock();
        ViewerJoinRateLimiter limiter = new ViewerJoinRateLimiter(2, 10.0, clock);
        assertTrue(limiter.tryJoin("s1"));
        assertTrue(limiter.tryJoin("s1"));
        assertFalse(limiter.tryJoin("s1"));
        clock.now = 0.1; // one token refills at 10/s
        assertTrue(limiter.tryJoin("s1"));
        assertFalse(limiter.tryJoin("s1"));
    }

    @Test
    public void testRefillCappedAtBurstCapacity() {
        MutableClock clock = new MutableClock();
        ViewerJoinRateLimiter limiter = new ViewerJoinRateLimiter(2, 10.0, clock);
        clock.now = 100.0; // ages pass; the bucket must not overfill
        assertTrue(limiter.tryJoin("s1"));
        assertTrue(limiter.tryJoin("s1"));
        assertFalse(limiter.tryJoin("s1"));
    }

    @Test
    public void testBucketsArePerStream() {
        MutableClock clock = new MutableClock();
        ViewerJoinRateLimiter limiter = new ViewerJoinRateLimiter(1, 1.0, clock);
        assertTrue(limiter.tryJoin("s1"));
        assertFalse(limiter.tryJoin("s1"));
        assertTrue(limiter.tryJoin("s2")); // another stream unaffected
    }

    // Review round 2 (B): eviction must look at PROJECTED tokens - an
    // idle bucket refills over time even though its stored level still
    // shows it partially drained.
    @Test
    public void testIdleRefilledBucketsEvictAtTheBound() {
        MutableClock clock = new MutableClock();
        ViewerJoinRateLimiter limiter = new ViewerJoinRateLimiter(5, 1.0, clock, 3);
        for (int i = 0; i < 10; i++) {
            assertTrue(limiter.tryJoin("s" + i));
            assertTrue(limiter.trackedStreams() <= 3);
            clock.now += 1000.0; // every earlier bucket refills to full
        }
        assertEquals(3, limiter.trackedStreams());
    }

    // Review round 2 (A): a spray of one-off joins across many distinct
    // streams with a slow refill keeps every bucket below full; the LRU
    // fallback must still hold the bound.
    @Test
    public void testSprayRaidNeverExceedsTheBound() {
        MutableClock clock = new MutableClock();
        ViewerJoinRateLimiter limiter = new ViewerJoinRateLimiter(5, 0.001, clock, 3);
        for (int i = 0; i < 100; i++) {
            assertTrue(limiter.tryJoin("spray-" + i));
            assertTrue(limiter.trackedStreams() <= 3);
        }
        assertEquals(3, limiter.trackedStreams());
        // Trade-off: the evicted stream's burst allowance reset, so its
        // next join starts from a fresh full bucket.
        assertTrue(limiter.tryJoin("spray-0"));
    }

    @Test
    public void testInvalidConfigurationRejected() {
        MutableClock clock = new MutableClock();
        assertThrows(IllegalArgumentException.class,
                () -> new ViewerJoinRateLimiter(0, 1.0, clock));
        assertThrows(IllegalArgumentException.class,
                () -> new ViewerJoinRateLimiter(1, 0.0, clock));
    }

    // --- v1/v2 parity through the v3 classes ---------------------------

    @Test
    public void testIngestSessionTracking() {
        LiveStreamIngestServer server = new LiveStreamIngestServer();
        assertTrue(server.startSession("stream1"));
        assertFalse(server.startSession("stream1"));
        assertTrue(server.isActive("stream1"));
        assertTrue(server.endSession("stream1"));
        assertFalse(server.isActive("stream1"));
    }

    @Test
    public void testTranscodeFailoverWithAlignedKeyframes() {
        AbrTranscoderLadder ladder = new AbrTranscoderLadder(Arrays.asList("gpu-1", "gpu-2"));
        ladder.failNode("gpu-1");
        Map<String, AbrTranscoderLadder.RenditionOutput> output =
                ladder.transcodeSegmentResilient("s1", 3, 2.0);
        assertEquals(4, output.size());
        for (AbrTranscoderLadder.RenditionOutput rendition : output.values()) {
            assertEquals("gpu-2", rendition.node);
            assertEquals(6.0, rendition.keyframeTs, 1e-9); // one aligned IDR boundary
        }
        ladder.failNode("gpu-2");
        assertThrows(RuntimeException.class, () -> ladder.transcodeSegmentResilient("s1", 4));
    }

    @Test
    public void testManifestWindowAndVodArchive() {
        LiveManifestManager manager = new LiveManifestManager(3);
        for (int i = 0; i < 5; i++) {
            manager.appendSegment("s1", "1080p", "seg_" + i + ".ts");
        }
        List<LiveManifestManager.Segment> manifest = manager.getManifest("s1");
        assertEquals(3, manifest.size());
        assertEquals("seg_2.ts", manifest.get(0).url);
        assertEquals("seg_4.ts", manifest.get(2).url);
        List<LiveManifestManager.Segment> vod = manager.archiveVod("s1");
        assertEquals(5, vod.size());
        assertEquals("seg_0.ts", vod.get(0).url);
    }

    @Test
    public void testSingleflightCollapsesConcurrentMisses() throws InterruptedException {
        OriginShieldTree tree = new OriginShieldTree(10, key -> {
            try { Thread.sleep(50); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            return "payload";
        });
        List<String> results = Collections.synchronizedList(new ArrayList<>());
        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            Thread t = new Thread(() -> results.add(tree.fetch("seg_0.m4s")));
            threads.add(t);
            t.start();
        }
        for (Thread t : threads) {
            t.join();
        }
        assertEquals(20, results.size());
        for (String result : results) {
            assertEquals("payload", result);
        }
        assertEquals(1, tree.getOriginReads()); // 20 viewers, ONE origin read
    }

    @Test
    public void testLruBoundEvictsOldest() {
        OriginShieldTree tree = new OriginShieldTree(2);
        for (int i = 0; i < 4; i++) {
            tree.writeToOrigin("seg_" + i, "data" + i);
            tree.fetch("seg_" + i);
        }
        assertTrue(tree.l1Size() <= 2);
    }
}
