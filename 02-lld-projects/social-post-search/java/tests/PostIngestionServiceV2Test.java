package v2_extended;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;
import java.util.Optional;

public class PostIngestionServiceV2Test {

    @Test
    public void testUpsertAndRetrievePost() {
        PostIngestionServiceV2 service = new PostIngestionServiceV2();
        String postId = "post1";
        String content = "hello world";
        
        service.upsert(postId, content);
        
        Optional<String> retrieved = service.get(postId);
        Assertions.assertTrue(retrieved.isPresent());
        Assertions.assertEquals(content, retrieved.get());
    }

    @Test
    public void testSearchWithEmptyQueryReturnsEmptyList() {
        PostIngestionServiceV2 service = new PostIngestionServiceV2();
        service.upsert("p1", "java programming");
        
        List<String> results = service.search("");
        
        Assertions.assertNotNull(results);
        Assertions.assertEquals(0, results.size());
    }

    @Test
    public void testDeletePostRemovesItFromService() {
        PostIngestionServiceV2 service = new PostIngestionServiceV2();
        String postId = "p1";
        service.upsert(postId, "content");
        
        service.delete(postId);
        
        Optional<String> retrieved = service.get(postId);
        Assertions.assertFalse(retrieved.isPresent());
    }
}
