import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Named registry of circuit breakers, each isolated from the others.
 *
 * <p>One breaker for a whole service is wrong in both directions: a broken
 * search endpoint opens the breaker that also guards payments, and a healthy
 * payments path keeps resetting the failure count that search needs. The unit of
 * protection is a dependency, so the registry is keyed by dependency name and
 * every name gets its own breaker and its own state.
 *
 * <p>Names are created on first use, so callers do not need a startup wiring
 * step. Two threads asking for the same name at the same time get the same
 * breaker, because creation goes through {@code computeIfAbsent}.
 *
 * <p>Listeners are registered on the registry, not on each breaker, and receive
 * every transition from every breaker it created, tagged with the breaker name.
 * A listener added after a breaker exists still receives that breaker's later
 * transitions, because the registry fans out through a stable hook that reads the
 * current listener list.
 *
 * <p>Thread Safety: Concurrent map for breakers, copy-on-write list for
 * listeners.
 * Time Complexity: O(1) average per {@link #get(String)}.
 * Space Complexity: O(B) for B named breakers.
 */
public final class CircuitBreakerRegistry {

    private final CircuitBreakerConfig config;
    private final Clock clock;
    private final ConcurrentHashMap<String, CircuitBreaker> breakers = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<CircuitBreakerListener> listeners = new CopyOnWriteArrayList<>();

    public CircuitBreakerRegistry(CircuitBreakerConfig config, Clock clock) {
        if (config == null) {
            throw new IllegalArgumentException("config must not be null");
        }
        if (clock == null) {
            throw new IllegalArgumentException("clock must not be null");
        }
        this.config = config;
        this.clock = clock;
    }

    /**
     * Returns the breaker for {@code name}, creating it on first use.
     *
     * @param name dependency name, not blank
     * @return the breaker for that name
     */
    public CircuitBreaker get(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("breaker name must not be null or blank");
        }
        final String key = name.trim();
        return breakers.computeIfAbsent(key, k -> new CircuitBreaker(config, clock, k, this::publish));
    }

    /** @return true when a breaker already exists for {@code name} */
    public boolean contains(String name) {
        return name != null && breakers.containsKey(name.trim());
    }

    /** @return the names registered so far */
    public Set<String> names() {
        return Collections.unmodifiableSet(breakers.keySet());
    }

    /** @return a name to state-name snapshot, in insertion order */
    public Map<String, String> states() {
        Map<String, String> snapshot = new LinkedHashMap<>();
        for (Map.Entry<String, CircuitBreaker> entry : breakers.entrySet()) {
            snapshot.put(entry.getKey(), entry.getValue().getStateName());
        }
        return Collections.unmodifiableMap(snapshot);
    }

    /** Registers a listener for every breaker in this registry. */
    public void addListener(CircuitBreakerListener listener) {
        if (listener == null) {
            throw new IllegalArgumentException("listener must not be null");
        }
        listeners.add(listener);
    }

    /** Removes a previously added listener; later transitions are not delivered to it. */
    public void removeListener(CircuitBreakerListener listener) {
        listeners.remove(listener);
    }

    /** @return the number of registered listeners */
    public int listenerCount() {
        return listeners.size();
    }

    /** Removes every breaker. Listeners stay registered. */
    public void clear() {
        breakers.clear();
    }

    /** @return a defensive copy of the listeners, for diagnostics */
    public List<CircuitBreakerListener> getListeners() {
        return new ArrayList<>(listeners);
    }

    private void publish(String breakerName, String fromState, String toState) {
        for (CircuitBreakerListener listener : listeners) {
            try {
                listener.onStateChange(breakerName, fromState, toState);
            } catch (RuntimeException listenerFailure) {
                // One broken observer must not stop the others, or the call path.
            }
        }
    }
}
