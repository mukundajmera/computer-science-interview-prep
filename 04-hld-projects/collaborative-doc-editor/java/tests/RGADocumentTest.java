package collab.v3;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class RGADocumentTest {

    @Test
    public void testInsertAndGetContent() {
        RGADocument doc = new RGADocument();
        RGADocument.RGANodeID id1 = new RGADocument.RGANodeID(1, "client1");
        
        doc.insert(null, id1, "A");
        
        Assertions.assertEquals("A", doc.getContent());
    }

    @Test
    public void testEmptyDocumentContent() {
        RGADocument doc = new RGADocument();
        
        Assertions.assertEquals("", doc.getContent());
    }

    @Test
    public void testDeleteNonExistentNodeDoesNotThrow() {
        RGADocument doc = new RGADocument();
        RGADocument.RGANodeID fakeId = new RGADocument.RGANodeID(999, "ghost");
        
        // The implementation checks if node exists in map before setting isDeleted
        // This test ensures no exception is thrown when deleting a non-existent ID
        Assertions.assertDoesNotThrow(() -> {
            doc.delete(fakeId);
        });
        Assertions.assertEquals("", doc.getContent());
    }
}
