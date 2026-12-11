import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ordered chain of fallback strategies: the first one that answers wins.
 *
 * <p>v1 took a single fallback, so the degraded path had one step: if that step
 * was the thing that was down, the request failed with a fallback error and the
 * original cause was lost. A chain makes the degradation explicit: try the
 * cache, then the static default, then give up. A strategy that throws is
 * treated as a failed step and the next one runs, so one broken degraded path
 * does not take the others with it.
 *
 * <p>When every strategy has been tried and none produced a value, the chain
 * throws {@link FallbackExhaustedException} carrying the names it tried and the
 * exceptions they threw. The original failure stays attached as the cause.
 *
 * <p>Thread Safety: Immutable after {@link Builder#build()}; strategies are
 * invoked as given.
 * Time Complexity: O(S) for S strategies.
 * Space Complexity: O(S).
 *
 * @param <T> result type
 */
public final class FallbackChain<T> {

    /** One named step in the chain. */
    public static final class Step<T> {
        private final String name;
        private final FallbackStrategy<T> strategy;

        private Step(String name, FallbackStrategy<T> strategy) {
            this.name = name;
            this.strategy = strategy;
        }

        public String getName() {
            return name;
        }

        public FallbackStrategy<T> getStrategy() {
            return strategy;
        }
    }

    /** Builder that rejects unnamed or null steps early. */
    public static final class Builder<T> {
        private final List<Step<T>> steps = new ArrayList<>();

        public Builder<T> then(String name, FallbackStrategy<T> strategy) {
            if (name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("fallback name must not be null or blank");
            }
            if (strategy == null) {
                throw new IllegalArgumentException("fallback strategy must not be null");
            }
            steps.add(new Step<>(name.trim(), strategy));
            return this;
        }

        public FallbackChain<T> build() {
            return new FallbackChain<>(steps);
        }
    }

    private final List<Step<T>> steps;

    private FallbackChain(List<Step<T>> steps) {
        this.steps = Collections.unmodifiableList(new ArrayList<>(steps));
    }

    public static <T> Builder<T> builder() {
        return new Builder<>();
    }

    /** An empty chain: every failure is reported as exhausted. */
    public static <T> FallbackChain<T> empty() {
        return new FallbackChain<>(Collections.<Step<T>>emptyList());
    }

    /**
     * Runs the strategies in order and returns the first value produced.
     *
     * @param cause the failure that triggered the degraded path
     * @return the first fallback value
     * @throws FallbackExhaustedException when no strategy produced a value
     */
    public T execute(Throwable cause) {
        List<String> attempted = new ArrayList<>();
        List<Throwable> failures = new ArrayList<>();
        for (Step<T> step : steps) {
            attempted.add(step.getName());
            try {
                return step.getStrategy().execute(cause);
            } catch (RuntimeException e) {
                failures.add(e);
            }
        }
        throw new FallbackExhaustedException(
                "all " + attempted.size() + " fallbacks failed: " + attempted, cause,
                attempted, failures);
    }

    /** @return the step names, in order */
    public List<String> getNames() {
        List<String> names = new ArrayList<>();
        for (Step<T> step : steps) {
            names.add(step.getName());
        }
        return Collections.unmodifiableList(names);
    }

    public int size() {
        return steps.size();
    }

    public boolean isEmpty() {
        return steps.isEmpty();
    }
}
