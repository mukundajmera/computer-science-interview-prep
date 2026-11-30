package video.v1;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/**
 * In-memory v1 core for video streaming: chunked upload metadata with a
 * session state machine, rendition manifests generated at completion, and
 * an adaptive bitrate selector.
 *
 * Semantics (same as the Python v1):
 * - Upload parts are tracked per session; re-uploading a part number
 *   replaces its etag. completeUpload requires every expected part.
 * - completeUpload is idempotent per idempotency key: a replay returns
 *   the already-completed video without re-processing.
 * - On completion the video goes COMPLETING -> PROCESSING -> READY
 *   synchronously (in-memory stand-in for the transcode pipeline) and a
 *   fixed rendition ladder is produced (240p..1080p).
 * - Adaptive selection: the highest rendition at or below the available
 *   bandwidth; if the bandwidth is below the lowest rung, the lowest
 *   rung is returned (graceful degradation).
 * - getManifest returns the master manifest only once the video is READY.
 */
public final class InMemoryVideoService implements VideoService {

    /** Standard rendition ladder: name -> bitrate in kbps, ascending. */
    private static final TreeMap<Long, String> LADDER = new TreeMap<>();
    static {
        LADDER.put(400L, "240p");
        LADDER.put(800L, "360p");
        LADDER.put(1500L, "480p");
        LADDER.put(3000L, "720p");
        LADDER.put(6000L, "1080p");
    }

    private static final class SessionState {
        final String sessionId;
        final String videoId;
        final String ownerId;
        final int expectedParts;
        final Map<Integer, String> parts = new HashMap<>();  // partNumber -> etag
        UploadStatus status = UploadStatus.INITIATED;

        SessionState(String sessionId, String videoId, String ownerId, int expectedParts) {
            this.sessionId = sessionId;
            this.videoId = videoId;
            this.ownerId = ownerId;
            this.expectedParts = expectedParts;
        }
    }

    private final Map<String, SessionState> sessions = new HashMap<>();
    private final Map<String, Video> videos = new HashMap<>();
    private final Map<String, Manifest> manifests = new HashMap<>();
    private final Map<String, List<Rendition>> renditionsByVideo = new HashMap<>();
    private final Map<String, String> completedByIdempotencyKey = new HashMap<>();  // key -> videoId

    @Override
    public synchronized UploadSession initUpload(InitUploadCommand command) {
        if (command.expectedParts <= 0 || command.totalBytes <= 0) {
            throw new IllegalArgumentException("expectedParts and totalBytes must be > 0");
        }
        String sessionId = UUID.randomUUID().toString();
        String videoId = UUID.randomUUID().toString();
        SessionState state = new SessionState(sessionId, videoId, command.ownerId,
                command.expectedParts);
        sessions.put(sessionId, state);
        videos.put(videoId, new Video(videoId, command.ownerId, UploadStatus.INITIATED));
        return view(state);
    }

    @Override
    public synchronized UploadSession uploadPart(String sessionId, int partNumber, String etag) {
        SessionState state = sessions.get(sessionId);
        if (state == null) {
            throw new IllegalArgumentException("unknown upload session: " + sessionId);
        }
        if (state.status == UploadStatus.READY || state.status == UploadStatus.COMPLETING
                || state.status == UploadStatus.PROCESSING) {
            throw new IllegalStateException("upload already completed for session " + sessionId);
        }
        if (partNumber < 1 || partNumber > state.expectedParts) {
            throw new IllegalArgumentException("part number out of range: " + partNumber);
        }
        if (etag == null || etag.isEmpty()) {
            throw new IllegalArgumentException("etag must be non-empty");
        }
        state.parts.put(partNumber, etag);  // re-upload of a part replaces its etag
        state.status = UploadStatus.PARTIAL;
        videos.put(state.videoId, new Video(state.videoId, state.ownerId, UploadStatus.PARTIAL));
        return view(state);
    }

    @Override
    public synchronized Video completeUpload(String sessionId, String idempotencyKey) {
        String priorVideoId = completedByIdempotencyKey.get(idempotencyKey);
        if (priorVideoId != null) {
            return videos.get(priorVideoId);  // idempotent replay
        }
        SessionState state = sessions.get(sessionId);
        if (state == null) {
            throw new IllegalArgumentException("unknown upload session: " + sessionId);
        }
        state.status = UploadStatus.COMPLETING;
        if (state.parts.size() != state.expectedParts) {
            state.status = UploadStatus.PARTIAL;
            throw new IllegalStateException("missing parts: got " + state.parts.size()
                    + " of " + state.expectedParts);
        }
        Set<Integer> expected = new HashSet<>();
        for (int i = 1; i <= state.expectedParts; i++) expected.add(i);
        if (!state.parts.keySet().equals(expected)) {
            state.status = UploadStatus.PARTIAL;
            throw new IllegalStateException("part numbers are not exactly 1.." + state.expectedParts);
        }

        // In-memory stand-in for the transcode pipeline.
        state.status = UploadStatus.PROCESSING;
        List<Rendition> renditions = new ArrayList<>();
        for (Map.Entry<Long, String> rung : LADDER.entrySet()) {
            renditions.add(new Rendition(rung.getValue(), rung.getKey(),
                    "/videos/" + state.videoId + "/" + rung.getValue() + ".m3u8"));
        }
        renditionsByVideo.put(state.videoId, renditions);
        manifests.put(state.videoId, new Manifest(state.videoId,
                "/videos/" + state.videoId + "/master.m3u8", "ready"));

        state.status = UploadStatus.READY;
        Video video = new Video(state.videoId, state.ownerId, UploadStatus.READY);
        videos.put(state.videoId, video);
        completedByIdempotencyKey.put(idempotencyKey, state.videoId);
        return video;
    }

    @Override
    public synchronized Optional<Manifest> getManifest(String videoId) {
        Video video = videos.get(videoId);
        if (video == null || video.status != UploadStatus.READY) {
            return Optional.empty();
        }
        return Optional.ofNullable(manifests.get(videoId));
    }

    /** Renditions for a READY video, ascending bitrate. Empty otherwise. */
    public synchronized List<Rendition> listRenditions(String videoId) {
        Video video = videos.get(videoId);
        if (video == null || video.status != UploadStatus.READY) {
            return List.of();
        }
        return new ArrayList<>(renditionsByVideo.getOrDefault(videoId, List.of()));
    }

    /**
     * Adaptive bitrate selection: the highest rendition at or below
     * bandwidthKbps; the lowest rung when bandwidth is below it.
     */
    public synchronized Optional<Rendition> selectRendition(String videoId, long bandwidthKbps) {
        List<Rendition> renditions = listRenditions(videoId);
        if (renditions.isEmpty()) {
            return Optional.empty();
        }
        Rendition best = renditions.get(0);  // lowest rung: graceful floor
        for (Rendition rendition : renditions) {
            if (rendition.bitrateKbps <= bandwidthKbps) {
                best = rendition;
            } else {
                break;
            }
        }
        return Optional.of(best);
    }

    private static UploadSession view(SessionState state) {
        return new UploadSession(state.sessionId, state.videoId, state.status,
                state.expectedParts, state.parts.size());
    }
}
