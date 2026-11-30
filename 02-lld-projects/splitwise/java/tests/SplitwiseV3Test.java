import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Tests for the real v3-optimized Splitwise (AT-091).
 * The settlement tests fail on the old v3 (a copy of v1), which has no
 * getSimplifiedSettlements, no recordPayment and no SplitType API.
 */
public class SplitwiseV3Test {

    private ExpenseManager demoManager() {
        ExpenseManager manager = new ExpenseManager();
        manager.addUser(new User("U1", "Alice", "alice@email.com"));
        manager.addUser(new User("U2", "Bob", "bob@email.com"));
        manager.addUser(new User("U3", "Charlie", "charlie@email.com"));
        manager.addUser(new User("U4", "Diana", "diana@email.com"));
        manager.addExpense(100.0, "Dinner", "U1", SplitType.EQUAL,
                Arrays.asList("U1", "U2", "U3", "U4"));
        manager.addExpense(60.0, "Taxi", "U2", SplitType.EXACT,
                Arrays.asList("U1", "U2", "U3"), Arrays.asList(20.0, 20.0, 20.0));
        manager.addExpense(200.0, "Hotel", "U3", SplitType.PERCENTAGE,
                Arrays.asList("U1", "U2", "U3", "U4"),
                Arrays.asList(10.0, 20.0, 40.0, 30.0));
        return manager;
    }

    @Test
    @DisplayName("V3: equal split updates pairwise balances")
    void testEqualSplitBalances() {
        ExpenseManager manager = new ExpenseManager();
        manager.addUser(new User("U1", "Alice", "a@e.com"));
        manager.addUser(new User("U2", "Bob", "b@e.com"));
        manager.addUser(new User("U3", "Charlie", "c@e.com"));
        manager.addExpense(300.0, "Dinner", "U1", SplitType.EQUAL,
                Arrays.asList("U1", "U2", "U3"));
        Map<String, Double> bob = manager.getBalance("U2");
        assertEquals(100.0, bob.get("U1"), 0.01);
        Map<String, Double> alice = manager.getBalance("U1");
        assertEquals(-100.0, alice.get("U2"), 0.01);
    }

    @Test
    @DisplayName("V3: split validation rejects wrong totals")
    void testSplitValidation() {
        ExpenseManager manager = new ExpenseManager();
        manager.addUser(new User("U1", "Alice", "a@e.com"));
        manager.addUser(new User("U2", "Bob", "b@e.com"));
        assertNull(manager.addExpense(100.0, "Bad", "U1", SplitType.EXACT,
                Arrays.asList("U1", "U2"), Arrays.asList(10.0, 10.0)));
    }

    @Test
    @DisplayName("V3: recordPayment reduces the debt")
    void testRecordPayment() {
        ExpenseManager manager = new ExpenseManager();
        manager.addUser(new User("U1", "Alice", "a@e.com"));
        manager.addUser(new User("U2", "Bob", "b@e.com"));
        manager.addExpense(100.0, "Lunch", "U1", SplitType.EQUAL, Arrays.asList("U1", "U2"));
        assertTrue(manager.recordPayment("U2", "U1", 30.0));
        assertEquals(20.0, manager.getBalance("U2").get("U1"), 0.01);
        assertFalse(manager.recordPayment("U2", "U1", -5.0));
        assertFalse(manager.recordPayment("U1", "U2", 10.0));  // U1 owes nothing
    }

    @Test
    @DisplayName("V3: simplified settlements match the Python v3 result")
    void testSimplifiedSettlementsMatchPython() {
        // Same scenario as the Python v3 demo; Python returns exactly
        // [(U2->U1 25.0), (U4->U1 10.0), (U4->U3 75.0)].
        List<ExpenseManager.Settlement> settlements = demoManager().getSimplifiedSettlements();
        assertEquals(3, settlements.size());
        assertSettlement(settlements, "U2", "U1", 25.0);
        assertSettlement(settlements, "U4", "U1", 10.0);
        assertSettlement(settlements, "U4", "U3", 75.0);
    }

    @Test
    @DisplayName("V3: simplification needs at most n-1 transfers and settles everything")
    void testSimplificationBoundAndCompleteness() {
        ExpenseManager manager = demoManager();
        List<ExpenseManager.Settlement> settlements = manager.getSimplifiedSettlements();
        assertTrue(settlements.size() <= 3, "4 users must settle in at most 3 transfers");

        // Apply the settlements to the net balances: everything must cancel out.
        Map<String, Double> net = new java.util.HashMap<>();
        for (Map.Entry<String, Map<String, Double>> e : manager.getAllBalances().entrySet()) {
            for (Map.Entry<String, Double> b : e.getValue().entrySet()) {
                if (b.getValue() > 0.01) {
                    net.merge(e.getKey(), -b.getValue(), Double::sum);
                    net.merge(b.getKey(), b.getValue(), Double::sum);
                }
            }
        }
        for (ExpenseManager.Settlement s : settlements) {
            net.merge(s.fromUserId, s.amount, Double::sum);
            net.merge(s.toUserId, -s.amount, Double::sum);
        }
        for (Map.Entry<String, Double> e : net.entrySet()) {
            assertEquals(0.0, e.getValue(), 0.01, "unsettled balance for " + e.getKey());
        }
    }

    @Test
    @DisplayName("V3: cyclic debts collapse")
    void testCyclicDebtsCollapse() {
        // A owes B 50, B owes C 50, C owes A 50: net zero, no transfers needed.
        ExpenseManager manager = new ExpenseManager();
        manager.addUser(new User("U1", "Alice", "a@e.com"));
        manager.addUser(new User("U2", "Bob", "b@e.com"));
        manager.addUser(new User("U3", "Charlie", "c@e.com"));
        manager.addExpense(50.0, "x", "U1", SplitType.EXACT, Arrays.asList("U2"), Arrays.asList(50.0));
        manager.addExpense(50.0, "y", "U2", SplitType.EXACT, Arrays.asList("U3"), Arrays.asList(50.0));
        manager.addExpense(50.0, "z", "U3", SplitType.EXACT, Arrays.asList("U1"), Arrays.asList(50.0));
        assertEquals(0, manager.getSimplifiedSettlements().size());
    }

    private void assertSettlement(List<ExpenseManager.Settlement> settlements,
                                  String from, String to, double amount) {
        for (ExpenseManager.Settlement s : settlements) {
            if (s.fromUserId.equals(from) && s.toUserId.equals(to)) {
                assertEquals(amount, s.amount, 0.01);
                return;
            }
        }
        fail("missing settlement " + from + " -> " + to + ": " + amount);
    }
}
