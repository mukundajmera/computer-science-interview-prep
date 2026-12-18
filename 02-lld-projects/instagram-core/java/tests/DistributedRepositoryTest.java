import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Optional;

public class DistributedRepositoryTest {

    @Test
    public void testSaveAndFindPostSuccessfully() {
        DistributedRepository repo = new DistributedRepository();
        PostMetadataV3 post = new PostMetadataV3("p1", "u1", "m1", "caption", "us-east", 100L);
        
        repo.save("p1", post, "us-east");
        Optional<PostMetadataV3> found = repo.find("p1", "us-east");
        
        Assertions.assertTrue(found.isPresent());
        Assertions.assertEquals("p1", found.get().getPostId());
        Assertions.assertEquals("us-east", found.get().getRegion());
    }

    @Test
    public void testFindReturnsEmptyForNonExistentKeyOrWrongRegion() {
        DistributedRepository repo = new DistributedRepository();
        PostMetadataV3 post = new PostMetadataV3("p1", "u1", "m1", "caption", "us-east", 100L);
        repo.save("p1", post, "us-east");
        
        // Test non-existent key
        Assertions.assertEquals(Optional.empty(), repo.find("non-existent", "us-east"));
        
        // Test wrong region
        Assertions.assertEquals(Optional.empty(), repo.find("p1", "eu-west"));
    }

    @Test
    public void testDeleteRemovesPostFromRepository() {
        DistributedRepository repo = new DistributedRepository();
        PostMetadataV3 post = new PostMetadataV3("p1", "u1", "m1", "caption", "us-east", 100L);
        
        repo.save("p1", post, "us-east");
        repo.delete("p1");
        
        Optional<PostMetadataV3> found = repo.find("p1", "us-east");
        Assertions.assertEquals(Optional.empty(), found);
        Assertions.assertEquals(0, repo.getAllPosts().size());
    }
}
