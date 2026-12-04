import java.util.Arrays;
import java.util.List;

/**
 * Tests for the v2 ConnectionRegistry: topic subscriptions for active
 * connections (subscribe, unsubscribe, lookup, isolation). Plain main() test
 * in the default package, matching the existing RealtimeDeliveryStrategyTest
 * style, with explicit AssertionError checks (bare asserts are inert without
 * -ea).
 */
public final class ConnectionRegistryV2Test {

    public static void main(String[] args) {
        subscribersAreReturnedInInsertionOrderPerTopic();
        subscribingTwiceKeepsOneEntry();
        unsubscribeRemovesOnlyThatConnectionAndTopic();
        unknownTopicAndUnknownConnectionAreHarmless();
        returnedListIsAnImmutableSnapshot();
        System.out.println("ConnectionRegistryV2Test passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void checkList(List<String> expected, List<String> actual, String message) {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + ": expected " + expected + " got " + actual);
        }
    }

    private static void subscribersAreReturnedInInsertionOrderPerTopic() {
        ConnectionRegistry registry = new ConnectionRegistry();
        registry.subscribe("news", "conn-b");
        registry.subscribe("news", "conn-a");
        registry.subscribe("sports", "conn-c");
        // Pinned as current behavior: the java registry keeps insertion order
        // (the python registry returns a sorted list).
        checkList(Arrays.asList("conn-b", "conn-a"), registry.connectionsForTopic("news"), "news");
        checkList(Arrays.asList("conn-c"), registry.connectionsForTopic("sports"), "sports");
    }

    private static void subscribingTwiceKeepsOneEntry() {
        ConnectionRegistry registry = new ConnectionRegistry();
        registry.subscribe("news", "conn-a");
        registry.subscribe("news", "conn-a");
        checkList(Arrays.asList("conn-a"), registry.connectionsForTopic("news"), "news");
    }

    private static void unsubscribeRemovesOnlyThatConnectionAndTopic() {
        ConnectionRegistry registry = new ConnectionRegistry();
        registry.subscribe("news", "conn-a");
        registry.subscribe("news", "conn-b");
        registry.subscribe("sports", "conn-a");
        registry.unsubscribe("news", "conn-a");
        checkList(Arrays.asList("conn-b"), registry.connectionsForTopic("news"), "news");
        checkList(Arrays.asList("conn-a"), registry.connectionsForTopic("sports"), "sports");
    }

    private static void unknownTopicAndUnknownConnectionAreHarmless() {
        ConnectionRegistry registry = new ConnectionRegistry();
        check(registry.connectionsForTopic("nothing").isEmpty(), "unknown topic is empty");
        registry.unsubscribe("nothing", "conn-a"); // no error
        registry.subscribe("news", "conn-a");
        registry.unsubscribe("news", "ghost"); // no error, no change
        checkList(Arrays.asList("conn-a"), registry.connectionsForTopic("news"), "news");
    }

    private static void returnedListIsAnImmutableSnapshot() {
        ConnectionRegistry registry = new ConnectionRegistry();
        registry.subscribe("news", "conn-a");
        List<String> snapshot = registry.connectionsForTopic("news");
        registry.subscribe("news", "conn-b");
        checkList(Arrays.asList("conn-a"), snapshot, "snapshot unchanged by later subscribe");
        boolean threw = false;
        try {
            snapshot.add("intruder");
        } catch (UnsupportedOperationException expected) {
            threw = true;
        }
        check(threw, "the returned list is immutable (python returns a mutable copy)");
        checkList(Arrays.asList("conn-a", "conn-b"), registry.connectionsForTopic("news"), "registry");
    }
}
