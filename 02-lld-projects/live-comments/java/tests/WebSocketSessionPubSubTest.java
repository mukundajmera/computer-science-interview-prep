import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.concurrent.atomic.AtomicInteger;

public class WebSocketSessionPubSubTest {

    @Test
    public void testFanoutSendsMessageToRegisteredConnections() throws Exception {
        WebSocketSessionPubSub pubSub = new WebSocketSessionPubSub();
        final AtomicInteger callCount = new AtomicInteger(0);
        
        WebSocketConnection conn = new WebSocketConnection() {
            @Override
            public void send(String payload) {
                callCount.incrementAndGet();
            }
        };

        pubSub.addConnection("session1", conn);
        pubSub.register("streamA", "session1", "user1");
        
        pubSub.fanout("streamA", "hello", 1000L);
        
        Assertions.assertEquals(1, callCount.get(), "Connection should receive the message");
    }

    @Test
    public void testFanoutHandlesEmptyStreamGracefully() {
        WebSocketSessionPubSub pubSub = new WebSocketSessionPubSub();
        
        // Should not throw exception when fanout is called for non-existent stream
        Assertions.assertDoesNotThrow(() -> {
            pubSub.fanout("nonExistent", "data", 1000L);
        });
    }

    @Test
    public void testFanoutContinuesWhenConnectionThrowsException() {
        WebSocketSessionPubSub pubSub = new WebSocketSessionPubSub();
        
        WebSocketConnection badConn = new WebSocketConnection() {
            @Override
            public void send(String payload) throws Exception {
                throw new Exception("Network failure");
            }
        };
        
        final AtomicInteger successCount = new AtomicInteger(0);
        WebSocketConnection goodConn = new WebSocketConnection() {
            @Override
            public void send(String payload) {
                successCount.incrementAndGet();
            }
        };

        pubSub.addConnection("bad", badConn);
        pubSub.addConnection("good", goodConn);
        pubSub.register("streamA", "bad", "u1");
        pubSub.register("streamA", "good", "u2");

        // Should not throw and should still reach the good connection
        pubSub.fanout("streamA", "data", 1000L);
        
        Assertions.assertEquals(1, successCount.get(), "Good connection should still receive message despite bad connection error");
    }
}
