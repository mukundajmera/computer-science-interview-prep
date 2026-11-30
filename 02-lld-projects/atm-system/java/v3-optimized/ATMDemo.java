import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class ATMDemo {
    public static void main(String[] args) {
        System.out.println("=== ATM System v3 - Optimized Demo ===\n");

        // Create accounts
        Account checking = new Account("CHK001", AccountType.CHECKING, 2500.0, "1234");
        Account savings = new Account("SAV001", AccountType.SAVINGS, 10000.0, "1234");

        // Create card with multiple accounts
        Card card = new Card("1234567890123456", "John Doe");
        card.linkAccount(checking);
        card.linkAccount(savings);

        // Create ATM
        ATM atm = new ATM("ATM001", "Main Street Branch");

        // Demo: Full transaction flow
        System.out.println("--- Complete Transaction Demo ---\n");

        atm.insertCard(card);
        atm.authenticatePin("1234");

        // Check balance
        atm.checkBalance();

        // Withdraw
        System.out.println("\n[Withdrawing $270]");
        atm.withdraw(270);

        // Deposit
        System.out.println("\n[Depositing $150]");
        atm.deposit(150);

        // Switch to savings (index 1)
        System.out.println("\n[Switching to Savings Account]");
        atm.selectAccount(1);
        atm.checkBalance();

        // Show transaction log
        atm.printTransactionLog();

        // Eject card
        System.out.println();
        atm.ejectCard();

        // Demo: Concurrent operations
        System.out.println("\n--- Concurrent Transaction Demo ---");
        demoConcurrentTransactions(atm);

        System.out.println("\n=== Demo Complete ===");
    }

    private static void demoConcurrentTransactions(ATM atm) {
        Account sharedAccount = new Account("ACC001", AccountType.CHECKING, 1000.0, "1111");
        Card card = new Card("9999888877776666", "Concurrent User", sharedAccount);

        atm.insertCard(card);
        atm.authenticatePin("1111");

        ExecutorService executor = Executors.newFixedThreadPool(4);
        CountDownLatch latch = new CountDownLatch(4);

        for (int i = 0; i < 2; i++) {
            final double amount = 100.0 * (i + 1);
            executor.submit(() -> {
                try {
                    atm.withdraw(amount);
                } finally {
                    latch.countDown();
                }
            });
            executor.submit(() -> {
                try {
                    atm.deposit(amount);
                } finally {
                    latch.countDown();
                }
            });
        }

        try {
            latch.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        executor.shutdown();
        atm.ejectCard();

        System.out.printf("Final balance ACC001: $%.2f%n", sharedAccount.getBalance());
    }
}
