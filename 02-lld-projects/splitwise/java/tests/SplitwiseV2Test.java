import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;

/**
 * Tests for the v2-extended track of Splitwise.
 *
 * Java v2 is v1 plus two new files: ExactSplit.java (which also holds
 * the package-private PercentageSplit) and Group.java. The other v2
 * files are byte-identical copies of v1 (listed under follow-ups).
 */
public class SplitwiseV2Test {

    private static User user(String id, String name) {
        return new User(id, name, name.toLowerCase() + "@email.com");
    }

    @Test
    @DisplayName("ExactSplit returns the amount it was given")
    void exactSplitReturnsItsAmount() {
        ExactSplit split = new ExactSplit(user("U1", "Alice"), 42.75);
        assertEquals(42.75, split.getAmount(), 0.001);
    }

    @Test
    @DisplayName("PercentageSplit computes from the total")
    void percentageSplitComputesFromTheTotal() {
        PercentageSplit split = new PercentageSplit(user("U1", "Alice"), 25.0, 200.0);
        assertEquals(50.0, split.getAmount(), 0.001);
        assertEquals(25.0, split.getPercentage(), 0.001);
    }

    @Test
    @DisplayName("PercentageSplit rounds to two decimals")
    void percentageSplitRoundsToTwoDecimals() {
        PercentageSplit split = new PercentageSplit(user("U1", "Alice"), 33.333, 100.0);
        // 100.0 * 33.333 / 100 = 33.333, rounded to 33.33
        assertEquals(33.33, split.getAmount(), 0.001);
    }

    @Test
    @DisplayName("PercentageSplit of zero percent is zero")
    void percentageSplitOfZeroPercentIsZero() {
        // Edge case.
        PercentageSplit split = new PercentageSplit(user("U1", "Alice"), 0.0, 200.0);
        assertEquals(0.0, split.getAmount(), 0.001);
    }

    @Test
    @DisplayName("Group deduplicates its members")
    void groupDeduplicatesMembers() {
        Group group = new Group("G1", "Trip");
        User alice = user("U1", "Alice");
        group.addMember(alice);
        group.addMember(alice);
        // User equality is by id, so even a fresh instance deduplicates.
        group.addMember(user("U1", "Alice"));

        assertEquals(1, group.getMembers().size());
    }

    @Test
    @DisplayName("Group member and expense lists are copies")
    void groupListsAreCopies() {
        Group group = new Group("G1", "Trip");
        User alice = user("U1", "Alice");
        group.addMember(alice);

        group.getMembers().clear();
        assertEquals(1, group.getMembers().size());

        Expense expense = Expense.createEqualExpense("Dinner", 100.0, alice,
                Arrays.asList(alice, user("U2", "Bob")));
        group.addExpense(expense);
        group.getExpenses().clear();
        assertEquals(1, group.getExpenses().size());
        assertEquals(expense.getId(), group.getExpenses().get(0).getId());
    }

    @Test
    @DisplayName("Group removeMember drops the user")
    void groupRemoveMemberDropsTheUser() {
        Group group = new Group("G1", "Trip");
        User alice = user("U1", "Alice");
        User bob = user("U2", "Bob");
        group.addMember(alice);
        group.addMember(bob);

        group.removeMember(alice);

        assertEquals(1, group.getMembers().size());
        assertEquals("U2", group.getMembers().get(0).getId());
    }

    @Test
    @DisplayName("The v2 folder still loads the base manager")
    void v2FolderLoadsTheBaseManager() {
        // The copied v1 files must stay usable from the v2 folder.
        ExpenseManager manager = new ExpenseManager();
        manager.addUser(user("U1", "Alice"));
        assertEquals("Alice", manager.getUser("U1").getName());
        assertNull(manager.getUser("U99"));
    }
}
