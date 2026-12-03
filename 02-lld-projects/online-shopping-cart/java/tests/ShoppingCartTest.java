import v1_basic.models.*;
import java.util.*;

/**
 * Tests for the v1-basic track of online-shopping-cart (Java), plain-main
 * style like the rest of this unit's tests folder.
 */
public class ShoppingCartTest {
    private static int passed = 0;

    private static void check(boolean cond, String name) {
        if (!cond) throw new AssertionError("FAILED: " + name);
        passed++;
        System.out.println("ok " + name);
    }

    public static void main(String[] args) {
        Product laptop = new Product("P1", "Laptop", "A laptop", 999.99, null, 2.0);
        check("P1".equals(laptop.getId()) && laptop.getPrice() == 999.99 && laptop.getWeight() == 2.0,
                "product fields");

        Cart cart = new Cart("CART-1", "user1");
        Product phone = new Product("P2", "Phone", "A phone", 499.99, null, 0.5);
        cart.addItem(laptop, 1);
        cart.addItem(phone, 2);
        check(cart.getTotalItems() == 3, "total items");
        check(cart.getUniqueProducts() == 2, "unique products");

        // Adding the same product merges the quantity.
        cart.addItem(laptop, 2);
        check(cart.getUniqueProducts() == 2 && cart.getTotalItems() == 5, "add merges quantity");

        check(cart.removeItem("P2"), "remove returns true");
        check(!cart.removeItem("P2"), "remove of missing returns false");
        check(cart.getTotalItems() == 3, "totals after remove");

        // updateQuantity(0) removes the line; a missing line updates to false.
        check(cart.updateQuantity("P1", 5), "update existing");
        check(cart.getTotalItems() == 5, "updated quantity");
        check(cart.updateQuantity("P1", 0), "update to zero removes");
        check(cart.isEmpty(), "cart empty after removal");
        check(!cart.updateQuantity("P1", 1), "update of missing returns false");

        // Pinned as current behavior: v1 rejects a non-positive add (v2 and v3 do not).
        boolean threw = false;
        try {
            cart.addItem(laptop, 0);
        } catch (IllegalArgumentException e) {
            threw = true;
        }
        check(threw, "non-positive add throws");

        cart.addItem(laptop, 3);
        check(Math.abs(cart.getSubtotal() - 2999.97) < 0.001, "subtotal");
        cart.clear();
        check(cart.isEmpty() && cart.getTotalItems() == 0, "clear");

        Inventory inv = new Inventory();
        inv.addStock("P1", 10);
        check(inv.getStock("P1") == 10, "stock added");
        check(inv.checkStock("P1", 10), "check at boundary");
        check(!inv.checkStock("P1", 11), "check over boundary");
        check(inv.deductStock("P1", 3) && inv.getStock("P1") == 7, "deduct");
        check(!inv.deductStock("P1", 8), "deduct too much fails");
        check(inv.getStock("P1") == 7, "stock unchanged after failed deduct");
        check(inv.deductStock("P1", 7) && inv.getStock("P1") == 0, "deduct exact balance");

        System.out.println("\nAll Shopping Cart Tests PASSED! (" + passed + " checks)");
    }
}
