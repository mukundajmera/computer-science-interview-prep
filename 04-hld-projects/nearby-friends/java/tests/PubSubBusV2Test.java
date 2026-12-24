import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

public class PubSubBusV2Test {

    @Test
    public void testPublishAndSubscribeNormalCase() {
        PubSubBusV2 bus = new PubSubBusV2();
        String channel = "user1";
        LocationUpdateV2 update = new LocationUpdateV2("user1", 10.0, 20.0, 1000L);
        AtomicReference<LocationUpdateV2> received = new AtomicReference<>();

        bus.subscribe(channel, received::set);
        bus.publish(channel, update);

        Assertions.assertEquals(update, received.get());
        Assertions.assertEquals(1, bus.getPublishCount(channel));
    }

    @Test
    public void testUnsubscribePreventsDelivery() {
        PubSubBusV2 bus = new PubSubBusV2();
        String channel = "user1";
        LocationUpdateV2 update = new LocationUpdateV2("user1", 10.0, 20.0, 1000L);
        AtomicReference<LocationUpdateV2> received = new AtomicReference<>();
        Consumer<LocationUpdateV2> subscriber = received::set;

        bus.subscribe(channel, subscriber);
        bus.unsubscribe(channel, subscriber);
        bus.publish(channel, update);

        Assertions.assertNull(received.get());
        Assertions.assertEquals(1, bus.getPublishCount(channel));
    }

    @Test
    public void testGetPublishCountForNonExistentChannelReturnsZero() {
        PubSubBusV2 bus = new PubSubBusV2();
        
        int count = bus.getPublishCount("unknown");
        
        Assertions.assertEquals(0, count);
    }
}
