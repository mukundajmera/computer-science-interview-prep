/**
 * Observer Pattern - v3 event bus tests without external test dependencies.
 */
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EventBusV3Test {
    public static void main(String[] args) {
        routesTopicAndWildcard();
        unsubscribeStopsDelivery();
        deadLetterWhenNoSubscriber();
        wildcardPreventsDeadLetter();
        payloadIsCopiedAndReadOnly();
        System.out.println("EventBusV3Test: all passed");
    }

    private static void routesTopicAndWildcard() {
        EventBus bus = new EventBus();
        final List<String> orders = new ArrayList<>();
        final List<String> audit = new ArrayList<>();
        bus.subscribe("order.created", event -> orders.add((String) event.getPayload().get("id")));
        bus.subscribe("*", event -> audit.add(event.getTopic()));
        bus.publish("order.created", Map.of("id", "ord-1"));
        bus.publish("payment.failed", Map.of("id", "pay-1"));
        check(orders.equals(List.of("ord-1")), "topic handler");
        check(audit.equals(List.of("order.created", "payment.failed")), "wildcard handler");
    }

    private static void unsubscribeStopsDelivery() {
        EventBus bus = new EventBus();
        final List<Object> received = new ArrayList<>();
        EventHandler handler = event -> received.add(event.getPayload().get("sku"));
        bus.subscribe("inventory.low", handler);
        bus.publish("inventory.low", Map.of("sku", "BOOK"));
        bus.unsubscribe("inventory.low", handler);
        bus.publish("inventory.low", Map.of("sku", "LAPTOP"));
        check(received.equals(List.of("BOOK")), "only first event delivered");
        check(bus.getDeadLetters().size() == 1, "second event becomes a dead letter");
    }

    private static void deadLetterWhenNoSubscriber() {
        EventBus bus = new EventBus();
        Event event = bus.publish("nobody.listens", Map.of("n", 1));
        check(bus.getDeadLetters().size() == 1 && bus.getDeadLetters().get(0) == event, "dead letter kept");
    }

    private static void wildcardPreventsDeadLetter() {
        EventBus bus = new EventBus();
        bus.subscribe("*", event -> { });
        bus.publish("any.topic", new HashMap<String, Object>());
        check(bus.getDeadLetters().isEmpty(), "wildcard counts as a subscriber");
    }

    private static void payloadIsCopiedAndReadOnly() {
        EventBus bus = new EventBus();
        Map<String, Object> payload = new HashMap<>();
        payload.put("a", 1);
        Event event = bus.publish("t", payload);
        payload.put("a", 2);
        check(event.getPayload().get("a").equals(1), "payload copied at publish time");
        boolean thrown = false;
        try {
            event.getPayload().put("b", 3);
        } catch (UnsupportedOperationException expected) {
            thrown = true;
        }
        check(thrown, "payload view is read-only");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
