import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ScaledEcommerceServiceV2Test {

    // Test doubles (hand-rolled: no mocking framework in the tree)
    static class PricedProduct extends Product {
        private final BigDecimal price;
        PricedProduct(BigDecimal price) { this.price = price; }
        @Override public BigDecimal getPrice() { return price; }
    }

    static class NullSearchIndex implements SearchIndex {
        public SearchResult search(SearchRequest request) { return null; }
    }

    static class FakeCache implements Cache<String, Product> {
        final Map<String, Product> map = new HashMap<>();
        Duration lastTtl;
        public Product get(String key) { return map.get(key); }
        public void put(String key, Product value, Duration ttl) { map.put(key, value); lastTtl = ttl; }
        public void invalidate(String key) { map.remove(key); }
    }

    static class FixedSearchIndex implements SearchIndex {
        final SearchResult result;
        FixedSearchIndex(SearchResult result) { this.result = result; }
        public SearchResult search(SearchRequest request) { return result; }
    }

    static class CountingProductRepository implements ProductRepository {
        final Map<String, Product> data = new HashMap<>();
        int calls = 0;
        public Product findById(String productId) { calls++; return data.get(productId); }
    }

    static class FakeRedisClient implements RedisClient {
        final Map<String, Map<String, String>> hashes = new HashMap<>();
        final Map<String, Integer> expirations = new HashMap<>();
        public Map<String, String> hgetall(String key) {
            return hashes.getOrDefault(key, new HashMap<>());
        }
        public String hget(String key, String field) {
            return hgetall(key).get(field);
        }
        public void hset(String key, String field, String value) {
            hashes.computeIfAbsent(key, k -> new HashMap<>()).put(field, value);
        }
        public void hdel(String key, String field) { hgetall(key).remove(field); }
        public void del(String key) { hashes.remove(key); }
        public void expire(String key, int seconds) { expirations.put(key, seconds); }
    }

    static class SingleProductService implements ProductService {
        final Map<String, Product> data = new HashMap<>();
        public Product getProduct(String productId) { return data.get(productId); }
    }

    static class RecordingInventoryService implements InventoryService {
        final List<String> log;
        RecordingInventoryService(List<String> log) { this.log = log; }
        public void reserve(String reservationId, List<OrderItem> items) { log.add("reserve:" + reservationId); }
        public void commit(String reservationId) { log.add("commit:" + reservationId); }
        public void release(String reservationId) { log.add("release:" + reservationId); }
    }

    static class RecordingPaymentService implements PaymentService {
        final List<String> log;
        boolean succeed = true;
        RecordingPaymentService(List<String> log) { this.log = log; }
        public PaymentResult processPayment(String orderId, BigDecimal amount, String paymentMethodId) {
            log.add("pay:" + orderId + ":" + amount);
            return succeed
                ? new PaymentResult("pay-1", true, null)
                : new PaymentResult("pay-1", false, "declined");
        }
        public void refund(String orderId) { log.add("refund:" + orderId); }
    }

    private static Order order(String id, BigDecimal total) {
        Order order = new Order();
        order.setOrderId(id);
        order.setItems(Arrays.asList(new OrderItem("p1", 1, total)));
        order.setTotal(total);
        return order;
    }

    // 1. Cache-aside read: a miss loads from the repository, populates the cache,
    //    and a second read is served from the cache without touching the repository.
    @Test
    public void cacheAsideReadPopulatesCacheAndServesSecondReadFromCache() {
        FakeCache cache = new FakeCache();
        CountingProductRepository repo = new CountingProductRepository();
        repo.data.put("p1", new PricedProduct(new BigDecimal("10")));
        CachedProductService service = new CachedProductService(repo, cache, new NullSearchIndex());

        Product first = service.getProduct("p1");
        Product second = service.getProduct("p1");

        assertTrue(first != null);
        assertSame(first, second);
        assertEquals(1, repo.calls);
    }

    // 2. Edge: a repository null (unknown product) is never written to the cache
    //    (no negative caching), so every lookup goes back to the repository. The
    //    containsKey assertion pins the write side: a HashMap-backed fake cannot
    //    distinguish "absent" from "cached null" on reads alone.
    @Test
    public void missingProductIsNotCachedAndLookupRepeatsRepositoryCall() {
        FakeCache cache = new FakeCache();
        CountingProductRepository repo = new CountingProductRepository();
        CachedProductService service = new CachedProductService(repo, cache, new NullSearchIndex());

        assertNull(service.getProduct("ghost"));
        assertNull(service.getProduct("ghost"));
        assertEquals(2, repo.calls);
        assertFalse(cache.map.containsKey("ghost"));
    }

    // 3. Redis cart: adding the same product twice accumulates its quantity and the
    //    cart totals are recalculated from item prices.
    @Test
    public void addItemAccumulatesQuantityAndRecalculatesSubtotal() {
        FakeRedisClient redis = new FakeRedisClient();
        SingleProductService products = new SingleProductService();
        products.data.put("p1", new PricedProduct(new BigDecimal("10")));
        RedisCartService carts = new RedisCartService(redis, products);

        carts.addItem("u1", "p1", 2);
        carts.addItem("u1", "p1", 3);

        Cart cart = carts.getCart("u1");
        assertEquals(1, cart.getItems().size());
        assertEquals(5, cart.getItems().get(0).getQuantity());
        assertEquals(0, cart.getSubtotal().compareTo(new BigDecimal("50")));
    }

    // 4. Failure case: adding an unknown product id throws and leaves no cart behind.
    @Test
    public void addItemWithUnknownProductThrows() {
        FakeRedisClient redis = new FakeRedisClient();
        SingleProductService products = new SingleProductService();
        RedisCartService carts = new RedisCartService(redis, products);

        assertThrows(ProductNotFoundException.class, () -> carts.addItem("u1", "ghost", 1));
        assertTrue(redis.hgetall("cart:u1").isEmpty());
    }

    // 5. Saga compensation runs in reverse order: after inventory reservation and a
    //    successful payment, compensate refunds the payment before releasing inventory.
    @Test
    public void sagaCompensateRefundsPaymentBeforeReleasingInventory() {
        Order order = new Order();
        order.setOrderId("o1");
        order.setItems(Arrays.asList(new OrderItem("p1", 1, new BigDecimal("10"))));
        order.setTotal(new BigDecimal("10"));

        List<String> log = new ArrayList<>();
        RecordingInventoryService inventory = new RecordingInventoryService(log);
        RecordingPaymentService payments = new RecordingPaymentService(log);
        OrderSaga saga = new OrderSaga("s1", order, new Cart("u1"));

        saga.reserveInventory(inventory);
        saga.processPayment(payments);
        saga.compensate(inventory, payments);

        // Compensation must refund the payment before releasing the inventory.
        assertEquals(Arrays.asList("pay:o1:10", "refund:o1", "release:res_o1"),
            log.subList(1, log.size()));
    }

    // 6. Cache entries are written with a 5-minute TTL (kills TTL mutants the fake
    //    can observe through its put signature).
    @Test
    public void cacheEntriesAreWrittenWithFiveMinuteTtl() {
        FakeCache cache = new FakeCache();
        CountingProductRepository repo = new CountingProductRepository();
        repo.data.put("p1", new PricedProduct(new BigDecimal("10")));
        CachedProductService service = new CachedProductService(repo, cache, new NullSearchIndex());

        service.getProduct("p1");
        assertEquals(Duration.ofMinutes(5), cache.lastTtl);
    }

    // 7. invalidateCache evicts the entry so the next read reloads from the
    //    repository (kills a no-op invalidate mutant).
    @Test
    public void invalidateCacheEvictsEntryAndNextReadReloads() {
        FakeCache cache = new FakeCache();
        CountingProductRepository repo = new CountingProductRepository();
        repo.data.put("p1", new PricedProduct(new BigDecimal("10")));
        CachedProductService service = new CachedProductService(repo, cache, new NullSearchIndex());

        service.getProduct("p1");
        service.invalidateCache("p1");
        service.getProduct("p1");
        assertEquals(2, repo.calls);
    }

    // 8. searchProducts returns whatever the search index returns (kills a
    //    constant-null mutant of the delegation).
    @Test
    public void searchProductsDelegatesToIndex() {
        SearchResult expected = new SearchResult();
        CachedProductService service = new CachedProductService(
            new CountingProductRepository(), new FakeCache(), new FixedSearchIndex(expected));
        assertSame(expected, service.searchProducts(new SearchRequest()));
    }

    // 9. removeItem removes only that item and keeps the rest of the cart.
    @Test
    public void removeItemDeletesOnlyThatItem() {
        FakeRedisClient redis = new FakeRedisClient();
        SingleProductService products = new SingleProductService();
        products.data.put("p1", new PricedProduct(new BigDecimal("10")));
        products.data.put("p2", new PricedProduct(new BigDecimal("20")));
        RedisCartService carts = new RedisCartService(redis, products);

        carts.addItem("u1", "p1", 1);
        carts.addItem("u1", "p2", 2);
        carts.removeItem("u1", "p1");

        Cart cart = carts.getCart("u1");
        assertEquals(1, cart.getItems().size());
        assertEquals("p2", cart.getItems().get(0).getProductId());
        assertEquals(2, cart.getItems().get(0).getQuantity());
    }

    // 10. clearCart removes the whole cart.
    @Test
    public void clearCartRemovesWholeCart() {
        FakeRedisClient redis = new FakeRedisClient();
        SingleProductService products = new SingleProductService();
        products.data.put("p1", new PricedProduct(new BigDecimal("10")));
        RedisCartService carts = new RedisCartService(redis, products);

        carts.addItem("u1", "p1", 1);
        carts.clearCart("u1");
        assertTrue(carts.getCart("u1").getItems().isEmpty());
    }

    // 11. Saga: compensate after only reserveInventory releases inventory and does
    //    NOT refund (kills widening the refund gate to INVENTORY_RESERVED).
    @Test
    public void compensateAfterReserveOnlyReleasesInventoryWithoutRefund() {
        List<String> log = new ArrayList<>();
        RecordingInventoryService inventory = new RecordingInventoryService(log);
        RecordingPaymentService payments = new RecordingPaymentService(log);
        OrderSaga saga = new OrderSaga("s1", order("o1", new BigDecimal("10")), new Cart("u1"));

        saga.reserveInventory(inventory);
        saga.compensate(inventory, payments);

        assertEquals(Arrays.asList("reserve:res_o1", "release:res_o1"), log);
    }

    // 12. Saga: compensate at STARTED (no steps executed) does nothing (kills
    //     widening the release gate to always-fire).
    @Test
    public void compensateAtStartedDoesNothing() {
        List<String> log = new ArrayList<>();
        RecordingInventoryService inventory = new RecordingInventoryService(log);
        RecordingPaymentService payments = new RecordingPaymentService(log);
        OrderSaga saga = new OrderSaga("s1", order("o1", new BigDecimal("10")), new Cart("u1"));

        saga.compensate(inventory, payments);
        assertTrue(log.isEmpty());
    }

    // 13. Saga: a failed payment throws PaymentFailedException, and compensation
    //     afterwards releases the inventory without refunding (payment never
    //     succeeded). Kills mutants that ignore the failure flag.
    @Test
    public void failedPaymentThrowsAndCompensateReleasesWithoutRefund() {
        List<String> log = new ArrayList<>();
        RecordingInventoryService inventory = new RecordingInventoryService(log);
        RecordingPaymentService payments = new RecordingPaymentService(log);
        payments.succeed = false;
        OrderSaga saga = new OrderSaga("s1", order("o1", new BigDecimal("10")), new Cart("u1"));

        saga.reserveInventory(inventory);
        assertThrows(PaymentFailedException.class, () -> saga.processPayment(payments));
        saga.compensate(inventory, payments);

        assertEquals(Arrays.asList("reserve:res_o1", "pay:o1:10", "release:res_o1"), log);
    }
}
