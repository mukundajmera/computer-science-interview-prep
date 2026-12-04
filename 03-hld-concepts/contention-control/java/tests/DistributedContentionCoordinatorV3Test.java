import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tests for the v3-production DistributedContentionCoordinator.
 *
 * Plain main() style to match this unit's existing ContentionPolicyTest,
 * but with explicit AssertionError checks: the existing file uses the bare
 * `assert` keyword, which is inert unless the JVM runs with -ea.
 */
public final class DistributedContentionCoordinatorV3Test {

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) {
        executeOnceRunsActionAndStoresResult();
        secondCallReturnsStoredResultWithoutRerunning();
        putIfAbsentReportsDuplicates();
        nullResultThrowsNullPointerException();
        System.out.println("DistributedContentionCoordinatorV3Test passed");
    }

    private static void executeOnceRunsActionAndStoresResult() {
        DistributedContentionCoordinator coord = new DistributedContentionCoordinator();
        DistributedContentionCoordinator.InMemoryIdempotencyStore<String> store =
                new DistributedContentionCoordinator.InMemoryIdempotencyStore<>();

        String result = coord.executeOnce("op-1", () -> "done", store);

        check("done".equals(result), "executeOnce should return the action result");
        check("done".equals(store.get("op-1")), "executeOnce should store the result");
    }

    private static void secondCallReturnsStoredResultWithoutRerunning() {
        DistributedContentionCoordinator coord = new DistributedContentionCoordinator();
        DistributedContentionCoordinator.InMemoryIdempotencyStore<String> store =
                new DistributedContentionCoordinator.InMemoryIdempotencyStore<>();
        AtomicInteger calls = new AtomicInteger();

        java.util.function.Supplier<String> action = () -> {
            calls.incrementAndGet();
            return "first";
        };
        String first = coord.executeOnce("op-2", action, store);
        String second = coord.executeOnce("op-2", action, store);

        check("first".equals(first), "first call should return the action result");
        check("first".equals(second), "second call should return the stored result");
        check(calls.get() == 1, "action should run only once for a stored key");
    }

    private static void putIfAbsentReportsDuplicates() {
        DistributedContentionCoordinator.InMemoryIdempotencyStore<String> store =
                new DistributedContentionCoordinator.InMemoryIdempotencyStore<>();
        check(store.putIfAbsent("k", "v1"), "first putIfAbsent should succeed");
        check(!store.putIfAbsent("k", "v2"), "duplicate putIfAbsent should report false");
        check("v1".equals(store.get("k")), "duplicate putIfAbsent should not overwrite");
        check(store.get("missing") == null, "missing key should read as null");
    }

    private static void nullResultThrowsNullPointerException() {
        // Current behaviour: the in-memory store is a ConcurrentHashMap, so an
        // action returning null makes putIfAbsent throw NPE. (The Python v3
        // store accepts None and silently re-runs the action next call.)
        // Pinned as-is; see findings log.
        DistributedContentionCoordinator coord = new DistributedContentionCoordinator();
        DistributedContentionCoordinator.InMemoryIdempotencyStore<String> store =
                new DistributedContentionCoordinator.InMemoryIdempotencyStore<>();

        boolean thrown = false;
        try {
            coord.executeOnce("op-3", () -> null, store);
        } catch (NullPointerException expected) {
            thrown = true;
        }
        check(thrown, "a null action result should throw NullPointerException");
    }
}
