package prototype.v1;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

public class PrototypeTest {

    @Test
    @DisplayName("Shape cloning produces independent instances with identical state")
    void testShapeCloningProducesIndependentObjects() {
        Circle originalCircle = new Circle();
        originalCircle.setRadius(25).setColor("red").setPosition(10, 20);

        Circle clonedCircle = originalCircle.clone();
        assertNotSame(originalCircle, clonedCircle);
        assertEquals(originalCircle.toString(), clonedCircle.toString());

        clonedCircle.setPosition(50, 60);
        assertNotEquals(originalCircle.toString(), clonedCircle.toString());

        Rectangle originalRect = new Rectangle();
        originalRect.setDimensions(30, 40).setColor("blue");
        Rectangle clonedRect = originalRect.clone();
        assertNotSame(originalRect, clonedRect);
        assertEquals(originalRect.toString(), clonedRect.toString());
    }

    @Test
    @DisplayName("Document clone performs deep copy on collections")
    void testDocumentDeepCopyIndependence() {
        Document originalDoc = new Document();
        originalDoc.setTitle("Spec")
                .setContent("Initial content")
                .addTag("draft")
                .addMetadata("author", "Alice");

        Document clonedDoc = originalDoc.clone();
        assertNotSame(originalDoc, clonedDoc);

        clonedDoc.setTitle("Final Spec")
                .addTag("reviewed")
                .addMetadata("reviewer", "Bob");

        assertFalse(originalDoc.toString().contains("reviewed"));
        assertFalse(originalDoc.toString().contains("Bob"));
        assertTrue(clonedDoc.toString().contains("reviewed"));
    }

    @Test
    @DisplayName("PrototypeRegistry registers and returns clones, throwing on missing key")
    void testPrototypeRegistryLookupAndMissingKey() {
        Circle protoCircle = new Circle();
        protoCircle.setRadius(5).setColor("green");
        PrototypeRegistry.register("green-circle-test", protoCircle);

        assertTrue(PrototypeRegistry.contains("green-circle-test"));
        Shape clone = (Shape) PrototypeRegistry.getClone("green-circle-test");
        assertNotNull(clone);
        assertNotSame(protoCircle, clone);

        assertThrows(IllegalArgumentException.class, () -> PrototypeRegistry.getClone("non-existent-key"));
    }
}
