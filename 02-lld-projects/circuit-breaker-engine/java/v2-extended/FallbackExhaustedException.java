import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Thrown when every strategy in a {@link FallbackChain} either was skipped or
 * itself failed.
 *
 * <p>Carries the names of the strategies that were tried, so a log line says
 * which degraded paths are broken rather than only that the request failed.
 */
public class FallbackExhaustedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final List<String> attempted;
    private final List<Throwable> fallbackFailures;

    public FallbackExhaustedException(String message, Throwable cause,
                                      List<String> attempted, List<Throwable> fallbackFailures) {
        super(message, cause);
        this.attempted = attempted != null
                ? Collections.unmodifiableList(new ArrayList<>(attempted))
                : Collections.<String>emptyList();
        this.fallbackFailures = fallbackFailures != null
                ? Collections.unmodifiableList(new ArrayList<>(fallbackFailures))
                : Collections.<Throwable>emptyList();
    }

    /** @return the names of the fallbacks that were tried, in order */
    public List<String> getAttempted() {
        return attempted;
    }

    /** @return the exceptions the fallbacks themselves threw, in order */
    public List<Throwable> getFallbackFailures() {
        return fallbackFailures;
    }
}
