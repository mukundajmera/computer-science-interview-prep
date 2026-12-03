import v3_optimized.*;
import v3_optimized.models.*;
import v3_optimized.enums.*;
import java.util.*;

/**
 * Tests for the v3-optimized track of online-shopping-cart (Java), plain-main
 * style like the rest of this unit's tests folder.
 *
 * v3 adds the CouponValidator, multi-coupon stacking in the PricingEngine,
 * and the warehouse/hold InventoryManager. Its cart is concurrent.
 */
public class ShoppingCartV3Test {
    private static int passed = 0;

    private static void check(boolean cond, String name) {
        if (!cond) throw new AssertionError("FAILED: " + name);
        passed++;
        System.out.println("ok " + name);
    }

    private static Date inDays(int days) {
        return new Date(System.currentTimeMillis() + days * 24L * 60 * 60 * 1000);
    }

    private static Coupon pct(String code, double value) {
        return new Coupon(code, DiscountType.PERCENTAGE, value, 0, 100000, inDays(1), 100);
    }

    private static Coupon flat(String code, double value) {
        return new Coupon(code, DiscountType.FIXED_AMOUNT, value, 0, 100000, inDays(1), 100);
    }

    public static void main(String[] args) throws Exception {
        // --- CouponValidator stacking rules
        CouponValidator validator = new CouponValidator();
        List<Coupon> applied = new ArrayList<>();
        Coupon p10 = pct("P10", 10);
        check(validator.canApply(applied, p10), "first coupon ok");
        applied.add(p10);
        check(!validator.canApply(applied, pct("P10", 15)), "duplicate code rejected");
        check(!validator.canApply(applied, pct("P20", 20)), "second percentage rejected");
        check(validator.canApply(applied, flat("F5", 5)), "fixed after percentage ok");
        applied.add(flat("F5", 5));
        applied.add(flat("F6", 6));
        check(!validator.canApply(applied, flat("F7", 7)), "fourth coupon rejected");

        Coupon dead = new Coupon("DEAD", DiscountType.PERCENTAGE, 10, 0, 1000, inDays(-1), 5);
        check(!validator.canApply(new ArrayList<Coupon>(), dead), "invalid coupon rejected");

        // Duplicate code on a FIXED coupon (not masked by the percentage rule).
        List<Coupon> fixedOnly = new ArrayList<>();
        fixedOnly.add(flat("DUP", 5));
        check(!validator.canApply(fixedOnly, flat("DUP", 6)), "duplicate fixed code rejected");

        // --- Multi-coupon pricing stacks on the diminishing subtotal
        Cart cart = new Cart("CART-1", "user1");
        cart.addItem(new Product("P1", "Laptop", 1000.00, null, 2.0), 1);
        PricingEngine engine = new PricingEngine();
        List<Coupon> two = new ArrayList<>();
        two.add(pct("P10B", 10));
        two.add(flat("F100", 100));
        PriceSummary s = engine.calculate(cart, two);
        check(s.subtotal == 1000.0, "stacking subtotal");
        check(s.discount == 200.0, "stacked discount 100 + 100");
        check("P10B F100".equals(s.couponCode), "codes joined with a space");
        check(Math.abs(s.tax - 64.0) < 0.001, "tax on after-discount 800");
        check(s.shipping == 0.0, "free shipping after discount over 100");

        // Discount is capped at the subtotal.
        PriceSummary s2 = engine.calculate(cart, Collections.singletonList(flat("FALL", 5000)));
        check(s2.discount == 1000.0, "discount capped at subtotal");
        // Pinned as current behavior: a fully discounted cart still pays
        // shipping (afterDiscount 0 is under the free-shipping threshold).
        check(s2.total == 10.0, "fully discounted cart still pays shipping");

        // Single-coupon overload delegates to the list version.
        PriceSummary s3 = engine.calculate(cart, pct("P10C", 10));
        check(s3.discount == 100.0, "single-coupon overload");
        PriceSummary s4 = engine.calculate(cart, (Coupon) null);
        check(s4.discount == 0.0, "null coupon overload");

        // Pinned as current behavior: after an overdraw the running subtotal
        // floors at zero, and a zero-minimum coupon still "applies" to it
        // (its code is recorded, discount 0).
        List<Coupon> overdraw = new ArrayList<>();
        overdraw.add(flat("BIG", 5000));
        overdraw.add(flat("PENNY", 1));
        PriceSummary s5 = engine.calculate(cart, overdraw);
        check("BIG PENNY".equals(s5.couponCode), "coupon after overdraw still recorded");

        // --- Cart: concurrent adds merge
        Cart cc = new Cart("CART-2", "user1");
        Product phone = new Product("P2", "Phone", 499.99, null, 0.5);
        Thread[] ts = new Thread[5];
        for (int i = 0; i < 5; i++) {
            ts[i] = new Thread(() -> {
                for (int j = 0; j < 10; j++) cc.addItem(phone, 1);
            });
            ts[i].start();
        }
        for (Thread t : ts) t.join();
        check(cc.getItems().size() == 1, "concurrent adds stay one line");
        check(cc.getItems().get(0).getQuantity() == 50, "concurrent quantity 50");

        // Pinned as current behavior: v3 addItem does not reject a
        // non-positive quantity (v1 throws IllegalArgumentException, v2 and v3 do not).
        Cart cz = new Cart("CART-3", "user1");
        cz.addItem(phone, 0);
        check(cz.getItems().size() == 1 && cz.getItems().get(0).getQuantity() == 0,
                "zero-quantity add accepted in v3");

        // Pinned as current behavior: v3 cart drops getTotalItems,
        // getUniqueProducts and updateQuantity.
        for (String m : new String[] {"getTotalItems", "getUniqueProducts", "updateQuantity"}) {
            boolean missing = false;
            try {
                Cart.class.getMethod(m, m.equals("updateQuantity") ? new Class<?>[] {String.class, int.class} : new Class<?>[0]);
            } catch (NoSuchMethodException e) {
                missing = true;
            }
            check(missing, "v3 cart has no " + m);
        }

        // getAppliedCoupon returns the first of the list.
        Cart cl = new Cart("CART-4", "user1");
        Coupon first = pct("FIRST", 5);
        cl.applyCoupon(first);
        cl.applyCoupon(flat("SECOND", 5));
        check(cl.getAppliedCoupons().size() == 2 && cl.getAppliedCoupon() == first,
                "getAppliedCoupon returns the first");

        // --- InventoryManager across warehouses
        InventoryManager im = new InventoryManager();
        im.addWarehouse(new Warehouse("W1", "North"));
        im.addWarehouse(new Warehouse("W2", "South"));
        im.addStock("W1", "P1", 3);
        im.addStock("W2", "P1", 4);
        check(im.getTotalAvailableStock("P1") == 7, "total stock across warehouses");

        List<String> holds = new ArrayList<>();
        check(im.reserveStockAcrossWarehouses("P1", 5, holds), "reserve across warehouses");
        check(holds.size() == 2, "reservation split into two holds");
        check(im.getTotalAvailableStock("P1") == 2, "available after reserve");

        // Over-reserve fails and rolls back every hold it made.
        List<String> rollback = new ArrayList<>();
        check(!im.reserveStockAcrossWarehouses("P1", 10, rollback), "over-reserve fails");
        check(rollback.isEmpty(), "failed reserve leaves no hold ids");
        check(im.getTotalAvailableStock("P1") == 2, "failed reserve rolled back");

        // Commit one hold deducts its warehouse stock: the hold (3 or 2
        // units, map order aside) is replaced by the same deduction, so
        // available stays 2.
        check(im.commitHold(holds.get(0)), "commit hold");
        check(im.getTotalAvailableStock("P1") == 2, "available unchanged after commit");
        check(!im.commitHold("unknown-hold"), "unknown hold commit fails");
        check(!im.commitHold(holds.get(0)), "double commit fails");
        check(im.commitHold(holds.get(1)), "commit the second hold");
        check(im.getTotalAvailableStock("P1") == 2, "stock left after both commits");

        // A fully held warehouse contributes no hold, not even a zero one.
        InventoryManager im2 = new InventoryManager();
        im2.addWarehouse(new Warehouse("WA", "A"));
        im2.addWarehouse(new Warehouse("WB", "B"));
        im2.addStock("WA", "P1", 3);
        im2.addStock("WB", "P1", 4);
        List<String> firstHolds = new ArrayList<>();
        check(im2.reserveStockAcrossWarehouses("P1", 3, firstHolds), "reserve all of one warehouse");
        List<String> secondHolds = new ArrayList<>();
        check(im2.reserveStockAcrossWarehouses("P1", 2, secondHolds), "reserve from the other");
        check(secondHolds.size() == 1, "no zero-quantity hold from the exhausted warehouse");

        // An expired hold cannot be committed (reflection injects one past TTL).
        InventoryManager im3 = new InventoryManager();
        im3.addWarehouse(new Warehouse("WX", "X"));
        im3.addStock("WX", "P1", 5);
        InventoryHold stale = new InventoryHold("stale-hold", "P1", "WX", 2, System.currentTimeMillis() - 1000);
        java.lang.reflect.Field f = InventoryManager.class.getDeclaredField("activeHolds");
        f.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<String, InventoryHold> map = (Map<String, InventoryHold>) f.get(im3);
        map.put(stale.getHoldId(), stale);
        check(!im3.commitHold("stale-hold"), "expired hold cannot be committed");

        System.out.println("\nAll Shopping Cart V3 Tests PASSED! (" + passed + " checks)");
    }
}
