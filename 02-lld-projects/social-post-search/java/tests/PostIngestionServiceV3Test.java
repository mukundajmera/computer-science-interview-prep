package v3_optimized;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import java.util.List;

public class PostIngestionServiceV3Test {

    @Test
    public void testUpsertAndGetSuccess() {
        PostIngestionServiceV3 service = new PostIngestionServiceV3();
        String postId = "post1";
        String content = "hello world";
        String key = "key1";
        
        boolean result = service.upsert(postId, content, key, "us-east");
        
        Assertions.assertTrue(result);
        Optional<String> retrieved = service.get(postId, "us-east");
        Assertions.assertTrue(retrieved.isPresent());
        Assertions.assertEquals(content, retrieved.get());
    }

    @Test
    public void testIdempotencyRejection() {
        PostIngestionServiceV3 service = new PostIngestionServiceV3();
        String postId = "post1";
        String content = "hello";
        String key = "duplicateKey";
        
        // First attempt
        boolean firstResult = service.upsert(postId, content, key, "us-east");
        Assertions.assertTrue(firstResult);
        
        // Second attempt with same key immediately
        boolean secondResult = service.upsert("post2", "different content", key, "us-east");
        Assertions.assertFalse(secondResult);
    }

    @Test
    public void testDeletePostRemovesFromIndex() {
        PostIngestionServiceV3 service = new PostIngestionServiceV3();
        String postId = "post1";
        service.upsert(postId, "java programming", "key1", "us-east");
        
        service.delete(postId, "us-east");
        
        Optional<String> retrieved = service.get(postId, "us-east");
        Assertions.assertFalse(retrieved.isPresent());
        
        List<String> searchResults = service.search("java", "us-east");
        Assertions.assertEquals(0, searchResults.size());
    }
}
