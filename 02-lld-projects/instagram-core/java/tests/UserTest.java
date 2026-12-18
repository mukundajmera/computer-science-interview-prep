import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class UserTest {

    @Test
    public void testUserInitializationAndGetters() {
        User user = new User("u123", "john_doe");
        Assertions.assertEquals("u123", user.getUserId());
        Assertions.assertEquals("john_doe", user.getUsername());
    }

    @Test
    public void testSettersWithEmptyStrings() {
        User user = new User("u1", "user1");
        user.setUserId("");
        user.setUsername("");
        Assertions.assertEquals("", user.getUserId());
        Assertions.assertEquals("", user.getUsername());
    }

    @Test
    public void testUpdateUsernameUpdatesValueCorrectly() {
        User user = new User("u1", "original");
        user.setUsername("new_name");
        Assertions.assertEquals("new_name", user.getUsername());
        Assertions.assertNotEquals("original", user.getUsername());
    }
}
