import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

// Uses the production classes of one version folder (default package). Compile it with that
// folder only: ATMTest.java declares same-named top-level types, so do not compile them together.
class AtmThreadSafeV3Test {

    private Account account;
    private Card card;
    private ATM atm;

    private <T> T quiet(java.util.function.Supplier<T> action) {
        PrintStream original = System.out;
        System.setOut(new PrintStream(new ByteArrayOutputStream()));
        try {
            return action.get();
        } finally {
            System.setOut(original);
        }
    }

    @BeforeEach
    void setUp() {
        account = new Account("A1", AccountType.CHECKING, 100.0, "1234");
        card = new Card("1111222233334444", "Ann", account);
        atm = new ATM("ATM-1", "Lobby");
    }

    private void login() {
        quiet(() -> { atm.insertCard(card); return null; });
        assertTrue(quiet(() -> atm.authenticatePin("1234")));
    }

    @Test
    @DisplayName("Happy path walks IDLE, HAS_CARD, AUTHENTICATED, IDLE")
    void testStateFlow() {
        assertEquals(ATMStateType.IDLE, atm.getState().getStateType());
        quiet(() -> { atm.insertCard(card); return null; });
        assertEquals(ATMStateType.HAS_CARD, atm.getState().getStateType());
        assertTrue(quiet(() -> atm.authenticatePin("1234")));
        assertEquals(ATMStateType.AUTHENTICATED, atm.getState().getStateType());
        quiet(() -> { atm.ejectCard(); return null; });
        assertEquals(ATMStateType.IDLE, atm.getState().getStateType());
    }

    @Test
    @DisplayName("Cash operations are rejected before authentication")
    void testRejectedBeforeAuth() {
        assertFalse(quiet(() -> atm.withdraw(10)));
        quiet(() -> { atm.insertCard(card); return null; });
        assertFalse(quiet(() -> atm.withdraw(10)));
        assertFalse(quiet(() -> atm.deposit(10)));
        assertEquals(100.0, account.getBalance(), 0.001);
    }

    @Test
    @DisplayName("Wrong PIN keeps the HAS_CARD state")
    void testWrongPin() {
        quiet(() -> { atm.insertCard(card); return null; });
        assertFalse(quiet(() -> atm.authenticatePin("0000")));
        assertEquals(ATMStateType.HAS_CARD, atm.getState().getStateType());
    }

    @Test
    @DisplayName("Withdraw and deposit update the balance")
    void testWithdrawDeposit() {
        login();
        assertTrue(quiet(() -> atm.withdraw(30)));
        assertTrue(quiet(() -> atm.deposit(5)));
        assertEquals(75.0, account.getBalance(), 0.001);
    }

    @Test
    @DisplayName("Overdraw and non-positive amounts fail without changing the balance")
    void testInvalidAmounts() {
        login();
        assertFalse(quiet(() -> atm.withdraw(500)));
        assertFalse(quiet(() -> atm.withdraw(0)));
        assertFalse(quiet(() -> atm.deposit(-5)));
        assertEquals(100.0, account.getBalance(), 0.001);
    }

    @Test
    @DisplayName("Third wrong PIN locks the account and ejects the card at once")
    void testLockoutEjectsImmediately() {
        // Pinned as current behavior: Java ejects on the locking attempt; Python v2 and v3 eject on the next attempt.
        quiet(() -> { atm.insertCard(card); return null; });
        for (int i = 0; i < 3; i++) {
            assertFalse(quiet(() -> atm.authenticatePin("0000")));
        }
        assertTrue(account.isLocked());
        assertEquals(ATMStateType.IDLE, atm.getState().getStateType());
        assertNull(atm.getCurrentCard());
    }

    @Test
    @DisplayName("Eject clears the session")
    void testEjectClearsSession() {
        login();
        quiet(() -> { atm.ejectCard(); return null; });
        assertNull(atm.getCurrentCard());
        assertNull(atm.getCurrentAccount());
        assertFalse(quiet(() -> atm.withdraw(10)));
    }

    @Test
    @DisplayName("Concurrent withdrawals never overdraw")
    void testConcurrentWithdrawals() throws Exception {
        login();
        AtomicInteger ok = new AtomicInteger();
        List<Thread> threads = new ArrayList<>();
        PrintStream original = System.out;
        System.setOut(new PrintStream(new ByteArrayOutputStream()));
        try {
            for (int i = 0; i < 30; i++) {
                Thread t = new Thread(() -> { if (atm.withdraw(10)) ok.incrementAndGet(); });
                threads.add(t);
                t.start();
            }
            for (Thread t : threads) t.join();
        } finally {
            System.setOut(original);
        }
        assertEquals(10, ok.get());
        assertEquals(0.0, account.getBalance(), 0.001);
    }

    @Test
    @DisplayName("A failed withdrawal does not leave the transaction lock held")
    void testLockReleasedAfterFailure() {
        login();
        assertFalse(quiet(() -> atm.withdraw(1000)));
        assertTrue(quiet(() -> atm.withdraw(10)));
        assertEquals(90.0, account.getBalance(), 0.001);
    }
}
