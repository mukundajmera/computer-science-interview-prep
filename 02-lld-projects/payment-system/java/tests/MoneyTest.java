import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class MoneyTest {

    @Test
    public void testAddMoneyWithSameCurrency() {
        Money m1 = new Money(100L, "USD");
        Money m2 = new Money(200L, "USD");
        Money result = m1.add(m2);
        
        Assertions.assertEquals(300L, result.getAmountCents());
        Assertions.assertEquals("USD", result.getCurrency());
    }

    @Test
    public void testZeroAmountEdgeCase() {
        Money m = new Money(0L, "EUR");
        Assertions.assertEquals(0L, m.getAmountCents());
        Assertions.assertEquals("EUR", m.getCurrency());
    }

    @Test
    public void testInvalidCurrencyThrowsException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Money(100L, "US");
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Money(-50L, "USD");
        });
    }
}
