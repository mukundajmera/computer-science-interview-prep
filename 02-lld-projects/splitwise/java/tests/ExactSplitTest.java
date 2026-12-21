import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class ExactSplitTest {

    @Test
    public void testExactSplitInitializationAndAmount() {
        User user = new User("1", "Alice", "alice@test.com");
        double amount = 50.0;
        ExactSplit split = new ExactSplit(user, amount);

        Assertions.assertEquals(user, split.getUser(), "User should match the one provided in constructor");
        Assertions.assertEquals(amount, split.getAmount(), 0.001, "Amount should match the one provided in constructor");
    }

    @Test
    public void testExactSplitWithZeroAmount() {
        User user = new User("2", "Bob", "bob@test.com");
        ExactSplit split = new ExactSplit(user, 0.0);

        Assertions.assertEquals(0.0, split.getAmount(), 0.001, "Amount should be zero");
    }

    @Test
    public void testExactSplitWithNullUser() {
        // The constructor does not explicitly check for null, so we verify it stores null
        // and that calling getAmount still functions correctly.
        ExactSplit split = new ExactSplit(null, 100.0);
        
        Assertions.assertNull(split.getUser(), "User should be null if initialized with null");
        Assertions.assertEquals(100.0, split.getAmount(), 0.001, "Amount should be returned correctly even with null user");
    }
}
