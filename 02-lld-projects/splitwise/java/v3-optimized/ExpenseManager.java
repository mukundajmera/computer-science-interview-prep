import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Splitwise - V3 Optimized.
 *
 * Manages expenses and balances between users (Strategy pattern for split
 * types). The v3 optimization is debt simplification: net balances are
 * settled with a max-heap of creditors and debtors, so settling a group
 * needs at most n-1 transfers instead of one transfer per pairwise debt.
 */
public class ExpenseManager {
    /** One proposed transfer: {@code fromUserId} pays {@code toUserId} {@code amount}. */
    public static final class Settlement {
        public final String fromUserId;
        public final String toUserId;
        public final double amount;

        public Settlement(String fromUserId, String toUserId, double amount) {
            this.fromUserId = fromUserId;
            this.toUserId = toUserId;
            this.amount = amount;
        }

        @Override
        public String toString() {
            return String.format("%s -> %s: $%.2f", fromUserId, toUserId, amount);
        }
    }

    private static final double EPSILON = 0.01;

    private final Map<String, User> users = new HashMap<>();
    private final List<Expense> expenses = new ArrayList<>();
    /** balanceSheet.get(a).get(b) = amount user a owes to user b (negative: a is owed). */
    private final Map<String, Map<String, Double>> balanceSheet = new LinkedHashMap<>();
    private int expenseCounter = 0;
    private final ReentrantLock lock = new ReentrantLock();

    public void addUser(User user) {
        lock.lock();
        try {
            users.put(user.getUserId(), user);
        } finally {
            lock.unlock();
        }
    }

    public User getUser(String userId) { return users.get(userId); }

    /**
     * Add an expense. For EXACT, splitDetails holds amounts; for
     * PERCENTAGE, percentages. Returns the expense, or null if validation fails.
     */
    public Expense addExpense(double amount, String description, String paidById,
                              SplitType splitType, List<String> participantIds,
                              List<Double> splitDetails) {
        lock.lock();
        try {
            User paidBy = users.get(paidById);
            if (paidBy == null) {
                System.out.println("User " + paidById + " not found");
                return null;
            }
            List<User> participants = new ArrayList<>();
            for (String uid : participantIds) {
                User u = users.get(uid);
                if (u == null) {
                    System.out.println("One or more participants not found");
                    return null;
                }
                participants.add(u);
            }

            List<Split> splits = createSplits(amount, splitType, participants, splitDetails);
            if (splits == null) return null;
            if (!validateSplits(amount, splits)) return null;

            expenseCounter++;
            Expense expense = new Expense("EXP" + expenseCounter, amount, description,
                    paidBy, splits, splitType);
            expenses.add(expense);
            updateBalances(expense);
            return expense;
        } finally {
            lock.unlock();
        }
    }

    public Expense addExpense(double amount, String description, String paidById,
                              SplitType splitType, List<String> participantIds) {
        return addExpense(amount, description, paidById, splitType, participantIds, null);
    }

    private List<Split> createSplits(double amount, SplitType splitType,
                                     List<User> participants, List<Double> splitDetails) {
        List<Split> splits = new ArrayList<>();
        switch (splitType) {
            case EQUAL: {
                double equalAmount = amount / participants.size();
                for (User user : participants) {
                    EqualSplit split = new EqualSplit(user);
                    split.setAmount(equalAmount);
                    splits.add(split);
                }
                return splits;
            }
            case EXACT: {
                if (splitDetails == null || splitDetails.size() != participants.size()) {
                    System.out.println("Invalid exact split details");
                    return null;
                }
                for (int i = 0; i < participants.size(); i++) {
                    splits.add(new ExactSplit(participants.get(i), splitDetails.get(i)));
                }
                return splits;
            }
            case PERCENTAGE: {
                if (splitDetails == null || splitDetails.size() != participants.size()) {
                    System.out.println("Invalid percentage split details");
                    return null;
                }
                for (int i = 0; i < participants.size(); i++) {
                    PercentageSplit split = new PercentageSplit(participants.get(i), splitDetails.get(i));
                    split.setAmount(amount * splitDetails.get(i) / 100.0);
                    splits.add(split);
                }
                return splits;
            }
            default:
                return null;
        }
    }

    private boolean validateSplits(double totalAmount, List<Split> splits) {
        double splitSum = 0.0;
        for (Split s : splits) splitSum += s.getAmount();
        if (Math.abs(splitSum - totalAmount) > EPSILON) {
            System.out.printf("Split amounts (%.2f) don't match total (%.2f)%n", splitSum, totalAmount);
            return false;
        }
        return true;
    }

    private void updateBalances(Expense expense) {
        User paidBy = expense.getPaidBy();
        for (Split split : expense.getSplits()) {
            User user = split.getUser();
            if (!user.equals(paidBy)) {
                addBalance(user.getUserId(), paidBy.getUserId(), split.getAmount());
                addBalance(paidBy.getUserId(), user.getUserId(), -split.getAmount());
            }
        }
    }

    private void addBalance(String fromId, String toId, double delta) {
        balanceSheet.computeIfAbsent(fromId, k -> new LinkedHashMap<>())
                .merge(toId, delta, Double::sum);
    }

    /**
     * Balance for a user: positive value means the user owes money,
     * negative means the user is owed money.
     */
    public Map<String, Double> getBalance(String userId) {
        lock.lock();
        try {
            if (!users.containsKey(userId)) return new HashMap<>();
            return new LinkedHashMap<>(balanceSheet.getOrDefault(userId, new LinkedHashMap<>()));
        } finally {
            lock.unlock();
        }
    }

    public Map<String, Map<String, Double>> getAllBalances() {
        lock.lock();
        try {
            Map<String, Map<String, Double>> copy = new LinkedHashMap<>();
            for (Map.Entry<String, Map<String, Double>> e : balanceSheet.entrySet()) {
                copy.put(e.getKey(), new LinkedHashMap<>(e.getValue()));
            }
            return copy;
        } finally {
            lock.unlock();
        }
    }

    /** Record a settlement payment between two users. */
    public boolean recordPayment(String fromUserId, String toUserId, double amount) {
        if (amount <= 0) return false;
        lock.lock();
        try {
            if (!users.containsKey(fromUserId) || !users.containsKey(toUserId)) return false;
            Map<String, Double> from = balanceSheet.get(fromUserId);
            double current = from != null ? from.getOrDefault(toUserId, 0.0) : 0.0;
            if (current <= 0) return false;
            double paidAmount = Math.min(amount, current);
            addBalance(fromUserId, toUserId, -paidAmount);
            addBalance(toUserId, fromUserId, paidAmount);
            return true;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Net-balance simplification with max-heaps of creditors and debtors:
     * repeatedly match the largest debtor with the largest creditor, so the
     * group settles in at most n-1 transfers. Ties break by user id for
     * deterministic output. Matches the Python v3 semantics (same net
     * balances, same transfer-count bound); pairing order can differ from
     * the Python list scan when amounts tie.
     */
    public List<Settlement> getSimplifiedSettlements() {
        lock.lock();
        try {
            Map<String, Double> netBalances = new LinkedHashMap<>();
            for (Map.Entry<String, Map<String, Double>> e : balanceSheet.entrySet()) {
                for (Map.Entry<String, Double> b : e.getValue().entrySet()) {
                    if (b.getValue() > EPSILON) {
                        netBalances.merge(e.getKey(), -b.getValue(), Double::sum);
                        netBalances.merge(b.getKey(), b.getValue(), Double::sum);
                    }
                }
            }

            // Max-heap by amount, then user id for determinism.
            Comparator<Map.Entry<String, Double>> order =
                    Comparator.<Map.Entry<String, Double>>comparingDouble(Map.Entry::getValue)
                            .reversed()
                            .thenComparing(Map.Entry::getKey);
            PriorityQueue<Map.Entry<String, Double>> debtors = new PriorityQueue<>(order);
            PriorityQueue<Map.Entry<String, Double>> creditors = new PriorityQueue<>(order);
            for (Map.Entry<String, Double> e : netBalances.entrySet()) {
                if (e.getValue() < -EPSILON) {
                    debtors.add(new java.util.AbstractMap.SimpleEntry<>(e.getKey(), -e.getValue()));
                } else if (e.getValue() > EPSILON) {
                    creditors.add(new java.util.AbstractMap.SimpleEntry<>(e.getKey(), e.getValue()));
                }
            }

            List<Settlement> settlements = new ArrayList<>();
            while (!debtors.isEmpty() && !creditors.isEmpty()) {
                Map.Entry<String, Double> debtor = debtors.poll();
                Map.Entry<String, Double> creditor = creditors.poll();
                double amount = Math.round(Math.min(debtor.getValue(), creditor.getValue()) * 100.0) / 100.0;
                settlements.add(new Settlement(debtor.getKey(), creditor.getKey(), amount));
                double debtLeft = debtor.getValue() - amount;
                double creditLeft = creditor.getValue() - amount;
                if (debtLeft > EPSILON) {
                    debtors.add(new java.util.AbstractMap.SimpleEntry<>(debtor.getKey(), debtLeft));
                }
                if (creditLeft > EPSILON) {
                    creditors.add(new java.util.AbstractMap.SimpleEntry<>(creditor.getKey(), creditLeft));
                }
            }
            return settlements;
        } finally {
            lock.unlock();
        }
    }

    public void showBalances() { showBalances(null); }

    public void showBalances(String userId) {
        if (userId != null) {
            Map<String, Double> balances = getBalance(userId);
            User user = users.get(userId);
            if (user == null) {
                System.out.println("User " + userId + " not found");
                return;
            }
            boolean hasBalance = false;
            for (Map.Entry<String, Double> e : balances.entrySet()) {
                if (Math.abs(e.getValue()) > EPSILON) {
                    hasBalance = true;
                    User other = users.get(e.getKey());
                    if (e.getValue() > 0) {
                        System.out.printf("%s owes %s: $%.2f%n", user.getName(), other.getName(), e.getValue());
                    } else {
                        System.out.printf("%s owes %s: $%.2f%n", other.getName(), user.getName(), -e.getValue());
                    }
                }
            }
            if (!hasBalance) System.out.println("No balances for " + user.getName());
            return;
        }
        boolean hasAny = false;
        Map<String, Boolean> printed = new HashMap<>();
        for (Map.Entry<String, Map<String, Double>> e : balanceSheet.entrySet()) {
            for (Map.Entry<String, Double> b : e.getValue().entrySet()) {
                String key = e.getKey().compareTo(b.getKey()) < 0
                        ? e.getKey() + "|" + b.getKey() : b.getKey() + "|" + e.getKey();
                if (!printed.containsKey(key) && Math.abs(b.getValue()) > EPSILON) {
                    printed.put(key, true);
                    hasAny = true;
                    User first = users.get(e.getKey());
                    User second = users.get(b.getKey());
                    if (b.getValue() > 0) {
                        System.out.printf("%s owes %s: $%.2f%n", first.getName(), second.getName(), b.getValue());
                    } else {
                        System.out.printf("%s owes %s: $%.2f%n", second.getName(), first.getName(), -b.getValue());
                    }
                }
            }
        }
        if (!hasAny) System.out.println("No balances");
    }
}
