import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Set;

public class RealtimeChannelSelectorTest {

    @Test
    public void testChooseReturnsWebsocketForBidirectional() {
        RealtimeChannelSelector selector = new RealtimeChannelSelector();
        RealtimeChannelSelector.DeliveryMode mode = selector.choose(true, false, false);
        Assertions.assertEquals(RealtimeChannelSelector.DeliveryMode.WEBSOCKET, mode);
    }

    @Test
    public void testChooseReturnsPollingForDefaultLowLatencyFalse() {
        RealtimeChannelSelector selector = new RealtimeChannelSelector();
        RealtimeChannelSelector.DeliveryMode mode = selector.choose(false, false, false);
        Assertions.assertEquals(RealtimeChannelSelector.DeliveryMode.POLLING, mode);
    }

    @Test
    public void testSupportedModesContainsAllValues() {
        RealtimeChannelSelector selector = new RealtimeChannelSelector();
        Set<RealtimeChannelSelector.DeliveryMode> modes = selector.supportedModes();
        Assertions.assertEquals(5, modes.size());
        Assertions.assertTrue(modes.contains(RealtimeChannelSelector.DeliveryMode.WEBRTC));
    }
}
