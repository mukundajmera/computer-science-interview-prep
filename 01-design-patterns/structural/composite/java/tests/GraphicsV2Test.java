import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class GraphicsV2Test {

    @Test
    @DisplayName("Group area sums nested shapes")
    void testNestedArea() {
        GraphicGroup icon = new GraphicGroup("icon");
        icon.add(new Circle("avatar", 0, 0, 2));
        GraphicGroup badge = new GraphicGroup("badge");
        badge.add(new Rectangle("label", 0, 0, 3, 4));
        icon.add(badge);
        // circle radius 2: 4 * pi = 12.57; rectangle 3 * 4 = 12; total 24.57
        assertEquals(24.566, icon.area(), 0.001);
    }

    @Test
    @DisplayName("Move propagates to nested children")
    void testNestedMove() {
        GraphicGroup dashboard = new GraphicGroup("dashboard");
        GraphicGroup inner = new GraphicGroup("inner");
        Rectangle chart = new Rectangle("chart", 1, 2, 10, 6);
        Circle marker = new Circle("marker", 3, 4, 1);
        inner.add(marker);
        dashboard.add(chart);
        dashboard.add(inner);
        dashboard.move(5, -2);
        assertEquals(6, chart.getX());
        assertEquals(0, chart.getY());
        assertEquals(8, marker.getX());
        assertEquals(2, marker.getY());
    }

    @Test
    @DisplayName("Empty group has zero area and move is a no-op")
    void testEmptyGroup() {
        GraphicGroup group = new GraphicGroup("empty");
        assertEquals(0.0, group.area(), 0.0);
        assertDoesNotThrow(() -> group.move(1, 1));
        assertTrue(group.getChildren().isEmpty());
    }

    @Test
    @DisplayName("Remove takes a child out of area and move")
    void testRemove() {
        GraphicGroup group = new GraphicGroup("g");
        Rectangle rect = new Rectangle("r", 0, 0, 2, 3);
        group.add(rect);
        group.remove(rect);
        group.move(4, 4);
        assertEquals(0.0, group.area(), 0.0);
        assertEquals(0, rect.getX());
    }

    @Test
    @DisplayName("getChildren is a read-only view")
    void testChildrenReadOnly() {
        GraphicGroup group = new GraphicGroup("g");
        assertThrows(UnsupportedOperationException.class,
            () -> group.getChildren().add(new Circle("c", 0, 0, 1)));
    }

    @Test
    @DisplayName("Render indents children below the group line")
    void testRender() {
        GraphicGroup group = new GraphicGroup("g");
        group.add(new Rectangle("r", 1, 2, 2, 3));
        String[] lines = group.render("").split(System.lineSeparator());
        assertEquals(2, lines.length);
        assertTrue(lines[0].startsWith("Group(g) area="));
        assertEquals("  Rectangle(r) at (1, 2)", lines[1]);
    }
}
