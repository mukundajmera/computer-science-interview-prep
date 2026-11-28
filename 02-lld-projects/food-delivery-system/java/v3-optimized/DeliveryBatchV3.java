package v3_optimized;

import v1_basic.models.Courier;
import v2_extended.OrderV2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * v3 item 1 (FOLLOW-UPS): batched deliveries.
 *
 * One courier's run: several orders from the same restaurant whose
 * customers sit within a radius of the batch's first customer. The
 * batch moves as a whole: assignCourier() attaches the courier to every
 * order, and pickUpAll() refuses to leave until every order has been
 * picked up (ASSIGNED here, since v2's lifecycle folds preparation
 * into the ASSIGNED state).
 */
public class DeliveryBatchV3 {
    private final String id;
    private final double restaurantLatitude;
    private final double restaurantLongitude;
    private final double customerRadius;
    private final int maxOrders;
    private final List<OrderV2> orders = new ArrayList<>();
    private Courier courier;
    private boolean sealed;

    public DeliveryBatchV3(String id, double restaurantLatitude, double restaurantLongitude,
                           double customerRadius, int maxOrders) {
        if (customerRadius < 0) {
            throw new IllegalArgumentException("customerRadius must be >= 0");
        }
        if (maxOrders < 1) {
            throw new IllegalArgumentException("maxOrders must be >= 1");
        }
        this.id = id;
        this.restaurantLatitude = restaurantLatitude;
        this.restaurantLongitude = restaurantLongitude;
        this.customerRadius = customerRadius;
        this.maxOrders = maxOrders;
    }

    public String getId() {
        return id;
    }

    public List<OrderV2> getOrders() {
        return Collections.unmodifiableList(orders);
    }

    public Courier getCourier() {
        return courier;
    }

    public boolean hasRoom() {
        return orders.size() < maxOrders;
    }

    private boolean sameRestaurant(OrderV2 order) {
        return Double.compare(order.getRestaurantLatitude(), restaurantLatitude) == 0
                && Double.compare(order.getRestaurantLongitude(), restaurantLongitude) == 0;
    }

    private boolean nearBatchCustomers(OrderV2 order) {
        if (orders.isEmpty()) {
            return true;
        }
        OrderV2 first = orders.get(0);
        double distance = Math.sqrt(
                Math.pow(order.getCustomer().getLatitude() - first.getCustomer().getLatitude(), 2)
                + Math.pow(order.getCustomer().getLongitude() - first.getCustomer().getLongitude(), 2));
        return distance <= customerRadius;
    }

    /**
     * Adds an order only if it fits the batch's route and capacity. An
     * order joining after the courier was assigned is attached to the
     * same courier and advanced to ASSIGNED with the rest.
     */
    public boolean add(OrderV2 order) {
        if (sealed || !hasRoom() || !sameRestaurant(order) || !nearBatchCustomers(order)) {
            return false;
        }
        if (!"PLACED".equals(order.getState())) {
            return false;
        }
        orders.add(order);
        if (courier != null) {
            order.setCourier(courier);
            order.advance(); // PLACED -> ASSIGNED
        }
        return true;
    }

    /** Attaches the courier to every order and advances all to ASSIGNED. */
    public void assignCourier(Courier courier) {
        if (orders.isEmpty()) {
            throw new IllegalStateException("Cannot assign a courier to an empty batch");
        }
        if (this.courier != null) {
            throw new IllegalStateException("Batch " + id + " already has a courier");
        }
        this.courier = courier;
        courier.setAvailable(false);
        for (OrderV2 order : orders) {
            order.setCourier(courier);
            order.advance(); // PLACED -> ASSIGNED
        }
    }

    /**
     * Verifies every order is picked up, then moves the batch out.
     * Throws without advancing anything when one order is not ready, so
     * the batch never leaves half-loaded.
     */
    public void pickUpAll() {
        for (OrderV2 order : orders) {
            if (!"ASSIGNED".equals(order.getState())) {
                throw new IllegalStateException(
                        "Order " + order.getId() + " is " + order.getState()
                                + "; the batch cannot leave yet.");
            }
        }
        for (OrderV2 order : orders) {
            order.advance(); // ASSIGNED -> OUT_FOR_DELIVERY
        }
        sealed = true; // no late joins once the batch has left
    }

    /** Marks one order delivered; the rest of the batch continues. */
    public void deliver(OrderV2 order) {
        if (!orders.contains(order)) {
            throw new IllegalArgumentException("Order " + order.getId() + " is not in this batch.");
        }
        if (!"OUT_FOR_DELIVERY".equals(order.getState())) {
            throw new IllegalStateException("Order " + order.getId() + " is not out for delivery.");
        }
        order.advance(); // OUT_FOR_DELIVERY -> DELIVERED
    }

    public boolean isComplete() {
        if (orders.isEmpty()) {
            return false;
        }
        for (OrderV2 order : orders) {
            if (!"DELIVERED".equals(order.getState())) {
                return false;
            }
        }
        return true;
    }
}
