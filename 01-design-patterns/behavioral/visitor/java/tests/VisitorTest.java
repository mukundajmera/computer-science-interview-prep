import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.List;

public class VisitorTest {

    @Test
    @DisplayName("AreaCalculator visits shapes and accumulates total area correctly")
    void testAreaCalculatorVisitsAllShapes() {
        Circle circle = new Circle(5.0);
        Rectangle rectangle = new Rectangle(4.0, 6.0);
        Triangle triangle = new Triangle(3.0, 4.0);

        AreaCalculator calc = new AreaCalculator();
        circle.accept(calc);
        rectangle.accept(calc);
        triangle.accept(calc);

        double expectedArea = (Math.PI * 25.0) + (24.0) + (0.5 * 3.0 * 4.0);
        assertEquals(expectedArea, calc.getTotalArea(), 0.01);
    }

    @Test
    @DisplayName("DrawingVisitor visits all shapes without throwing exceptions")
    void testDrawingVisitorVisitsAllShapes() {
        DrawingVisitor visitor = new DrawingVisitor();
        Circle circle = new Circle(2.5);
        Rectangle rectangle = new Rectangle(5.0, 10.0);
        Triangle triangle = new Triangle(4.0, 5.0);

        assertDoesNotThrow(() -> circle.accept(visitor));
        assertDoesNotThrow(() -> rectangle.accept(visitor));
        assertDoesNotThrow(() -> triangle.accept(visitor));
    }

    @Test
    @DisplayName("Polymorphic shapes accept visitor in a collection")
    void testShapesAcceptVisitorPolymorphically() {
        List<Shape> shapes = List.of(
            new Circle(3.0),
            new Rectangle(2.0, 5.0),
            new Triangle(6.0, 2.0)
        );

        AreaCalculator calc = new AreaCalculator();
        for (Shape shape : shapes) {
            shape.accept(calc);
        }

        double expected = (Math.PI * 9.0) + 10.0 + 6.0;
        assertEquals(expected, calc.getTotalArea(), 0.01);
    }
}
