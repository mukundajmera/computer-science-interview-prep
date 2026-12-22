package v2_extended;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class ContentDeduplicatorTest {

    @Test
    public void testIsDuplicateIdentifiesRepeatedContent() {
        ContentDeduplicator deduplicator = new ContentDeduplicator();
        String content = "<html><body>Hello World</body></html>";
        
        // First time: not a duplicate
        boolean firstResult = deduplicator.isDuplicate(content);
        Assertions.assertEquals(false, firstResult, "First occurrence should not be a duplicate");
        
        // Second time: is a duplicate
        boolean secondResult = deduplicator.isDuplicate(content);
        Assertions.assertEquals(true, secondResult, "Second occurrence should be a duplicate");
    }

    @Test
    public void testIsDuplicateWithEmptyContent() {
        ContentDeduplicator deduplicator = new ContentDeduplicator();
        String empty = "";
        
        boolean firstResult = deduplicator.isDuplicate(empty);
        Assertions.assertEquals(false, firstResult, "Empty string should be processed as unique initially");
        
        boolean secondResult = deduplicator.isDuplicate(empty);
        Assertions.assertEquals(true, secondResult, "Empty string should be identified as duplicate on second call");
    }

    @Test
    public void testIsDuplicateRejectsNullInput() {
        ContentDeduplicator deduplicator = new ContentDeduplicator();
        
        // The implementation calls content.getBytes(), which throws NullPointerException if content is null
        Assertions.assertThrows(NullPointerException.class, () -> {
            deduplicator.isDuplicate(null);
        }, "Passing null to isDuplicate should throw a NullPointerException");
    }
}
