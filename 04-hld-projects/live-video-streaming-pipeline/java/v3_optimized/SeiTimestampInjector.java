package v3_optimized;

/**
 * v3 optimization 2a (PITFALLS.md #3): stamps segments with absolute NTP
 * time at ingest.
 *
 * The stamp rides inside the video (an SEI NAL unit in the real
 * pipeline), so every player's renderer and the chat UI share one
 * timeline no matter how large each viewer's buffer is.
 */
public class SeiTimestampInjector {

    private final double streamStartNtp;
    private final double segmentDurationSeconds;

    public SeiTimestampInjector(double streamStartNtp, double segmentDurationSeconds) {
        this.streamStartNtp = streamStartNtp;
        this.segmentDurationSeconds = segmentDurationSeconds;
    }

    /** Absolute NTP timestamp of the segment's first frame. */
    public double stampSegment(int segmentId) {
        return streamStartNtp + segmentId * segmentDurationSeconds;
    }
}
