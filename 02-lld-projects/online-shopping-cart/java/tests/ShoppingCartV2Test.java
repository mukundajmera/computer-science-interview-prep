import v2_extended.*;
import v2_extended.models.*;
import v2_extended.enums.*;
import java.util.*;

/**
 * Tests for the v2-extended track of online-shopping-cart (Java), plain-main
 * style like the rest of this unit's tests folder.
 *
 * v2 adds Coupon (with DiscountType), PriceSummary and the PricingEngine.
 */
public class ShoppingCartV2Test {
    private static int passed = 0;

    private static void check(boolean cond, String name) {
        if (!cond) throw new AssertionError("FAILED: " + name);
        passed++;
        System.out.println("ok " + name);
    }

    private static Date inDays(int days) {
        return new Date(System.currentTimeMillis() + days * 24L * 60 * 60 * 1000);
    }

    public static void main(String[] args) {
        // --- Coupon rules
        Coupon pct = new Coupon("SAVE20", DiscountType.PERCENTAGE, 20, 50, 100, inDays(1), 5);
        check(pct.calculateDiscount(200) == 40.0, "percentage discount");
        check(pct.calculateDiscount(2000) == 100.0, "percentage capped by maxDiscount");
        Coupon uncapped = new Coupon("NOCAP", DiscountType.PERCENTAGE, 20, 0, 100000, inDays(1), 5);
        check(uncapped.calculateDiscount(2000) == 400.0, "uncapped percentage");

        Coupon flat = new Coupon("FLAT30", DiscountType.FIXED_AMOUNT, 30, 100, 1000, inDays(1), 5);
        check(flat.calculateDiscount(150) == 30.0, "fixed discount");
        // Pinned as current behavior: Java FIXED_AMOUNT is NOT capped at the
        // subtotal (Python caps it), so a small cart can go negative.
        check(flat.calculateDiscount(20) == 0.0, "fixed below minAmount is zero");
        Coupon flatNoMin = new Coupon("FLATNOMIN", DiscountType.FIXED_AMOUNT, 30, 0, 1000, inDays(1), 5);
        check(flatNoMin.calculateDiscount(20) == 30.0, "fixed not capped at subtotal");

        // Pinned as current behavior: BUY_X_GET_Y takes the fixed branch.
        Coupon bxgy = new Coupon("BXGY", DiscountType.BUY_X_GET_Y, 10, 0, 1000, inDays(1), 5);
        check(bxgy.calculateDiscount(100) == 10.0, "BUY_X_GET_Y behaves as fixed");

        // minAmount boundary is inclusive.
        Coupon minC = new Coupon("MIN", DiscountType.PERCENTAGE, 10, 100, 1000, inDays(1), 5);
        check(minC.isApplicable(100), "minAmount boundary inclusive");
        check(!minC.isApplicable(99.99), "below minAmount not applicable");

        Coupon expired = new Coupon("OLD", DiscountType.PERCENTAGE, 20, 0, 1000, inDays(-1), 5);
        check(expired.isExpired() && !expired.isValid() && expired.calculateDiscount(200) == 0.0,
                "expired coupon gives nothing");

        Coupon limited = new Coupon("LIM", DiscountType.PERCENTAGE, 10, 0, 1000, inDays(1), 2);
        limited.use();
        check(limited.isValid(), "valid before the usage limit");
        limited.use();
        check(!limited.isValid(), "exhausted at the usage limit");
        check(limited.calculateDiscount(100) == 0.0, "exhausted coupon gives nothing");

        // --- PricingEngine (defaults: tax 8%, shipping 5/kg, free at 100)
        Cart cart = new Cart("CART-1", "user1");
        cart.addItem(new Product("P1", "Laptop", 1000.00, null, 2.0), 1);
        PricingEngine engine = new PricingEngine();
        PriceSummary s = engine.calculate(cart, null);
        check(s.subtotal == 1000.00 && s.discount == 0.0, "engine subtotal without coupon");
        check(Math.abs(s.tax - 80.0) < 0.001, "tax is 8 percent");
        check(s.shipping == 0.0, "free shipping over 100");
        check(Math.abs(s.total - 1080.0) < 0.001, "total");

        Coupon c20 = new Coupon("C20", DiscountType.PERCENTAGE, 20, 0, 1000, inDays(1), 5);
        PriceSummary s2 = engine.calculate(cart, c20);
        check(s2.discount == 200.0, "coupon discount in engine");
        check("C20".equals(s2.couponCode), "coupon code recorded");
        check(Math.abs(s2.tax - 64.0) < 0.001, "tax on after-discount");

        // Pinned as current behavior: the free-shipping check uses the
        // after-discount amount (Python uses the pre-discount subtotal).
        Cart small = new Cart("CART-2", "user1");
        small.addItem(new Product("P2", "Cable", 120.00, null, 1.0), 1);
        PriceSummary s3 = engine.calculate(small, c20);
        check(s3.discount == 24.0, "small cart discount");
        check(Math.abs(s3.shipping - 5.0) < 0.001, "shipping charged when after-discount is under 100");

        // Boundary: after-discount exactly at the threshold ships free.
        Cart edge = new Cart("CART-E", "user1");
        edge.addItem(new Product("P4", "Keyboard", 100.00, null, 1.0), 1);
        check(engine.calculate(edge, null).shipping == 0.0, "free shipping at exactly 100");

        // --- v2 cart holds a single coupon; clear drops it.
        Cart c2 = new Cart("CART-3", "user1");
        c2.applyCoupon(c20);
        check(c2.getAppliedCoupon() == c20, "applied coupon stored");
        c2.addItem(new Product("P3", "Mouse", 25.00, null, 0.2), 1);
        c2.clear();
        check(c2.getAppliedCoupon() == null && c2.isEmpty(), "clear drops the coupon");

        // Pinned as current behavior: v2 addItem does not reject a
        // non-positive quantity; only v1 throws IllegalArgumentException
        // (v2-extended/models/Cart.java addItem has no check, like v3).
        Cart cz = new Cart("CART-4", "user1");
        cz.addItem(new Product("P4", "Cable", 5.00, null, 0.1), 0);
        check(cz.getItems().size() == 1 && cz.getItems().get(0).getQuantity() == 0,
                "zero-quantity add accepted in v2");

        System.out.println("\nAll Shopping Cart V2 Tests PASSED! (" + passed + " checks)");
    }
}
