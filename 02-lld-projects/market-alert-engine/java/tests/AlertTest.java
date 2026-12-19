import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class AlertTest {

    @Test
    public void testAlertCreationAndGetters() {
        Alert alert = new Alert("a1", "r1", "AAPL", AlertType.PRICE_THRESHOLD, 150.0, 100, 1000L);
        
        Assertions.assertEquals("a1", alert.getAlertId());
        Assertions.assertEquals("r1", alert.getRuleId());
        Assertions.assertEquals("AAPL", alert.getSymbol());
        Assertions.assertEquals(AlertType.PRICE_THRESHOLD, alert.getAlertType());
        Assertions.assertEquals(150.0, alert.getPrice());
        Assertions.assertEquals(100, alert.getVolume());
        Assertions.assertEquals(1000L, alert.getTimestamp());
    }

    @Test
    public void testAlertMessageFormatWithZeroValues() {
        Alert alert = new Alert("a2", "r2", "BTC", AlertType.VOLUME_SURGE, 0.0, 0, 0L);
        String expected = "[VOLUME_SURGE] BTC price=0.0 volume=0 at 0";
        
        Assertions.assertEquals(expected, alert.message());
    }

    @Test
    public void testAlertConstructorWithNulls() {
        // The class does not perform validation in the constructor, 
        // so we verify that it accepts nulls for reference types without throwing.
        Alert alert = new Alert(null, null, null, null, 0.0, 0, 0L);
        
        Assertions.assertNull(alert.getAlertId());
        Assertions.assertNull(alert.getAlertType());
        Assertions.assertNotNull(alert.message());
    }
}
