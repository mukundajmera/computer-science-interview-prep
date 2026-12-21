import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;
import java.util.Map;

public class ExpenseManagerTest {

    @Test
    public void testAddExpenseAndBalanceCalculation() {
        ExpenseManager manager = new ExpenseManager();
        User alice = new User("1", "Alice", "alice@test.com");
        User bob = new User("2", "Bob", "bob@test.com");
        manager.addUser(alice);
        manager.addUser(bob);

        Expense expense = Expense.createEqualExpense("Lunch", 100.0, alice, List.of(alice, bob));
        manager.addExpense(expense);

        Map<String, Double> bobBalance = manager.getBalance(bob.getId());
        Assertions.assertEquals(50.0, bobBalance.get(alice.getId()), 0.001);
        
        Map<String, Double> aliceBalance = manager.getBalance(alice.getId());
        Assertions.assertEquals(-50.0, aliceBalance.get(bob.getId()), 0.001);
    }

    @Test
    public void testGetBalanceForNonExistentUserReturnsEmptyMap() {
        ExpenseManager manager = new ExpenseManager();
        Map<String, Double> balance = manager.getBalance("non-existent");
        Assertions.assertNotNull(balance);
        Assertions.assertEquals(0, balance.size());
    }

    @Test
    public void testAddExpenseWithZeroAmount() {
        ExpenseManager manager = new ExpenseManager();
        User alice = new User("1", "Alice", "alice@test.com");
        User bob = new User("2", "Bob", "bob@test.com");
        manager.addUser(alice);
        manager.addUser(bob);

        Expense expense = Expense.createEqualExpense("Freebie", 0.0, alice, List.of(alice, bob));
        manager.addExpense(expense);

        Map<String, Double> bobBalance = manager.getBalance(bob.getId());
        Assertions.assertTrue(bobBalance.isEmpty(), "Balance should be empty for zero amount expense");
    }
}
