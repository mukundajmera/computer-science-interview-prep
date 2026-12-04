import java.util.*;

/**
 * Tests for the State Pattern v1 vending machine.
 */
public class StateTest {

    public static void main(String[] args) {
        StateTest test = new StateTest();
        test.testVendingMachineDispensesAndReturnsToIdle();
        System.out.println("All tests passed.");
    }

    private void assertEquals(Object expected, Object actual, double delta) {
        if (expected instanceof Double && actual instanceof Double) {
            if (Math.abs((Double) expected - (Double) actual) > delta) {
                throw new AssertionError("Expected " + expected + " but got " + actual);
            }
        } else if (!Objects.equals(expected, actual)) {
            throw new AssertionError("Expected " + expected + " but got " + actual);
        }
    }

    private void assertEquals(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError("Expected " + expected + " but got " + actual);
        }
    }

    private void assertTrue(boolean condition) {
        if (!condition) {
            throw new AssertionError("Condition was false");
        }
    }

    private void testVendingMachineDispensesAndReturnsToIdle() {
        VendingMachine machine = new VendingMachine();

        machine.insertMoney(1.00);
        machine.insertMoney(0.50);
        machine.selectProduct();

        assertEquals(0.0, machine.getBalance(), 0.01);
        machine.selectProduct();
        assertEquals(0.0, machine.getBalance(), 0.01);
    }
}
