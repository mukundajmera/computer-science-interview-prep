import java.util.HashMap;
import java.util.Map;

/** CAP simulator v2: the CP or AP choice is made per operation, with a default mode. */
public class CapSystem {
    public enum Mode { CP, AP }

    public static final String REJECTED = "REJECTED_FOR_CONSISTENCY";
    public static final String STALE_OK = "STALE_OK";
    public static final String OK = "OK";

    private final Mode defaultMode;
    private final Map<String, Mode> overrides = new HashMap<>();

    public CapSystem(Mode defaultMode, Map<String, Mode> overrides) {
        if (defaultMode == null) {
            throw new IllegalArgumentException("mode must not be null");
        }
        this.defaultMode = defaultMode;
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

    public Mode modeFor(String operation) {
        checkOperation(operation);
        return overrides.getOrDefault(operation, defaultMode);
    }

    public String read(String operation, boolean partitioned) {
        Mode mode = modeFor(operation);
        if (!partitioned) {
            return OK;
        }
        return mode == Mode.CP ? REJECTED : STALE_OK;
    }
}
