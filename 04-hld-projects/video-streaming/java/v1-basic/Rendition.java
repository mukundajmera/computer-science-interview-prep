package video.v1;

/** One transcoded bitrate rendition of a video. */
public final class Rendition {
    public final String name;          // e.g. "720p"
    public final long bitrateKbps;
    public final String playlistPath;  // per-rendition playlist

    public Rendition(String name, long bitrateKbps, String playlistPath) {
        this.name = name;
        this.bitrateKbps = bitrateKbps;
        this.playlistPath = playlistPath;
    }
}
