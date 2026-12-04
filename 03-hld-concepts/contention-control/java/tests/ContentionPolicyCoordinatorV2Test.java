import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tests for the v2-realistic ContentionPolicyCoordinator.
 *
 * Plain main() style to match this unit's existing ContentionPolicyTest,
 * but with explicit AssertionError checks: the existing file uses the bare
 * `assert` keyword, which is inert unless the JVM runs with -ea.
 */
public final class ContentionPolicyCoordinatorV2Test {

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) {
        unsetPolicyDefaultsToDirectExecution();
        serialQueueReturnsResultAndDrains();
        nonQueuePoliciesExecuteDirectly();
        serialQueueActionErrorPropagates();
        System.out.println("ContentionPolicyCoordinatorV2Test passed");
    }

    private static void unsetPolicyDefaultsToDirectExecution() {
        ContentionPolicyCoordinator coord = new ContentionPolicyCoordinator();
        AtomicInteger calls = new AtomicInteger();

        String result = coord.execute("never-configured", () -> {
            calls.incrementAndGet();
            return "ran";
        });

        check("ran".equals(result), "default policy should run the action");
        check(calls.get() == 1, "action should run exactly once");
        // The default (OPTIMISTIC) path must not create a serial queue for the
        // resource. queueByResource is private, so check via reflection.
        try {
            java.lang.reflect.Field f =
                    ContentionPolicyCoordinator.class.getDeclaredField("queueByResource");
            f.setAccessible(true);
            java.util.Map<?, ?> queues = (java.util.Map<?, ?>) f.get(coord);
            check(!queues.containsKey("never-configured"),
                    "default policy should not create a serial queue");
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("reflection on queueByResource failed", e);
        }
    }

    private static void serialQueueReturnsResultAndDrains() {
        ContentionPolicyCoordinator coord = new ContentionPolicyCoordinator();
        coord.setPolicy("res", ContentionPolicyCoordinator.ContentionPolicy.SERIAL_QUEUE);

        String first = coord.execute("res", () -> "one");
        String second = coord.execute("res", () -> "two");

        check("one".equals(first), "serial queue should return the first result");
        check("two".equals(second), "serial queue should accept another action after draining");
    }

    private static void nonQueuePoliciesExecuteDirectly() {
        // Current behaviour: PESSIMISTIC and DISTRIBUTED_LOCK fall through to
        // the same direct execution as OPTIMISTIC. Pinned as-is.
        ContentionPolicyCoordinator coord = new ContentionPolicyCoordinator();
        for (ContentionPolicyCoordinator.ContentionPolicy policy
                : new ContentionPolicyCoordinator.ContentionPolicy[]{
                    ContentionPolicyCoordinator.ContentionPolicy.OPTIMISTIC,
                    ContentionPolicyCoordinator.ContentionPolicy.PESSIMISTIC,
                    ContentionPolicyCoordinator.ContentionPolicy.DISTRIBUTED_LOCK}) {
            coord.setPolicy(policy.name(), policy);
            AtomicInteger calls = new AtomicInteger();
            String result = coord.execute(policy.name(), () -> {
                calls.incrementAndGet();
                return policy.name();
            });
            check(policy.name().equals(result), policy + " should run the action directly");
            check(calls.get() == 1, policy + " should run the action exactly once");
        }
    }

    private static void serialQueueActionErrorPropagates() {
        ContentionPolicyCoordinator coord = new ContentionPolicyCoordinator();
        coord.setPolicy("res", ContentionPolicyCoordinator.ContentionPolicy.SERIAL_QUEUE);

        boolean thrown = false;
        try {
            coord.execute("res", () -> {
                throw new IllegalStateException("action failed");
            });
        } catch (IllegalStateException expected) {
            thrown = true;
        }
        check(thrown, "action failure should propagate");

        String after = coord.execute("res", () -> "recovered");
        check("recovered".equals(after), "resource should still work after a failed action");
    }
}
