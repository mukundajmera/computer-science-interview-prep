import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

public class PubSubBusTest {

    @Test
    public void testPublishAndSubscribeNormalCase() {
        PubSubBus bus = new PubSubBus();
        AtomicReference<LocationUpdate> received = new AtomicReference<>();
        LocationUpdate update = new LocationUpdate("user1", 10.0, 20.0, 1000L);
        
        Consumer<LocationUpdate> subscriber = received::set;
        bus.subscribe("channel1", subscriber);
        bus.publish("channel1", update);
        
        Assertions.assertNotNull(received.get());
        Assertions.assertEquals("user1", received.get().getUserId());
        Assertions.assertEquals(10.0, received.get().getLatitude());
    }

    @Test
    public void testUnsubscribePreventsFurtherUpdates() {
        PubSubBus bus = new PubSubBus();
        AtomicReference<Integer> count = new AtomicReference<>(0);
        Consumer<LocationUpdate> subscriber = (update) -> count.set(count.get() + 1);
        
        bus.subscribe("channel1", subscriber);
        bus.publish("channel1", new LocationUpdate("u1", 0, 0, 0));
        bus.unsubscribe("channel1", subscriber);
        bus.publish("channel1", new LocationUpdate("u1", 0, 0, 0));
        
        Assertions.assertEquals(Integer.valueOf(1), count.get());
    }

    @Test
    public void testPublishToEmptyChannelDoesNotThrow() {
        PubSubBus bus = new PubSubBus();
        LocationUpdate update = new LocationUpdate("u1", 0, 0, 0);
        
        // Should not throw exception when publishing to a channel with no subscribers
        Assertions.assertDoesNotThrow(() -> {
            bus.publish("nonExistentChannel", update);
        });
    }
}
