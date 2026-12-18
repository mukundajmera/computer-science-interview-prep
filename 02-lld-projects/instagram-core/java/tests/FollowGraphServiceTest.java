import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Set;

public class FollowGraphServiceTest {

    @Test
    public void testFollowAndGetFollowees() {
        FollowGraphService service = new FollowGraphService(10);
        service.follow("user1", "user2");
        service.follow("user1", "user3");

        Set<String> followees = service.getFollowees("user1");
        Assertions.assertEquals(2, followees.size());
        Assertions.assertTrue(followees.contains("user2"));
        Assertions.assertTrue(followees.contains("user3"));
    }

    @Test
    public void testGetFolloweesForUserWithNoFolloweesReturnsEmptySet() {
        FollowGraphService service = new FollowGraphService(10);
        Set<String> followees = service.getFollowees("nonExistentUser");
        
        Assertions.assertNotNull(followees);
        Assertions.assertEquals(0, followees.size());
    }

    @Test
    public void testPrivacySettings() {
        FollowGraphService service = new FollowGraphService(10);
        service.setPrivacy("user1", true);
        
        Assertions.assertEquals(true, service.isPrivate("user1"));
        Assertions.assertEquals(false, service.isPrivate("user2"));
    }
}
