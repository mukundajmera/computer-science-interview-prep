package v3_optimized;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class MarketDataPublisherTest {

    @Test
    public void testPublishAndPollTrade() {
        MarketDataPublisher publisher = new MarketDataPublisher();
        publisher.subscribe("consumer1", 10);
        
        OrderBook.Trade trade = new OrderBook.Trade("maker", "taker", 100, 10);
        publisher.publishTrade(trade);
        
        Assertions.assertEquals(1, publisher.pending("consumer1"));
        OrderBook.Trade polled = publisher.poll("consumer1");
        Assertions.assertEquals("maker", polled.makerOrderId);
        Assertions.assertEquals(0, publisher.pending("consumer1"));
    }

    @Test
    public void testDropWhenQueueFull() {
        MarketDataPublisher publisher = new MarketDataPublisher();
        publisher.subscribe("slow", 1);
        
        OrderBook.Trade t1 = new OrderBook.Trade("m1", "t1", 100, 10);
        OrderBook.Trade t2 = new OrderBook.Trade("m2", "t2", 100, 10);
        
        publisher.publishTrade(t1);
        publisher.publishTrade(t2);
        
        Assertions.assertEquals(1, publisher.pending("slow"));
        Assertions.assertEquals(1, publisher.dropped("slow"));
        
        OrderBook.Trade polled = publisher.poll("slow");
        Assertions.assertEquals("m1", polled.makerOrderId);
        Assertions.assertEquals(0, publisher.pending("slow"));
    }

    @Test
    public void testNonExistentSubscriberReturnsZero() {
        MarketDataPublisher publisher = new MarketDataPublisher();
        
        Assertions.assertEquals(0, publisher.pending("ghost"));
        Assertions.assertEquals(0, publisher.dropped("ghost"));
        Assertions.assertNull(publisher.poll("ghost"));
    }
}
