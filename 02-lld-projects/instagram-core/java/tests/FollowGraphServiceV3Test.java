import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Set;

public class FollowGraphServiceV3Test {

    @Test
    public void testFollowAndGetFollowees() {
        FollowGraphServiceV3 service = new FollowGraphServiceV3(10);
        service.follow("user1", "user2");
        service.follow("user1", "user3");

        Set<String> followees = service.getFollowees("user1");
        Assertions.assertEquals(2, followees.size());
        Assertions.assertTrue(followees.contains("user2"));
        Assertions.assertTrue(followees.contains("user3"));
    }

    @Test
    public void testEmptyGraphReturnsEmptySets() {
        FollowGraphServiceV3 service = new FollowGraphServiceV3(5);
        
        Set<String> followers = service.getFollowers("nonexistent");
        Set<String> followees = service.getFollowees("nonexistent");
        
        Assertions.assertEquals(0, followers.size());
        Assertions.assertEquals(0, followees.size());
        Assertions.assertFalse(service.isCelebrity("user1"));
    }

    @Test
    public void testCelebrityThresholdLogic() {
        // Threshold is 2. If 2 people follow, user is a celebrity.
        FollowGraphServiceV3 service = new FollowGraphServiceV3(2);
        
        service.follow("followerA", "celebrity");
        Assertions.assertFalse(service.isCelebrity("celebrity"), "Should not be celebrity with only 1 follower");
        
        service.follow("followerB", "celebrity");
        Assertions.assertTrue(service.isCelebrity("celebrity"), "Should be celebrity with 2 followers");
        
        service.unfollow("followerA", "celebrity");
        Assertions.assertFalse(service.isCelebrity("celebrity"), "Should not be celebrity after unfollow");
    }
}
