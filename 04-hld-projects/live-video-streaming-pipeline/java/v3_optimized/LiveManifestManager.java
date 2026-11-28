package v3_optimized;

/**
 * v2 parity alias: sliding live window plus full history for VOD
 * archival. Carries no new state, so behavior is identical to the merged
 * v2 class.
 */
public class LiveManifestManager extends v2_extended.LiveManifestManager {
    public LiveManifestManager(int windowSize) {
        super(windowSize);
    }

    public LiveManifestManager() {
        super();
    }
}
