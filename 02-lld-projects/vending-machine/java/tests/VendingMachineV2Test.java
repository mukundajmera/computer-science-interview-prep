import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for Vending Machine v2 Extended: the Currency enums (Coin, Note,
 * ProductCategory) and the PaymentStrategy implementations (CashPayment,
 * CardPayment, MobilePayment). The v2 machine core is byte-identical to
 * v1 and is covered by VendingMachineTest.
 */
class VendingMachineV2Test {

    // ============ Currency enums ============

    @Test
    @DisplayName("Coin and Note values are correct")
    void testCurrencyValues() {
        assertEquals(0.01, Coin.PENNY.getValue(), 0.001);
        assertEquals(0.05, Coin.NICKEL.getValue(), 0.001);
        assertEquals(0.10, Coin.DIME.getValue(), 0.001);
        assertEquals(0.25, Coin.QUARTER.getValue(), 0.001);
        assertEquals(0.50, Coin.HALF_DOLLAR.getValue(), 0.001);
        assertEquals(1.00, Coin.DOLLAR.getValue(), 0.001);
        assertEquals(1.00, Note.ONE.getValue(), 0.001);
        assertEquals(5.00, Note.FIVE.getValue(), 0.001);
        assertEquals(10.00, Note.TEN.getValue(), 0.001);
        assertEquals(20.00, Note.TWENTY.getValue(), 0.001);
    }

    @Test
    @DisplayName("Currency toString formats")
    void testCurrencyToString() {
        assertEquals("NICKEL ($0.05)", Coin.NICKEL.toString());
        assertEquals("DOLLAR ($1.00)", Coin.DOLLAR.toString());
        assertEquals("$1 bill", Note.ONE.toString());
        assertEquals("$20 bill", Note.TWENTY.toString());
    }

    @Test
    @DisplayName("Four product categories")
    void testProductCategories() {
        assertEquals(4, ProductCategory.values().length);
        assertNotNull(ProductCategory.valueOf("HEALTHY"));
    }

    // ============ CashPayment ============

    @Test
    @DisplayName("Cash accumulates and pays exactly")
    void testCashPayExactBoundary() {
        CashPayment cash = new CashPayment();
        cash.insertCoin(Coin.DOLLAR);
        cash.insertNote(Note.FIVE);
        assertEquals(6.00, cash.getPaymentAmount(), 0.001);
        // paying the exact balance succeeds and empties it
        assertTrue(cash.pay(6.00));
        assertEquals(0.0, cash.getPaymentAmount(), 0.001);
    }

    @Test
    @DisplayName("Cash pay above balance fails and keeps the balance")
    void testCashPayInsufficient() {
        CashPayment cash = new CashPayment();
        cash.insertCoin(Coin.QUARTER);
        assertFalse(cash.pay(1.00));
        assertEquals(0.25, cash.getPaymentAmount(), 0.001);
        assertEquals("CASH", cash.getPaymentMethod());
        assertTrue(cash.canRefund());
    }

    @Test
    @DisplayName("Cash refund adds back and clearBalance empties")
    void testCashRefundAndClear() {
        CashPayment cash = new CashPayment();
        cash.insertCoin(Coin.DOLLAR);
        assertTrue(cash.pay(0.75));
        assertTrue(cash.refund(0.75));
        assertEquals(1.00, cash.getChange(), 0.001);
        cash.clearBalance();
        assertEquals(0.0, cash.getChange(), 0.001);
    }

    // ============ CardPayment ============

    @Test
    @DisplayName("Card number under 13 digits cannot pay")
    void testCardShortNumberRejected() {
        CardPayment card = new CardPayment("12345");
        assertFalse(card.pay(1.00));
        assertEquals(0.0, card.getPaymentAmount(), 0.001);
    }

    @Test
    @DisplayName("Valid card pays, masks and refunds")
    void testCardValidFlow() {
        CardPayment card = new CardPayment("4111111111111111");
        assertTrue(card.pay(2.50));
        assertEquals(2.50, card.getPaymentAmount(), 0.001);
        assertEquals("CARD", card.getPaymentMethod());
        assertEquals("****1111", card.getMaskedCardNumber());
        assertTrue(card.refund(2.50));
        assertEquals(0.0, card.getPaymentAmount(), 0.001);
    }

    @Test
    @DisplayName("Card with 12 digits is rejected (just under boundary)")
    void testCardTwelveDigitsRejected() {
        CardPayment card = new CardPayment("411111111111");
        assertFalse(card.pay(1.00));
        assertEquals(0.0, card.getPaymentAmount(), 0.001);
    }

    @Test
    @DisplayName("Card with exactly 13 digits is accepted")
    void testCardThirteenDigitsBoundary() {
        CardPayment card = new CardPayment("4111111111111");
        assertTrue(card.pay(1.00));
        assertEquals(1.00, card.getPaymentAmount(), 0.001);
    }

    // ============ MobilePayment ============

    @Test
    @DisplayName("Phone number under 10 digits cannot pay")
    void testMobileShortPhoneRejected() {
        MobilePayment mobile = new MobilePayment("555");
        assertFalse(mobile.pay(1.00));
        assertEquals(0.0, mobile.getPaymentAmount(), 0.001);
    }

    @Test
    @DisplayName("Phone with 9 digits is rejected (just under boundary)")
    void testMobileNineDigitsRejected() {
        MobilePayment mobile = new MobilePayment("555123456");
        assertFalse(mobile.pay(1.00));
        assertEquals(0.0, mobile.getPaymentAmount(), 0.001);
    }

    @Test
    @DisplayName("Valid phone pays and reports MOBILE")
    void testMobileValidFlow() {
        MobilePayment mobile = new MobilePayment("5551234567");
        assertTrue(mobile.pay(1.25));
        assertEquals(1.25, mobile.getPaymentAmount(), 0.001);
        assertEquals("MOBILE", mobile.getPaymentMethod());
        assertTrue(mobile.canRefund());
        assertTrue(mobile.refund(1.25));
        assertEquals(0.0, mobile.getPaymentAmount(), 0.001);
    }
}
