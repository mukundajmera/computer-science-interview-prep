import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Runs the v3 pieces together: a bulkhead in front of a breaker, a registry of
 * named breakers that stay isolated from each other, and a listener that is told
 * about every state change.
 */
public class CircuitBreakerEngineV3Demo {

    public static void main(String[] args) throws Exception {
        AtomicLong now = new AtomicLong(0L);
        Clock clock = now::get;
        CircuitBreakerConfig config = new CircuitBreakerConfig(2, 1_000L);
        CircuitBreakerRegistry registry = new CircuitBreakerRegistry(config, clock);

        List<String> events = new ArrayList<>();
        registry.addListener((name, from, to) -> events.add(name + ": " + from + " -> " + to));

        CircuitBreaker payments = registry.get("payments");
        CircuitBreaker search = registry.get("search");
        System.out.println("1. same name, same breaker: " + (registry.get("payments") == payments));
        System.out.println("   registered names: " + registry.names());

        Bulkhead bulkhead = new Bulkhead(1);
        ExecutionWrapper wrapper = new ExecutionWrapper(search, BackoffPolicy.of(10L, 40L),
                Sleeper.none(), 3, bulkhead);

        for (int i = 0; i < 2; i++) {
            try {
                payments.execute(() -> {
                    throw new IllegalStateException("payments downstream is down");
                });
            } catch (Exception expected) {
                // expected: the breaker counts the failure
            }
        }
        System.out.println("2. payments after two failures: " + payments.getStateName()
                + ", search untouched: " + search.getStateName());

        now.addAndGet(1_000L);
        System.out.println("3. after the reset timeout, payments is: " + payments.getStateName());
        System.out.println("   listener events: " + events);

        System.out.println("4. bulkhead holds one slot; taking it manually");
        boolean held = bulkhead.tryAcquire();
        try {
            wrapper.execute(() -> "should not run");
        } catch (BulkheadFullException rejected) {
            System.out.println("   rejected fast: " + rejected.getMessage());
        } finally {
            if (held) {
                bulkhead.release();
            }
        }
        System.out.println("5. rejection counted separately: rejected=" + bulkhead.rejectedCount()
                + " search state=" + search.getStateName()
                + " search failures=" + search.getConsecutiveFailureCount());

        System.out.println("6. slot is free again: " + wrapper.execute(() -> "ok"));
        System.out.println("   registry snapshot: " + registry.states());
    }
}
