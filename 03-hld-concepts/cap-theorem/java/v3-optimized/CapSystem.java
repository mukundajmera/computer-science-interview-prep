import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/** CAP simulator v3: AP reads are served stale only within a staleness bound. */
public class CapSystem {
    public enum Mode { CP, AP }

    public static final String REJECTED = "REJECTED_FOR_CONSISTENCY";
    public static final String STALE_OK = "STALE_OK";
    public static final String TOO_STALE = "REJECTED_STALENESS_EXCEEDED";
    public static final String OK = "OK";

    private final Mode defaultMode;
    private final Map<String, Mode> overrides = new HashMap<>();
    private final long maxStalenessMs;
    private final LongSupplier clock;
    private Long partitionStartedAt;

    public CapSystem(Mode defaultMode, Map<String, Mode> overrides, long maxStalenessMs, LongSupplier clock) {
        if (defaultMode == null) {
            throw new IllegalArgumentException("mode must not be null");
        }
        if (maxStalenessMs < 0) {
            throw new IllegalArgumentException("maxStalenessMs must not be negative");
        }
        if (clock == null) {
            throw new IllegalArgumentException("clock must not be null");
        }
        this.defaultMode = defaultMode;
        this.maxStalenessMs = maxStalenessMs;
        this.clock = clock;
        if (overrides != null) {
            for (Map.Entry<String, Mode> entry : overrides.entrySet()) {
                checkOperation(entry.getKey());
                if (entry.getValue() == null) {
                    throw new IllegalArgumentException("override for '" + entry.getKey() + "' must not be null");
                }
                this.overrides.put(entry.getKey(), entry.getValue());
            }
        }
    }

    public CapSystem(Mode defaultMode, Map<String, Mode> overrides) {
        this(defaultMode, overrides, 5000, CapSystem::monotonicMillis);
    }

    // Monotonic, so a wall-clock adjustment cannot make the staleness jump or go negative.
    private static long monotonicMillis() {
        return System.nanoTime() / 1_000_000L;
    }

    // Blank means empty or only whitespace, like Python's str.isspace(): that includes non-breaking
    // and other Unicode spaces and U+0085, which Character.isWhitespace misses.
    private static boolean isBlank(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (!Character.isWhitespace(c) && !Character.isSpaceChar(c) && c != 0x85) {
                return false;
            }
        }
        return true;
    }

    private static void checkOperation(String operation) {
        if (operation == null || isBlank(operation)) {
            throw new IllegalArgumentException("operation must be a non-blank string");
        }
    }

    public long maxStalenessMs() {
        return maxStalenessMs;
    }

    public synchronized boolean isPartitioned() {
        return partitionStartedAt != null;
    }

    public synchronized void startPartition() {
        // A second call keeps the first start time: the partition did not restart.
        if (partitionStartedAt == null) {
            partitionStartedAt = clock.getAsLong();
        }
    }

    public synchronized void heal() {
        partitionStartedAt = null;
    }

    public synchronized long stalenessMs() {
        return partitionStartedAt == null ? 0 : Math.max(0L, clock.getAsLong() - partitionStartedAt);
    }

    public Mode modeFor(String operation) {
        checkOperation(operation);
        return overrides.getOrDefault(operation, defaultMode);
    }

    public synchronized String read(String operation) {
        Mode mode = modeFor(operation);
        if (partitionStartedAt == null) {
            return OK;
        }
        if (mode == Mode.CP) {
            return REJECTED;
        }
        return stalenessMs() > maxStalenessMs ? TOO_STALE : STALE_OK;
    }
}
