import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class GroupTest {

    @Test
    public void testGroupInitializationAndMemberManagement() {
        Group group = new Group("g1", "Trip");
        User alice = new User("u1", "Alice", "alice@test.com");
        
        group.addMember(alice);
        
        Assertions.assertEquals("g1", group.getId());
        Assertions.assertEquals("Trip", group.getName());
        Assertions.assertEquals(1, group.getMembers().size());
        Assertions.assertEquals(alice, group.getMembers().get(0));
        
        group.removeMember(alice);
        Assertions.assertEquals(0, group.getMembers().size());
    }

    @Test
    public void testAddDuplicateMemberDoesNotIncreaseSize() {
        Group group = new Group("g2", "Roommates");
        User bob = new User("u2", "Bob", "bob@test.com");
        
        group.addMember(bob);
        group.addMember(bob);
        
        Assertions.assertEquals(1, group.getMembers().size(), "Group should not contain duplicate members");
    }

    @Test
    public void testAddExpenseToGroup() {
        Group group = new Group("g3", "Dinner");
        User alice = new User("u1", "Alice", "alice@test.com");
        Expense expense = Expense.createEqualExpense("Pizza", 50.0, alice, List.of(alice));
        
        group.addExpense(expense);
        
        List<Expense> expenses = group.getExpenses();
        Assertions.assertEquals(1, expenses.size());
        Assertions.assertEquals("Pizza", expenses.get(0).getDescription());
        Assertions.assertEquals(50.0, expenses.get(0).getAmount());
    }
}
