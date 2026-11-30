package video.v1;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

/** Tests the REAL v1 core in java/v1-basic (no local fakes). */
class VideoServiceTest {

    private InMemoryVideoService newService() {
        return new InMemoryVideoService();
    }

    private Video readyVideo(InMemoryVideoService svc) {
        UploadSession session = svc.initUpload(new InitUploadCommand("owner1", "title", 1_000_000L, 3));
        svc.uploadPart(session.sessionId, 1, "etag-1");
        svc.uploadPart(session.sessionId, 2, "etag-2");
        svc.uploadPart(session.sessionId, 3, "etag-3");
        return svc.completeUpload(session.sessionId, "complete-1");
    }

    @Test
    void testChunkedUploadTracksParts() {
        InMemoryVideoService svc = newService();
        UploadSession session = svc.initUpload(new InitUploadCommand("owner1", "t", 100L, 2));
        assertEquals(UploadStatus.INITIATED, session.status);
        assertEquals(0, session.uploadedParts);

        session = svc.uploadPart(session.sessionId, 1, "etag-a");
        assertEquals(UploadStatus.PARTIAL, session.status);
        assertEquals(1, session.uploadedParts);
        // re-upload replaces, does not double count
        session = svc.uploadPart(session.sessionId, 1, "etag-b");
        assertEquals(1, session.uploadedParts);
    }

    @Test
    void testUploadPartValidation() {
        InMemoryVideoService svc = newService();
        UploadSession session = svc.initUpload(new InitUploadCommand("owner1", "t", 100L, 2));
        assertThrows(IllegalArgumentException.class, () -> svc.uploadPart(session.sessionId, 0, "e"));
        assertThrows(IllegalArgumentException.class, () -> svc.uploadPart(session.sessionId, 3, "e"));
        assertThrows(IllegalArgumentException.class, () -> svc.uploadPart(session.sessionId, 1, ""));
        assertThrows(IllegalArgumentException.class, () -> svc.uploadPart("nope", 1, "e"));
    }

    @Test
    void testCompleteRequiresAllParts() {
        InMemoryVideoService svc = newService();
        UploadSession session = svc.initUpload(new InitUploadCommand("owner1", "t", 100L, 2));
        svc.uploadPart(session.sessionId, 1, "etag-1");
        assertThrows(IllegalStateException.class,
                () -> svc.completeUpload(session.sessionId, "k1"));
        assertFalse(svc.getManifest(session.videoId).isPresent());  // not READY
    }

    @Test
    void testCompleteIsIdempotentPerKey() {
        InMemoryVideoService svc = newService();
        Video video = readyVideo(svc);
        assertEquals(UploadStatus.READY, video.status);
        Video replay = svc.completeUpload("any-session", "complete-1");  // same key
        assertEquals(video.videoId, replay.videoId);  // same video, no re-processing
    }

    @Test
    void testManifestAndRenditionLadder() {
        InMemoryVideoService svc = newService();
        Video video = readyVideo(svc);
        Optional<Manifest> manifest = svc.getManifest(video.videoId);
        assertTrue(manifest.isPresent());
        assertEquals("ready", manifest.get().state);
        assertEquals("/videos/" + video.videoId + "/master.m3u8", manifest.get().path);

        List<Rendition> renditions = svc.listRenditions(video.videoId);
        assertEquals(5, renditions.size());
        assertEquals("240p", renditions.get(0).name);
        assertEquals(400L, renditions.get(0).bitrateKbps);
        assertEquals("1080p", renditions.get(4).name);
    }

    @Test
    void testAdaptiveBitrateSelection() {
        InMemoryVideoService svc = newService();
        Video video = readyVideo(svc);
        assertEquals("240p", svc.selectRendition(video.videoId, 100).get().name);    // floor
        assertEquals("240p", svc.selectRendition(video.videoId, 400).get().name);    // exact
        assertEquals("480p", svc.selectRendition(video.videoId, 2000).get().name); // highest <= bw
        assertEquals("1080p", svc.selectRendition(video.videoId, 50_000).get().name);
    }

    @Test
    void testUnknownVideo() {
        InMemoryVideoService svc = newService();
        assertFalse(svc.getManifest("nope").isPresent());
        assertTrue(svc.listRenditions("nope").isEmpty());
        assertFalse(svc.selectRendition("nope", 10_000).isPresent());
    }

    @Test
    void testInitUploadValidation() {
        InMemoryVideoService svc = newService();
        assertThrows(IllegalArgumentException.class,
                () -> svc.initUpload(new InitUploadCommand("o", "t", 0L, 1)));
        assertThrows(IllegalArgumentException.class,
                () -> svc.initUpload(new InitUploadCommand("o", "t", 100L, 0)));
    }
}
