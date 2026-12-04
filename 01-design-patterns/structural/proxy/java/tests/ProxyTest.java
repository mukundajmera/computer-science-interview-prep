import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

public class ProxyTest {

    private String capture(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer));
        try {
            action.run();
        } finally {
            System.setOut(original);
        }
        return buffer.toString().replace("\r", "");
    }

    @Test
    @DisplayName("Virtual proxy should defer loading")
    void testVirtualProxyDeferLoading() {
        String output = capture(() -> new ProxyImage("test.jpg"));
        assertEquals("", output);
    }

    @Test
    @DisplayName("Virtual proxy loads once on first display")
    void testLoadsOnceOnDisplay() {
        ProxyImage proxy = new ProxyImage("a.jpg");
        String output = capture(() -> {
            proxy.display();
            proxy.display();
        });
        assertEquals(1, output.split("Loading image from disk: a.jpg", -1).length - 1);
        assertEquals(2, output.split("Displaying image: a.jpg", -1).length - 1);
    }

    @Test
    @DisplayName("Dimensions come from the lazily loaded image")
    void testDimensionsTriggerLoad() {
        ProxyImage proxy = new ProxyImage("b.jpg");
        int[] size = new int[2];
        String output = capture(() -> {
            size[0] = proxy.getWidth();
            size[1] = proxy.getHeight();
        });
        assertEquals(1920, size[0]);
        assertEquals(1080, size[1]);
        assertTrue(output.contains("Loading image from disk: b.jpg"));
    }
}
