package v2_extended;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Map;

public class OrderBookTest {

    @Test
    public void testProcessOrderAddsToBookWhenNoMatch() {
        OrderBook book = new OrderBook();
        Order order = new Order("o1", "AAPL", true, 100, 10, 1);
        
        OrderBook.MatchResult result = book.processOrder(order);
        
        Assertions.assertEquals("resting", result.status);
        Assertions.assertEquals(1, book.getBidsDepth().size());
        Assertions.assertEquals(10L, book.getBidsDepth().get(100L));
    }

    @Test
    public void testCancelOrderReturnsFalseForNonExistentOrder() {
        OrderBook book = new OrderBook();
        
        boolean cancelled = book.cancelOrder("non-existent");
        
        Assertions.assertEquals(false, cancelled);
    }

    @Test
    public void testMatchingOrderReducesQuantityAndFills() {
        OrderBook book = new OrderBook();
        // Resting ask
        book.processOrder(new Order("ask1", "AAPL", false, 100, 50, 1));
        
        // Taker buy
        Order taker = new Order("buy1", "AAPL", true, 100, 30, 2);
        OrderBook.MatchResult result = book.processOrder(taker);
        
        Assertions.assertEquals("filled", result.status);
        Assertions.assertEquals(1, result.trades.size());
        Assertions.assertEquals(30L, result.trades.get(0).quantity);
        Assertions.assertEquals(20L, book.getAsksDepth().get(100L));
    }
}
