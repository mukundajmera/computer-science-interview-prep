package tests;

import v1_basic.models.Courier;
import v1_basic.models.Customer;
import v2_extended.CancelResult;
import v2_extended.OrderV2;
import v3_optimized.BoundedOrderQueueV3;
import v3_optimized.DeliveryBatchV3;
import v3_optimized.DispatchServiceV3;
import v3_optimized.GridCourierIndex;

/**
 * Main-style test runner (this project does not use JUnit; v1 and v2
 * tests are mains too). Run: java -cp /tmp/at-059-out tests.FoodDeliveryV3Test
 */
public class FoodDeliveryV3Test {
    public static void main(String[] args) {
        // v2 parity
        testOrderLifecycleUnchanged();
        testCancellationRefundMathUnchanged();
        // geo index
        testNearestReturnsClosestAvailable();
        testUnavailableCouriersSkipped();
        testLookupBoundedByRings();
        testUnregisterRemovesCourier();
        // bounded queue
        testOfferRejectsPastCapacity();
        testFifoOrder();
        // batching
        testRejectsDifferentRestaurant();
        testRejectsFarCustomer();
        testCapacityBound();
        testPickUpAllRequiresEveryOrderAssigned();
        testLateJoinSharesCourier();
        testSealedBatchRejectsLateJoins();
        testBatchAdvancesAsAWholeAndCompletes();
        // dispatch
        testSubmitBoundedByQueue();
        testDispatchAssignsNearestCourier();
        testDispatchReusesOpenBatch();
        testDispatchReturnsNullWhenNoCourier();
        testCloseBatchFreesCourier();
        System.out.println("All FoodDeliveryV3 tests passed!");
    }

    private static OrderV2 order(String id, double restaurantLat, double restaurantLon,
                                 double customerLat, double customerLon, double total) {
        Customer customer = new Customer("U-" + id, "Test", customerLat, customerLon);
        return new OrderV2(id, customer, restaurantLat, restaurantLon, total);
    }

    // --- v2 parity ----------------------------------------------------

    private static void testOrderLifecycleUnchanged() {
        OrderV2 order = order("O1", 0, 0, 0, 0, 30.0);
        assertCondition("PLACED".equals(order.getState()), "starts PLACED");
        order.advance();
        assertCondition("ASSIGNED".equals(order.getState()), "ASSIGNED after one advance");
        order.advance();
        order.advance();
        assertCondition("DELIVERED".equals(order.getState()), "DELIVERED at the end");
    }

    private static void testCancellationRefundMathUnchanged() {
        OrderV2 order = order("O1", 0, 0, 0, 0, 30.0);
        CancelResult result = order.cancel();
        assertCondition(result.isCancelled(), "cancel before preparation works");
        assertCondition(Math.abs(result.getRefund() - 30.0) < 1e-9, "full refund of 30.0");
    }

    // --- v3 item 2: geo index ------------------------------------------

    private static void testNearestReturnsClosestAvailable() {
        GridCourierIndex index = new GridCourierIndex(1.0, 1);
        index.register(new Courier("d-far", "Far", 1.5, 1.5));
        index.register(new Courier("d-near", "Near", 0.4, 0.4));
        Courier nearest = index.nearest(0.1, 0.1);
        assertCondition(nearest != null && "d-near".equals(nearest.getId()),
                "nearest available courier wins");
    }

    private static void testUnavailableCouriersSkipped() {
        GridCourierIndex index = new GridCourierIndex(1.0, 1);
        Courier busy = new Courier("d-near", "Near", 0.4, 0.4);
        busy.setAvailable(false);
        index.register(busy);
        index.register(new Courier("d-far", "Far", 1.5, 1.5));
        Courier nearest = index.nearest(0.1, 0.1);
        assertCondition(nearest != null && "d-far".equals(nearest.getId()),
                "unavailable couriers skipped");
    }

    private static void testLookupBoundedByRings() {
        // A courier 10 cells away is outside the search rings: the
        // candidate set is bounded by rings, not by fleet size.
        GridCourierIndex index = new GridCourierIndex(1.0, 1);
        index.register(new Courier("d-outside", "Outside", 10.2, 10.2));
        assertCondition(index.nearest(0.1, 0.1) == null, "outside rings not found");
        assertCondition(index.candidates(0.1, 0.1).isEmpty(), "no candidates outside rings");
    }

    private static void testUnregisterRemovesCourier() {
        GridCourierIndex index = new GridCourierIndex(1.0, 1);
        index.register(new Courier("d1", "One", 0.4, 0.4));
        index.unregister("d1");
        assertCondition(index.nearest(0.1, 0.1) == null, "unregistered courier not found");
    }

    // --- v3 item 3: bounded queue --------------------------------------

    private static void testOfferRejectsPastCapacity() {
        BoundedOrderQueueV3 queue = new BoundedOrderQueueV3(2);
        assertCondition(queue.offer(order("O1", 0, 0, 0, 0, 10.0)), "first fits");
        assertCondition(queue.offer(order("O2", 0, 0, 0, 0, 10.0)), "second fits");
        assertCondition(!queue.offer(order("O3", 0, 0, 0, 0, 10.0)), "third rejected");
        assertCondition(queue.getRejectedCount() == 1, "rejection counted");
        assertCondition(queue.size() == 2, "queue holds at capacity");
    }

    private static void testFifoOrder() {
        BoundedOrderQueueV3 queue = new BoundedOrderQueueV3(3);
        queue.offer(order("O1", 0, 0, 0, 0, 10.0));
        queue.offer(order("O2", 0, 0, 0, 0, 10.0));
        assertCondition("O1".equals(queue.poll().getId()), "oldest first");
        assertCondition("O2".equals(queue.poll().getId()), "then next");
        assertCondition(queue.poll() == null, "empty poll is null");
    }

    // --- v3 item 1: batching -------------------------------------------

    private static DeliveryBatchV3 batch() {
        return new DeliveryBatchV3("B1", 5.0, 5.0, 1.0, 3);
    }

    private static void testRejectsDifferentRestaurant() {
        DeliveryBatchV3 batch = batch();
        assertCondition(batch.add(order("O1", 5.0, 5.0, 0.2, 0.2, 10.0)), "same restaurant joins");
        assertCondition(!batch.add(order("O2", 9.0, 9.0, 0.2, 0.2, 10.0)),
                "different restaurant rejected");
    }

    private static void testRejectsFarCustomer() {
        DeliveryBatchV3 batch = batch();
        assertCondition(batch.add(order("O1", 5.0, 5.0, 0.2, 0.2, 10.0)), "first customer anchors");
        // distance from (0.2, 0.2) to (5.5, 5.5) is about 7.5 > radius 1.0
        assertCondition(!batch.add(order("O2", 5.0, 5.0, 5.5, 5.5, 10.0)),
                "far customer rejected");
    }

    private static void testCapacityBound() {
        DeliveryBatchV3 batch = new DeliveryBatchV3("B1", 5.0, 5.0, 1.0, 1);
        assertCondition(batch.add(order("O1", 5.0, 5.0, 0.2, 0.2, 10.0)), "first fits");
        assertCondition(!batch.add(order("O2", 5.0, 5.0, 0.3, 0.3, 10.0)), "capacity enforced");
    }

    private static void testPickUpAllRequiresEveryOrderAssigned() {
        DeliveryBatchV3 batch = batch();
        OrderV2 picked = order("O1", 5.0, 5.0, 0.2, 0.2, 10.0);
        OrderV2 waiting = order("O2", 5.0, 5.0, 0.3, 0.3, 10.0);
        batch.add(picked);
        batch.add(waiting);
        batch.assignCourier(new Courier("d1", "One", 5.1, 5.1));
        picked.advance(); // ASSIGNED -> OUT_FOR_DELIVERY early, simulating a half-left batch
        boolean threw = false;
        try {
            batch.pickUpAll();
        } catch (IllegalStateException expected) {
            threw = true;
        }
        assertCondition(threw, "pickUpAll refuses a half-ready batch");
        // waiting is still ASSIGNED: nothing moved it past pickup.
        assertCondition("ASSIGNED".equals(waiting.getState()), "no partial advance");
    }

    private static void testLateJoinSharesCourier() {
        DeliveryBatchV3 batch = batch();
        batch.add(order("O1", 5.0, 5.0, 0.2, 0.2, 10.0));
        Courier courier = new Courier("d1", "One", 5.1, 5.1);
        batch.assignCourier(courier);
        OrderV2 late = order("O2", 5.0, 5.0, 0.3, 0.3, 10.0);
        assertCondition(batch.add(late), "late order joins the open batch");
        assertCondition(late.getCourier() == courier, "late order shares the courier");
        assertCondition("ASSIGNED".equals(late.getState()), "late order advanced to ASSIGNED");
    }

    private static void testSealedBatchRejectsLateJoins() {
        DeliveryBatchV3 batch = batch();
        batch.add(order("O1", 5.0, 5.0, 0.2, 0.2, 10.0));
        batch.assignCourier(new Courier("d1", "One", 5.1, 5.1));
        batch.pickUpAll();
        assertCondition(!batch.add(order("O2", 5.0, 5.0, 0.3, 0.3, 10.0)),
                "sealed batch rejects late joins");
    }

    private static void testBatchAdvancesAsAWholeAndCompletes() {
        DeliveryBatchV3 batch = batch();
        OrderV2 first = order("O1", 5.0, 5.0, 0.2, 0.2, 10.0);
        OrderV2 second = order("O2", 5.0, 5.0, 0.3, 0.3, 10.0);
        batch.add(first);
        batch.add(second);
        batch.assignCourier(new Courier("d1", "One", 5.1, 5.1));
        batch.pickUpAll();
        assertCondition("OUT_FOR_DELIVERY".equals(first.getState()), "first out");
        assertCondition("OUT_FOR_DELIVERY".equals(second.getState()), "second out");
        assertCondition(!batch.isComplete(), "not complete while driving");
        batch.deliver(first);
        assertCondition(!batch.isComplete(), "not complete with one left");
        batch.deliver(second);
        assertCondition(batch.isComplete(), "complete when all delivered");
    }

    // --- dispatch -------------------------------------------------------

    private static DispatchServiceV3 service(GridCourierIndex index) {
        return new DispatchServiceV3(index, 2, 1.0, 3);
    }

    private static void testSubmitBoundedByQueue() {
        DispatchServiceV3 service = service(new GridCourierIndex(1.0, 1));
        assertCondition(service.submit(order("O1", 5.0, 5.0, 0.2, 0.2, 10.0)), "first fits");
        assertCondition(service.submit(order("O2", 5.0, 5.0, 0.3, 0.3, 10.0)), "second fits");
        assertCondition(!service.submit(order("O3", 5.0, 5.0, 0.4, 0.4, 10.0)), "third rejected");
        assertCondition(service.getQueue().getRejectedCount() == 1, "rejection counted");
    }

    private static void testDispatchAssignsNearestCourier() {
        GridCourierIndex index = new GridCourierIndex(1.0, 1);
        Courier near = new Courier("d-near", "Near", 5.4, 5.4);
        Courier far = new Courier("d-far", "Far", 5.8, 5.8);
        index.register(near);
        index.register(far);
        DispatchServiceV3 service = service(index);
        service.submit(order("O1", 5.0, 5.0, 0.2, 0.2, 10.0));
        DeliveryBatchV3 batch = service.dispatchNext();
        assertCondition(batch != null, "batch created");
        assertCondition(batch.getCourier() == near, "nearest courier assigned");
        assertCondition(!near.isAvailable(), "courier marked busy");
        assertCondition("ASSIGNED".equals(batch.getOrders().get(0).getState()),
                "order advanced to ASSIGNED");
    }

    private static void testDispatchReusesOpenBatch() {
        GridCourierIndex index = new GridCourierIndex(1.0, 1);
        index.register(new Courier("d1", "One", 5.4, 5.4));
        DispatchServiceV3 service = service(index);
        service.submit(order("O1", 5.0, 5.0, 0.2, 0.2, 10.0));
        service.submit(order("O2", 5.0, 5.0, 0.3, 0.3, 10.0));
        DeliveryBatchV3 first = service.dispatchNext();
        DeliveryBatchV3 second = service.dispatchNext();
        assertCondition(first == second, "same route reuses the open batch");
        assertCondition(second.getOrders().size() == 2, "both orders in the batch");
    }

    private static void testDispatchReturnsNullWhenNoCourier() {
        GridCourierIndex index = new GridCourierIndex(1.0, 1);
        DispatchServiceV3 service = service(index);
        service.submit(order("O1", 5.0, 5.0, 0.2, 0.2, 10.0));
        assertCondition(service.dispatchNext() == null, "no courier: nothing dispatched");
        assertCondition(service.getQueue().size() == 1, "order went back to the queue");
        index.register(new Courier("d1", "One", 5.4, 5.4));
        assertCondition(service.dispatchNext() != null, "dispatches once a courier registers");
    }

    private static void testCloseBatchFreesCourier() {
        GridCourierIndex index = new GridCourierIndex(1.0, 1);
        Courier courier = new Courier("d1", "One", 5.4, 5.4);
        index.register(courier);
        DispatchServiceV3 service = service(index);
        service.submit(order("O1", 5.0, 5.0, 0.2, 0.2, 10.0));
        DeliveryBatchV3 batch = service.dispatchNext();
        batch.pickUpAll();
        batch.deliver(batch.getOrders().get(0));
        service.closeBatch(batch);
        assertCondition(courier.isAvailable(), "courier freed after completion");
    }

    private static void assertCondition(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Test failed: " + message);
        }
    }
}
