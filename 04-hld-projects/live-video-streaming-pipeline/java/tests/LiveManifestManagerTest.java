package v2_extended;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class LiveManifestManagerTest {

    @Test
    public void testAppendAndGetManifestNormalCase() {
        LiveManifestManager manager = new LiveManifestManager(3);
        manager.appendSegment("stream1", "1080p", "url1");
        manager.appendSegment("stream1", "1080p", "url2");

        List<LiveManifestManager.Segment> manifest = manager.getManifest("stream1");
        Assertions.assertEquals(2, manifest.size());
        Assertions.assertEquals("url1", manifest.get(0).url);
        Assertions.assertEquals("url2", manifest.get(1).url);
    }

    @Test
    public void testSlidingWindowEvictionEdgeCase() {
        // Window size 2
        LiveManifestManager manager = new LiveManifestManager(2);
        manager.appendSegment("stream1", "720p", "url1");
        manager.appendSegment("stream1", "720p", "url2");
        manager.appendSegment("stream1", "720p", "url3");

        List<LiveManifestManager.Segment> manifest = manager.getManifest("stream1");
        Assertions.assertEquals(2, manifest.size());
        Assertions.assertEquals("url2", manifest.get(0).url);
        Assertions.assertEquals("url3", manifest.get(1).url);
    }

    @Test
    public void testArchiveVodPreservesFullHistory() {
        LiveManifestManager manager = new LiveManifestManager(2);
        manager.appendSegment("stream1", "480p", "url1");
        manager.appendSegment("stream1", "480p", "url2");
        manager.appendSegment("stream1", "480p", "url3");

        List<LiveManifestManager.Segment> vod = manager.archiveVod("stream1");
        // History should contain all 3, even though manifest only has 2
        Assertions.assertEquals(3, vod.size());
        Assertions.assertEquals("url1", vod.get(0).url);
        Assertions.assertEquals("url3", vod.get(2).url);
    }
}
