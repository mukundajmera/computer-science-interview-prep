import java.util.Arrays;
import java.util.List;

/**
 * Splitwise - V3 Optimized demo.
 * Shows equal/exact/percentage splits, settlement payments, and the
 * heap-based debt simplification that settles a group in at most
 * n-1 transfers.
 */
public class SplitwiseDemo {
    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("Splitwise Demo - v3 Optimized");
        System.out.println("==================================================");

        ExpenseManager manager = new ExpenseManager();
        manager.addUser(new User("U1", "Alice", "alice@email.com"));
        manager.addUser(new User("U2", "Bob", "bob@email.com"));
        manager.addUser(new User("U3", "Charlie", "charlie@email.com"));
        manager.addUser(new User("U4", "Diana", "diana@email.com"));

        // Equal split: Alice pays $100 for dinner among all four.
        manager.addExpense(100.0, "Dinner", "U1", SplitType.EQUAL,
                Arrays.asList("U1", "U2", "U3", "U4"));
        // Exact split: Bob pays $60, specific shares.
        manager.addExpense(60.0, "Taxi", "U2", SplitType.EXACT,
                Arrays.asList("U1", "U2", "U3"), Arrays.asList(20.0, 20.0, 20.0));
        // Percentage split: Charlie pays $200.
        manager.addExpense(200.0, "Hotel", "U3", SplitType.PERCENTAGE,
                Arrays.asList("U1", "U2", "U3", "U4"),
                Arrays.asList(10.0, 20.0, 40.0, 30.0));

        System.out.println("\n--- Balances ---");
        manager.showBalances();

        System.out.println("\n--- Simplified settlements (at most n-1 transfers) ---");
        List<ExpenseManager.Settlement> settlements = manager.getSimplifiedSettlements();
        for (ExpenseManager.Settlement s : settlements) {
            System.out.println("  " + s);
        }
        System.out.println("  " + settlements.size() + " transfers for "
                + manager.getAllBalances().size() + " balance rows");
    }
}
