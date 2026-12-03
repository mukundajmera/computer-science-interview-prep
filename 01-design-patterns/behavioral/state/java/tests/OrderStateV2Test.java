/**
 * State Pattern - v2 order lifecycle tests without external test dependencies.
 */
import java.util.Arrays;

public class OrderStateV2Test {
    public static void main(String[] args) {
        lifecycleToDelivered();
        shippedOrderCannotBeCancelled();
        pendingAndPaidCanBeCancelled();
        illegalTransitionsKeepState();
        System.out.println("OrderStateV2Test: all passed");
    }

    private static void lifecycleToDelivered() {
        Order order = new Order("order-1001");
        order.pay("card");
        order.ship("TRK-1");
        order.deliver();
        check("DELIVERED".equals(order.getStatus()), "status");
        check("TRK-1".equals(order.getTrackingNumber()), "tracking number");
        check(order.getHistory().equals(Arrays.asList("CREATED", "PAID", "SHIPPED", "DELIVERED")), "history");
    }

    private static void shippedOrderCannotBeCancelled() {
        final Order order = new Order("order-1002");
        order.pay("wallet");
        order.ship("TRK-2");
        String message = errorOf(new Runnable() {
            public void run() { order.cancel("changed mind"); }
        });
        check(message.contains("Cannot cancel"), "cancel message: " + message);
        check("SHIPPED".equals(order.getStatus()), "state unchanged");
    }

    private static void pendingAndPaidCanBeCancelled() {
        Order pending = new Order("a");
        pending.cancel("changed mind");
        check("CANCELLED".equals(pending.getStatus()), "pending cancelled");
        check("changed mind".equals(pending.getCancelReason()), "reason stored");
        Order paid = new Order("b");
        paid.pay("card");
        paid.cancel("refund");
        check(paid.getHistory().equals(Arrays.asList("CREATED", "PAID", "CANCELLED")), "paid history");
    }

    private static void illegalTransitionsKeepState() {
        final Order order = new Order("c");
        check(errorOf(new Runnable() { public void run() { order.ship("X"); } }).contains("Cannot ship"), "ship");
        check(errorOf(new Runnable() { public void run() { order.deliver(); } }).contains("Cannot deliver"), "deliver");
        order.pay("card");
        check(errorOf(new Runnable() { public void run() { order.pay("card"); } }).contains("Cannot pay"), "pay twice");
        check(order.getHistory().equals(Arrays.asList("CREATED", "PAID")), "history unchanged");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static String errorOf(Runnable action) {
        try {
            action.run();
        } catch (IllegalStateException e) {
            return e.getMessage();
        }
        throw new AssertionError("expected IllegalStateException");
    }
}
