/**
 * Splitwise - V3 Optimized.
 * Split classes representing how an expense is divided
 * (Strategy pattern: one class per split type).
 */
enum SplitType {
    EQUAL, EXACT, PERCENTAGE
}

public abstract class Split {
    private final User user;
    private double amount;

    public Split(User user) {
        this.user = user;
        this.amount = 0.0;
    }

    public User getUser() { return user; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public abstract SplitType getSplitType();
}

/** Equal split - amount divided equally among participants. */
class EqualSplit extends Split {
    public EqualSplit(User user) { super(user); }

    @Override
    public SplitType getSplitType() { return SplitType.EQUAL; }
}

/** Exact split - specific amount for each participant. */
class ExactSplit extends Split {
    public ExactSplit(User user, double amount) {
        super(user);
        setAmount(amount);
    }

    @Override
    public SplitType getSplitType() { return SplitType.EXACT; }
}

/** Percentage split - percentage of the total for each participant. */
class PercentageSplit extends Split {
    private final double percentage;

    public PercentageSplit(User user, double percentage) {
        super(user);
        this.percentage = percentage;
    }

    public double getPercentage() { return percentage; }

    @Override
    public SplitType getSplitType() { return SplitType.PERCENTAGE; }
}
