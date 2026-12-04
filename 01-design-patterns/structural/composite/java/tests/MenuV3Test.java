import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

class MenuV3Test {

    private Menu buildDinner() {
        Menu dinner = new Menu("Dinner");
        Menu mains = new Menu("Mains");
        Menu desserts = new Menu("Desserts");
        mains.add(new MenuItem("Paneer Bowl", 12.50, true));
        mains.add(new MenuItem("Chicken Bowl", 13.75, false));
        desserts.add(new MenuItem("Kulfi", 5.25, true));
        dinner.add(mains);
        dinner.add(desserts);
        return dinner;
    }

    @Test
    @DisplayName("Menu counts and prices items across nested sections")
    void testCountAndPrice() {
        Menu dinner = buildDinner();
        assertEquals(3, dinner.itemCount());
        // 12.50 + 13.75 + 5.25
        assertEquals(31.50, dinner.totalPrice(), 0.001);
    }

    @Test
    @DisplayName("availableItems excludes sold-out leaves in nested sections")
    void testAvailableNested() {
        Menu cafe = new Menu("Cafe");
        Menu bakery = new Menu("Bakery");
        cafe.add(new MenuItem("Coffee", 3.50, true));
        bakery.add(new MenuItem("Croissant", 4.25, true, false));
        bakery.add(new MenuItem("Bagel", 2.0, false));
        cafe.add(bakery);
        List<MenuItem> available = cafe.availableItems();
        assertEquals(2, available.size());
        assertEquals("Coffee", available.get(0).getName());
        assertEquals("Bagel", available.get(1).getName());
    }

    @Test
    @DisplayName("Sold-out items still count and price")
    void testSoldOutStillCounts() {
        Menu cafe = new Menu("Cafe");
        cafe.add(new MenuItem("Croissant", 4.25, false, false));
        assertEquals(1, cafe.itemCount());
        assertEquals(4.25, cafe.totalPrice(), 0.001);
        assertTrue(cafe.availableItems().isEmpty());
    }

    @Test
    @DisplayName("Empty menu totals are zero")
    void testEmpty() {
        Menu empty = new Menu("Empty");
        assertEquals(0, empty.itemCount());
        assertEquals(0.0, empty.totalPrice(), 0.0);
        assertTrue(empty.availableItems().isEmpty());
    }

    @Test
    @DisplayName("Remove drops a section from the totals")
    void testRemove() {
        Menu dinner = buildDinner();
        Menu extra = new Menu("Extra");
        extra.add(new MenuItem("Soup", 4.0, true));
        dinner.add(extra);
        assertEquals(4, dinner.itemCount());
        dinner.remove(extra);
        assertEquals(3, dinner.itemCount());
    }

    @Test
    @DisplayName("Render shows nested counts and item flags")
    void testRender() {
        Menu cafe = new Menu("Cafe");
        cafe.add(new MenuItem("Coffee", 3.5, true));
        cafe.add(new MenuItem("Pie", 4.0, false, false));
        String[] lines = cafe.render("").split(System.lineSeparator());
        assertEquals(3, lines.length);
        assertEquals("Cafe (2 items)", lines[0]);
        assertTrue(lines[1].startsWith("  Coffee - $") && lines[1].endsWith("(vegetarian, available)"));
        assertTrue(lines[2].startsWith("  Pie - $") && lines[2].endsWith("(regular, sold out)"));
    }
}
