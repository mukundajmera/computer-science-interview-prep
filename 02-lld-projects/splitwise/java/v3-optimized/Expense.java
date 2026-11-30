import java.util.List;

/**
 * Splitwise - V3 Optimized.
 * Expense class representing a single expense.
 */
public class Expense {
    private final String expenseId;
    private final double amount;
    private final String description;
    private final User paidBy;
    private final List<Split> splits;
    private final SplitType splitType;

    public Expense(String expenseId, double amount, String description,
                   User paidBy, List<Split> splits, SplitType splitType) {
        this.expenseId = expenseId;
        this.amount = amount;
        this.description = description;
        this.paidBy = paidBy;
        this.splits = splits;
        this.splitType = splitType;
    }

    public String getExpenseId() { return expenseId; }
    public double getAmount() { return amount; }
    public String getDescription() { return description; }
    public User getPaidBy() { return paidBy; }
    public List<Split> getSplits() { return splits; }
    public SplitType getSplitType() { return splitType; }

    @Override
    public String toString() {
        return "Expense(id=" + expenseId + ", amount=" + amount + ", type=" + splitType + ")";
    }
}

/** Supported currencies for v3 expense metadata. */
enum Currency {
    USD, EUR, INR
}
