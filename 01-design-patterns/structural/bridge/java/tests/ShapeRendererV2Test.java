import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;

class ShapeRendererV2Test {

    @Test
    @DisplayName("Circle renders through SVG then raster after a renderer swap")
    void testCircleSwap() {
        Circle circle = new Circle(5, 10, 3, new SvgRenderer());
        assertEquals("<circle cx=\"5\" cy=\"10\" r=\"3\" />", circle.draw());
        circle.setRenderer(new RasterRenderer());
        assertEquals("Raster circle at (5, 10) with radius 3", circle.draw());
    }

    @Test
    @DisplayName("Rectangle renders through each renderer")
    void testRectangleRenderers() {
        Rectangle rect = new Rectangle(1, 2, 30, 40, new SvgRenderer());
        assertEquals("<rect x=\"1\" y=\"2\" width=\"30\" height=\"40\" />", rect.draw());
        rect.setRenderer(new RasterRenderer());
        assertEquals("Raster rectangle at (1, 2) sized 30x40", rect.draw());
    }

    @Test
    @DisplayName("Recording renderer collects commands from different shapes")
    void testRecording() {
        RecordingRenderer renderer = new RecordingRenderer();
        List<String> commands = Arrays.asList(
            new Circle(0, 0, 2, renderer).draw(),
            new Rectangle(1, 1, 4, 6, renderer).draw());
        assertEquals(Arrays.asList("circle:0:0:2", "rectangle:1:1:4:6"), commands);
        assertEquals(commands, renderer.getCommands());
    }

    @Test
    @DisplayName("getCommands returns a copy")
    void testCommandsCopy() {
        RecordingRenderer renderer = new RecordingRenderer();
        new Circle(0, 0, 1, renderer).draw();
        renderer.getCommands().clear();
        assertEquals(1, renderer.getCommands().size());
    }

    @Test
    @DisplayName("Swapping renderer stops recording on the old one")
    void testSwapStopsRecording() {
        RecordingRenderer first = new RecordingRenderer();
        RecordingRenderer second = new RecordingRenderer();
        Circle circle = new Circle(1, 1, 1, first);
        circle.draw();
        circle.setRenderer(second);
        circle.draw();
        assertEquals(1, first.getCommands().size());
        assertEquals(1, second.getCommands().size());
    }

    @Test
    @DisplayName("A shape without a renderer cannot draw")
    void testNullRenderer() {
        Circle circle = new Circle(1, 1, 1, null);
        assertThrows(NullPointerException.class, () -> circle.draw());
    }
}
